# Tomato Live

Food-delivery dispatch and live tracking engine built as a Java 21 + Spring Boot modular monolith backed by PostgreSQL 16 and Redis 7.

## Prerequisites

- Java 21
- Docker & Docker Compose
- Maven Wrapper (`./mvnw` / `.\mvnw.cmd`)

## Local Setup

1. **Configure environment variables:**
   ```bash
   cp .env.example .env
   ```
   Set a 256-bit+ `JWT_SECRET` (at least 32 bytes for HS256). For local/automated eval runs, keep `EVAL_HOOKS_ENABLED=true` and `PAYMENT_WEBHOOK_SECRET=whsec_aiopen_r2_test`.

2. **Start PostgreSQL 16 and Redis 7:**
   ```bash
   docker compose up -d
   docker compose ps
   ```

3. **Run the application:**
   ```bash
   ./mvnw spring-boot:run
   ```
   (On Windows PowerShell: `.\mvnw.cmd spring-boot:run`)

4. **Docker container build & run:**
   ```bash
   docker build -t tomato-live .
   docker run --rm -p 8080:8080 --env-file .env tomato-live
   ```

5. **OpenAPI / Swagger UI:**
   - Swagger UI: `http://localhost:8080/docs`
   - OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Feature Status (M1–M7 & G1–G2)

| Milestone | Scope | Status |
| --- | --- | --- |
| M1 | JWT Auth (`POST /api/auth/register`, `POST /api/auth/login`), RBAC, `POST /api/eval/actors` (`EVAL_HOOKS_ENABLED`), uniform `ApiError` | **DONE** |
| M2 | Orders (`POST /api/orders`, `GET /api/orders/{id}`, `POST /api/orders/{id}/status`), `Idempotency-Key`, strict state machine, `@Version` optimistic locking | **DONE** |
| M3 | Rider GEO coordinates (`riders:geo`) & 60s offline TTL (`rider:alive:{id}`) via `POST /api/riders/{id}/location` | **DONE** |
| M4 | Async Redis queue (`dispatch:queue:order-ready`), `DispatchWorker`, 30s offer TTL + expiry sweeper, `PESSIMISTIC_WRITE` + `order_assignments` PK | **DONE** |
| M5 | Live order tracking SSE (`GET /api/orders/{id}/track`) with `snapshot`, `status_update`, `location_update`, and dynamic Haversine `eta_seconds` / `eta_minutes` | **DONE** |
| M6 | Signed payment webhook (`POST /api/payments/webhook`), raw-body HMAC-SHA256 `X-Signature: t=<unix>,v1=<hex>`, 300s replay tolerance, `processed_webhook_events` idempotency, auto-accept `PLACED -> ACCEPTED` | **DONE** |
| M7 | Grounded support Q&A (`POST /api/support/ask`) with strict order ownership, optional `AI_API_KEY` OpenAI-compatible call, and deterministic fallback | **DONE** |
| G1 | Automated unit & concurrency/race tests (`M4OrderDispatchFlowTest`) | **DONE** |
| G2 | Load simulator (`scripts/simulator.py`) for 100 riders / 200+ orders | **DONE** |

## Key Engineering Guarantees

- **Zero Double Assignment & Capacity Cap**: `POST /api/riders/{id}/offers/{offerId}/accept` acquires a `PESSIMISTIC_WRITE` lock on the rider's `users` row, enforces `activeAssignments < users.capacity`, inserts into `order_assignments` (`PRIMARY KEY(order_id)` via `ON CONFLICT DO NOTHING`), and conditionally updates `orders` (`rider_id IS NULL AND status = 'READY'`).
- **30s Offer Timeout & Failover**: Offers expire 30s after creation; late or non-pending accepts return `409 Conflict` (`OFFER_NOT_AVAILABLE`), and `DispatchWorker` re-enqueues unassigned `READY` orders for the next nearest rider.
- **High-Frequency Rider Tracking**: `POST /api/riders/{id}/location` updates Redis GEO (`riders:geo`) and refreshes `rider:alive:{id}` with a 60s TTL; stale riders are pruned automatically during `GEOSEARCH`.
- **SSE Live Tracking (`GET /api/orders/{id}/track`)**: Emits `snapshot`, `status_update`, and `location_update` events containing `event_type`, `order_id`, `status`, `rider_id`, `lat`, `lng`, `eta_seconds`, `eta_minutes`, and `timestamp`.

## Load Simulator (G2)

```bash
python scripts/simulator.py --base-url http://localhost:8080 --riders 100 --orders 200
```

## AI Usage Log

- Used AI coding assistance (Gemini) for modular monolith scaffolding, Flyway schema migrations (`V1`, `V2`), HMAC webhook verification, Redis GEO/queue dispatch worker, SSE tracking with Haversine ETA, and JUnit/Mockito race-condition tests. All endpoints, SQL constraints, and test suites were reviewed and verified with `.\mvnw.cmd test`.
