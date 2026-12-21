# Tomato Live — Architecture

Tomato Live is a single-deployable Java 21 + Spring Boot modular monolith designed for ~50,000 orders/day (~0.6 avg orders/sec, ~5–15 peak orders/sec) with strict transactional correctness and low-latency live tracking.

## Component Diagram

```
                        +-------------------------------+
                        |   REST / SSE / OpenAPI (/docs)|
                        +---------------+---------------+
                                        |
                        +---------------v---------------+
                        |   Security & Error Advice     |
                        | (JWT Auth + ApiError Handler) |
                        +---------------+---------------+
                                        |
        +-------------------------------+-------------------------------+
        |               |               |               |               |
+-------v------+ +------v-------+ +-----v--------+ +----v-------+ +-----v-------+
|    orders    | |   payments   | |   dispatch   | |   riders   | |   support   |
| (state mach) | |  (webhooks)  | |  (offers)    | | (GEO/TTL)  | | (Spring AI) |
+-------+------+ +------+-------+ +-----+--------+ +----+-------+ +-----+-------+
        |               |               |               |               |
        +---------------+-------+-------+---------------+               |
                                |                       |               |
                        +-------v-------+       +-------v---------------v-------+
                        | PostgreSQL 16 |       |            Redis 7            |
                        | (ACID / Flyway|       | (GEO, 60s TTL, Pub/Sub, Vector|
                        |  Source Truth)|       +---------------+---------------+
                        +---------------+                       |
                                                        +-------v-------+
                                                        |   tracking    |
                                                        | (SSE Stream)  |
                                                        +---------------+
```

Additional supporting modules under `com.tomatolive`:
- `config`: environment-backed properties, Spring Security filter chain, OpenAPI metadata.
- `common`: uniform `ApiError` record, `ApiException`, and `@RestControllerAdvice`.
- `auth`: actor roles, principal model, JWT verification/issuance.
- `eval`: test-actor provisioning hooks gated by `EVAL_HOOKS_ENABLED`.

## Core Data Model Notes

Defined in `src/main/resources/db/migration/V1__init_schema.sql`:

- **`users`**: Actors (`CUSTOMER`, `RESTAURANT`, `RIDER`, `ADMIN`) with rider `capacity` (default `1`).
- **`orders`**: Order lifecycle state, `payment_status`, destination coordinates (`dest_lat`, `dest_lng`), `idempotency_key` (`UNIQUE`), and optimistic locking `version`.
- **`dispatch_offers`**: Time-bounded rider offers with `UNIQUE(order_id, rider_id)` so the same rider cannot receive duplicate offers for the same order.
- **`order_assignments`**: Authoritative assignment table keyed by `order_id PRIMARY KEY`.
- **`processed_webhook_events`**: Idempotency log keyed by `event_id PRIMARY KEY`.

## Concurrency Invariants

1. **No Double Assignment**:
   `order_assignments.order_id` is a `PRIMARY KEY`. Accepting an offer inserts into `order_assignments` and conditionally updates `orders` (`rider_id IS NULL` + `version`) inside a single database transaction. Concurrent accepts fail cleanly with `409 Conflict`.
2. **Rider Capacity Guard**:
   During offer acceptance, the rider's active assignment count is checked inside the transaction (with row-level lock on the rider's `users` row) against `users.capacity`, preventing over-allocation under concurrent accepts.
3. **30s Offer Expiry**:
   `dispatch_offers.expires_at` is set to `created_at + 30s`. Acceptance requires `status = 'PENDING'` and `expires_at > NOW()` atomically in the database.
4. **60s Rider Offline TTL**:
   Rider heartbeats (`POST /api/riders/{id}/location`) refresh a Redis presence key with a 60-second TTL and update Redis GEO coordinates. Dispatch only considers riders whose presence key has not expired.
5. **Webhook Replay Protection**:
   `POST /api/payments/webhook` verifies `X-Signature: t=<unix>,v1=<hex HMAC-SHA256(secret, "<t>.<raw body>")>` against the raw request bytes using constant-time comparison (`MessageDigest.isEqual`), then inserts `event_id` into `processed_webhook_events` (`PRIMARY KEY`) so duplicate deliveries are safely ignored.

## Key Trade-Offs

- **Modular Monolith vs. Microservices**: Eliminates distributed transactions and network hops between `orders`, `dispatch`, and `payments`, while keeping strict package boundaries for future extraction if needed.
- **PostgreSQL as Source of Truth + Redis for Ephemeral State**: Strong ACID invariants live in PostgreSQL (`orders`, `order_assignments`, `processed_webhook_events`); high-churn ephemeral data (rider locations, 60s online TTL, live tracking Pub/Sub) lives in Redis.
- **SSE (`GET /api/orders/{id}/track`) over WebSocket**: Unidirectional server-to-client order/rider updates work over standard HTTP/1.1 & HTTP/2, play cleanly with automated REST/HTTP test harnesses, and avoid WebSocket handshake complexity.
