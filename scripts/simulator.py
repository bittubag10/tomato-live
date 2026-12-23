#!/usr/bin/env python3
"""
Tomato Live — G2 Load & Concurrency Simulator
Spins up 100 riders (capacity 2) and 200+ orders via /api/eval/actors,
sends periodic rider location pings, runs concurrent order creation/webhooks/READY,
accepts offers across rider workers, completes deliveries, and verifies invariants.

Usage:
  python scripts/simulator.py --base-url http://localhost:8080 --riders 100 --orders 200
"""

import argparse
import hashlib
import hmac
import json
import random
import statistics
import threading
import time
import urllib.error
import urllib.request
import uuid
from concurrent.futures import ThreadPoolExecutor, as_completed


def http_json(method: str, url: str, payload: dict | None = None, headers: dict | None = None) -> tuple[int, dict]:
    req_headers = {"Content-Type": "application/json"}
    if headers:
        req_headers.update(headers)
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(url, data=data, headers=req_headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            raw = resp.read().decode("utf-8")
            return resp.status, (json.loads(raw) if raw else {})
    except urllib.error.HTTPError as err:
        raw = err.read().decode("utf-8")
        return err.code, (json.loads(raw) if raw else {})


def sign_webhook(secret: str, raw_body: bytes) -> str:
    ts = str(int(time.time()))
    msg = ts.encode("utf-8") + b"." + raw_body
    sig = hmac.new(secret.encode("utf-8"), msg, hashlib.sha256).hexdigest()
    return f"t={ts},v1={sig}"


def main() -> None:
    parser = argparse.ArgumentParser(description="Tomato Live G2 Load Simulator")
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--riders", type=int, default=100)
    parser.add_argument("--restaurants", type=int, default=10)
    parser.add_argument("--customers", type=int, default=50)
    parser.add_argument("--orders", type=int, default=200)
    parser.add_argument("--rider-capacity", type=int, default=2)
    parser.add_argument("--webhook-secret", default="whsec_aiopen_r2_test")
    args = parser.parse_args()

    base = args.base_url.rstrip("/")
    center_lat, center_lng = 12.9716, 77.5946

    print(f"Provisioning {args.riders} riders (cap={args.rider_capacity}), "
          f"{args.restaurants} restaurants, {args.customers} customers...")
    status, actors = http_json("POST", f"{base}/api/eval/actors", {
        "riders": args.riders,
        "restaurants": args.restaurants,
        "customers": args.customers,
        "near": {"lat": center_lat, "lng": center_lng},
        "rider_capacity": args.rider_capacity,
    })
    if status != 200:
        raise RuntimeError(f"Failed to provision actors: HTTP {status} {actors}")

    riders = actors["riders"]
    restaurants = actors["restaurants"]
    customers = actors["customers"]

    stop_event = threading.Event()
    stats_lock = threading.Lock()
    assignments: dict[str, list[str]] = {}
    dispatch_latencies: list[float] = []
    ready_times: dict[str, float] = {}
    delivered_count = 0

    def ping_all_riders() -> None:
        while not stop_event.is_set():
            with ThreadPoolExecutor(max_workers=20) as pool:
                for r in riders:
                    lat = center_lat + random.uniform(-0.02, 0.02)
                    lng = center_lng + random.uniform(-0.02, 0.02)
                    pool.submit(
                        http_json,
                        "POST",
                        f"{base}/api/riders/{r['id']}/location",
                        {"lat": lat, "lng": lng},
                        {"Authorization": f"Bearer {r['token']}"},
                    )
            stop_event.wait(15.0)

    ping_thread = threading.Thread(target=ping_all_riders, daemon=True)
    ping_thread.start()
    time.sleep(2.0)

    def create_and_ready_order(idx: int) -> str | None:
        cust = customers[idx % len(customers)]
        rest = restaurants[idx % len(restaurants)]
        idem_key = f"sim-{uuid.uuid4()}"
        st, order = http_json(
            "POST",
            f"{base}/api/orders",
            {
                "restaurant_id": rest["id"],
                "total": round(150.0 + (idx % 200), 2),
                "dest_lat": center_lat + random.uniform(-0.02, 0.02),
                "dest_lng": center_lng + random.uniform(-0.02, 0.02),
            },
            {"Authorization": f"Bearer {cust['token']}", "Idempotency-Key": idem_key},
        )
        if st not in (200, 201):
            return None
        order_id = order["id"]

        wh_payload = {
            "id": f"evt_{uuid.uuid4()}",
            "type": "payment.succeeded",
            "data": {"order_id": order_id, "amount": order["total"]},
        }
        raw = json.dumps(wh_payload).encode("utf-8")
        sig = sign_webhook(args.webhook_secret, raw)
        req = urllib.request.Request(
            f"{base}/api/payments/webhook",
            data=raw,
            headers={"Content-Type": "application/json", "X-Signature": sig},
            method="POST",
        )
        with urllib.request.urlopen(req, timeout=10) as resp:
            if resp.status != 200:
                return None

        st, _ = http_json(
            "POST",
            f"{base}/api/orders/{order_id}/status",
            {"status": "READY"},
            {"Authorization": f"Bearer {rest['token']}"},
        )
        if st == 200:
            with stats_lock:
                ready_times[order_id] = time.time()
            return order_id
        return None

    print(f"Creating and marking READY {args.orders} orders...")
    created_orders: list[str] = []
    with ThreadPoolExecutor(max_workers=20) as pool:
        futures = [pool.submit(create_and_ready_order, i) for i in range(args.orders)]
        for f in as_completed(futures):
            oid = f.result()
            if oid:
                created_orders.append(oid)

    def rider_worker(rider: dict) -> None:
        nonlocal delivered_count
        headers = {"Authorization": f"Bearer {rider['token']}"}
        while not stop_event.is_set():
            st, data = http_json("GET", f"{base}/api/riders/{rider['id']}/offers", None, headers)
            if st == 200:
                for offer in data.get("offers", []):
                    offer_id = offer["offer_id"]
                    order_id = offer["order_id"]
                    acc_st, _ = http_json(
                        "POST",
                        f"{base}/api/riders/{rider['id']}/offers/{offer_id}/accept",
                        None,
                        headers,
                    )
                    if acc_st == 200:
                        with stats_lock:
                            assignments.setdefault(order_id, []).append(rider["id"])
                            if order_id in ready_times:
                                dispatch_latencies.append(time.time() - ready_times[order_id])
                        http_json("POST", f"{base}/api/orders/{order_id}/status", {"status": "PICKED_UP"}, headers)
                        del_st, _ = http_json(
                            "POST", f"{base}/api/orders/{order_id}/status", {"status": "DELIVERED"}, headers
                        )
                        if del_st == 200:
                            with stats_lock:
                                delivered_count += 1
            time.sleep(0.5)

    print("Running concurrent rider offer-accept & delivery workers...")
    with ThreadPoolExecutor(max_workers=min(50, len(riders))) as rider_pool:
        for r in riders:
            rider_pool.submit(rider_worker, r)
        deadline = time.time() + 60.0
        while time.time() < deadline:
            with stats_lock:
                if delivered_count >= len(created_orders):
                    break
            time.sleep(1.0)
        stop_event.set()

    double_assigned = [oid for oid, rids in assignments.items() if len(rids) > 1]
    avg_latency = statistics.mean(dispatch_latencies) if dispatch_latencies else 0.0

    print("\n=== Tomato Live Simulator Report ===")
    print(f"Orders created & READY : {len(created_orders)} / {args.orders}")
    print(f"Orders delivered       : {delivered_count}")
    print(f"Double assignments     : {len(double_assigned)}")
    print(f"Avg dispatch latency   : {avg_latency:.3f}s")
    if double_assigned:
        raise SystemExit(f"ERROR: Double assignment detected on orders: {double_assigned}")


if __name__ == "__main__":
    main()
