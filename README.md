# Tomato Live

Food-delivery dispatch and live tracking engine built with Java 21, Spring Boot, PostgreSQL 16, and Redis 7.

## Prerequisites

- Java 21
- Docker & Docker Compose
- Maven Wrapper (`./mvnw` / `mvnw.cmd`)

## Local Setup

1. **Copy environment variables:**
   ```bash
   cp .env.example .env
   ```
   Set a strong `JWT_SECRET` in `.env` for non-local use.

2. **Start PostgreSQL 16 and Redis 7:**
   ```bash
   docker compose up -d
   ```
   Verify both containers report `healthy`:
   ```bash
   docker compose ps
   ```

3. **Run the application:**
   ```bash
   ./mvnw spring-boot:run
   ```
   (On Windows PowerShell: `.\mvnw.cmd spring-boot:run`)

4. **Verify OpenAPI docs:**
   - Swagger UI: `http://localhost:8080/docs`
   - OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Feature Status (M1–M7)

| Milestone | Scope | Status |
| --- | --- | --- |
| M1 | Foundational skeleton, Docker, Flyway `V1` schema, `ApiError`, OpenAPI, route stubs | Done |
| M2 | JWT auth, role guards, `POST /api/eval/actors` | Planned |
| M3 | Order creation, idempotency, state machine, optimistic locking | Planned |
| M4 | Payment webhook signature verification, replay protection, payment transitions | Planned |
| M5 | Rider GEO/TTL heartbeats, dispatch offers, atomic acceptance & capacity guard | Planned |
| M6 | Live order tracking via Redis Pub/Sub + SSE | Planned |
| M7 | Support Q&A (`POST /api/support/ask`) with Spring AI + Redis vector store | Planned |

## AI Usage Log

_Placeholder: record AI-assisted design, code generation, and verification notes per milestone here._
