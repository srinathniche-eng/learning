# Movie Booking — Java Microservices

A learning project that models a cinema ticket-booking system as four Spring Boot
microservices. It focuses on three hard problems:

- **Seat locking with a TTL** — a seat is held only temporarily while a customer pays.
- **Concurrency** — two customers must never win the same seat.
- **Compensating transactions** — if payment fails after seats are held, the hold is
  released; if confirmation fails after payment, the charge is refunded (a Saga).

Robust, non-swallowing error handling is a first-class concern throughout: every
service returns a single, consistent error shape and failures always propagate.

## Services

| Service           | Port | Responsibility                                                        |
|-------------------|------|-----------------------------------------------------------------------|
| `movie-service`   | 8081 | Catalog of movies and scheduled shows (JPA + in-memory H2).           |
| `seat-service`    | 8082 | Seat inventory and concurrency-safe, TTL-based seat locking.          |
| `payment-service` | 8084 | Simulated payments with idempotency and refunds.                      |
| `booking-service` | 8083 | Orchestrates the booking Saga and runs compensating transactions.     |
| `rate-limiter-service` | 8085 | Distributed rate limiter (token-bucket / sliding-window; in-memory or Redis). |
| `common`          |  –   | Shared error model (`ApiError`), exceptions, and global handler.      |

## Rate limiter service

A standalone, interview-oriented deep-dive into rate limiting. It ships two
algorithms and two backends behind one `RateLimiter` interface, selected by
config:

- **Algorithms** — `TOKEN_BUCKET` (smooth, burst-tolerant) and `SLIDING_WINDOW`
  (a moving-window request log, immune to fixed-window boundary spikes).
- **Backends** — `memory` (single instance) or `redis` (distributed). The Redis
  implementations push the whole read-modify-write into a **single atomic Lua
  script**, so many app instances share one budget without races.

```
POST /api/ratelimit/check   {"key": "user-42", "permits": 1}
    -> 200 + X-RateLimit-Limit / X-RateLimit-Remaining        (allowed)
    -> 429 + Retry-After                                      (throttled)

GET  /api/demo/ping     # protected by RateLimitFilter, keyed by X-API-Key or IP
```

Configure via `ratelimit.*` (see `rate-limiter-service/src/main/resources/application.yml`):
`algorithm`, `backend`, `capacity`, `refill-tokens`, `refill-period`, `limit`, `window`.

**Why these choices (talking points):** atomic Lua vs. `GET`+`SET` races; token
bucket vs. sliding-window vs. fixed-window tradeoffs; per-key sorted-set eviction
(`ZREMRANGEBYSCORE`); `Retry-After` semantics; fail-open vs. fail-closed on Redis
outages. Correctness is proven by concurrency tests (100 threads never exceed the
limit) and Testcontainers-backed Redis tests that self-disable without Docker.

## Architecture

```
                       ┌───────────────┐
   POST /api/bookings  │ booking-service│  (Saga orchestrator + Resilience4j)
        ──────────────▶│    :8083       │
                       └──────┬─────────┘
              1. validate     │ 2. lock seats     3. charge / 4. confirm
              ┌───────────────┼───────────────────────────┐
              ▼               ▼                            ▼
      ┌──────────────┐ ┌──────────────┐            ┌──────────────┐
      │ movie-service│ │ seat-service │            │payment-service│
      │   :8081      │ │   :8082      │            │   :8084      │
      └──────────────┘ └──────────────┘            └──────────────┘
```

### Booking Saga (happy path and compensation)

1. **Validate show** via `movie-service`.
2. **Lock seats** via `seat-service` (atomic, all-or-nothing, TTL-bounded).
3. **Charge** via `payment-service` (with an `Idempotency-Key`).
   - On decline / failure → **release the seat lock** and propagate the error.
4. **Confirm the lock** (seats become `BOOKED`).
   - On failure after a successful charge → **refund the payment** and release the lock.

Compensation actions never throw and never mask the original error — they are logged,
and the initiating failure is always propagated to the client.

## Error handling design

- **One error shape everywhere.** Every service returns `common`'s `ApiError`
  (`timestamp`, `status`, `code`, `message`, `path`, `violations`) via a shared
  `@RestControllerAdvice`.
- **Stable `ErrorCode` enum** decoupled from HTTP status, so clients branch on intent.
- **Nothing is swallowed.** The catch-all handler logs the full stack trace at ERROR
  before returning a generic 500; expected errors log at WARN with the cause preserved.
- **Faithful cross-service propagation.** `booking-service` parses a downstream
  `ApiError` and rethrows the equivalent local exception (e.g. a downstream
  `SEAT_UNAVAILABLE` stays a 409, a payment decline stays a 402).
- **Transport failures become 503**, wrapped in `UpstreamServiceException` with the
  cause retained, and are the only thing Resilience4j retries.

## Build & test

```bash
mvn clean install      # builds all modules and runs unit + contract tests
```

Use `install` (not just `test`): the consumer contract test resolves the provider
stub jars from the local Maven repo, so the providers must be installed first.

Key tests:
- `SeatInventoryServiceTest` — 50-thread race proving only one caller wins a seat,
  all-or-nothing multi-seat locks, and TTL expiry/reclaim.
- `BookingServiceTest` — verifies compensation (release on decline, refund+release on
  confirm failure) and that the original error propagates.
- `PaymentServiceTest` — decline logic, idempotent replay, and idempotency conflicts.

### Contract tests (Spring Cloud Contract)

Consumer-driven contracts pin the HTTP API between `booking-service` (consumer) and
the `movie`/`seat`/`payment` services (providers). Contracts live in each provider's
`src/test/resources/contracts`.

- **Provider side** — the `spring-cloud-contract-maven-plugin` generates a
  verification test per contract (`MovieTest`, `SeatTest`, `PaymentTest`) that fires
  the request through the real controller and asserts the response matches the
  contract, and publishes a WireMock `stubs` jar.
- **Consumer side** — `BookingContractConsumerTest` boots `booking-service` with
  `@AutoConfigureStubRunner`, which stands up those stub jars as WireMock servers on
  the downstream ports and drives the booking saga's happy path against them. A
  breaking change to a provider's contract therefore fails the consumer's build.

## Run locally

```bash
mvn clean package
./scripts/run-all.sh      # starts all four services (logs in run/)
./scripts/demo.sh         # exercises success, double-book, and compensation
./scripts/stop-all.sh     # stops them
```

Or with Docker:

```bash
mvn clean package
docker compose up --build
```

`movie-service` seeds two movies and two shows on startup, so show `1` is bookable
immediately.

## Try it with curl

```bash
# See the seat map for show 1 (auto-initialized on first access)
curl localhost:8082/api/shows/1/seats

# Book two seats
curl -X POST localhost:8083/api/bookings -H 'Content-Type: application/json' -d '{
  "showId": 1, "seatIds": ["A1","A2"], "holderId": "alice",
  "currency": "USD", "cardNumber": "4111111111111111", "forceDecline": false
}'

# Force a declined payment (card ending 0000 or forceDecline=true) and watch the
# seat lock get released by compensation
curl -X POST localhost:8083/api/bookings -H 'Content-Type: application/json' -d '{
  "showId": 1, "seatIds": ["B1"], "holderId": "carol",
  "currency": "USD", "cardNumber": "4000000000000000", "forceDecline": true
}'
```

## Tech

Java 17 · Spring Boot 3.2 · Spring Web / Data JPA · Resilience4j · H2 · JUnit 5 · Mockito.
