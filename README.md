# B2B Algorithmic Crop Yield & Reverse Pricing Marketplace

Backend where smallholder farmers pool upcoming harvests to meet a restaurant chain's order. The unit price is
recalculated from explicit rules each time a supplier joins; when the target volume is reached a worker locks a
buyer deposit, creates clearing commands and notifications. Java 21, Spring Boot 3.5, PostgreSQL 16.
All seed prices are illustrative demonstration data, not market data.

## Quick start
Requirements: JDK 21, Maven 3.9, Docker.

    ./run.sh                 # starts PostgreSQL in Docker and the application
    # in another terminal:
    scripts/demo.sh          # runs the whole scenario and prints each step

Open http://localhost:8080/ (demo console) or http://localhost:8080/swagger-ui.html (API).
Everything in containers instead: `docker compose up --build`.
Tests (database must be running): `make test`.

## Architecture
REST layer (`api`) -> services (`service`) -> knowledge layer (`pricing`), integrity layer (`audit`, `domain/PoolTransitions`)
-> Spring Data repositories (`repo`) -> PostgreSQL (schema by Flyway, `src/main/resources/db/migration`).
`worker/ContractWorker` polls the database every 2 seconds, so pending work survives a restart.

## Pricing model
`price = base x (1 - volume discount) x season factor x freshness factor`, never below 60% of base.
Rules are attached to categories of the commodity taxonomy and inherited by descendants (nearest wins).
Every recalculation stores a plain-language explanation in `price_history`.

## Pool life cycle
OPEN -> TARGET_REACHED -> CONTRACTED -> DELIVERED; side exits: EXPIRED, CANCELLED, ESCROW_FAILED (retried after a top-up).
The allowed moves are one table in `domain/PoolTransitions`.

## Integrity and verification
Each price entry stores the SHA-256 hash of the previous entry; the contract has a fingerprint over price, volume,
parties, delivery date and shares plus a number `CP-YYYYMMDD-XXXXXXXX`.
`GET /api/pools/{id}/verification` recomputes both. A changed stored price is reported with its position.
Limit: the chain lives in the database it protects; publish the latest hash elsewhere in a real deployment.

## REST API
| Method and path | Purpose |
|---|---|
| GET /api/categories, /commodities, /suppliers, /buyers, /pools | List data |
| POST /api/suppliers, /api/buyers | Register participants |
| POST /api/buyers/{id}/top-up | Add funds; failed escrow is retried |
| POST /api/pools | Open a demand pool |
| POST /api/pools/{id}/contributions | Join and reprice |
| GET /api/pools/{id} | Pool, price history, escrow, commands, notifications |
| GET /api/pools/{id}/verification | Integrity check |
| POST /api/pools/{id}/delivery | Confirm delivery, charge the remainder, release the deposit |
| POST /api/pools/{id}/cancel | Cancel; a locked deposit is refunded |

Errors use RFC 9457 problem details, e.g. `quantityKg: must be greater than 0`.

## Configuration
`DB_URL`, `DB_USER`, `DB_PASSWORD` (see `.env.example`); `market.escrow-rate`, `market.price-floor-ratio`,
`market.worker-delay-ms` in `application.yml`.

## Project structure
    src/main/java/am/cropmarket/{api,service,pricing,audit,domain,repo,worker}
    src/main/resources/{application.yml,db/migration,static/index.html}
    src/test/java/am/cropmarket   PricingEngineTest, IntegrityTest, MarketFlowTest
    scripts/demo.sh   run.sh   Makefile   Dockerfile   docker-compose.yml   .github/workflows/ci.yml

## Accessibility (demo console)
Skip link, landmarks, labelled controls, live region for results and errors, visible focus, reduced-motion and
dark theme support. Contrast was not measured with a tool and no screen-reader test has been done.

## Troubleshooting
- `Connection refused` on start: the database is not up; run `docker compose up -d db`.
- Port 5432 in use: stop your local PostgreSQL or change the port mapping and `DB_URL`.
- Tests add rows to the database they run against; use a scratch database via `DB_URL`.

## Known limits
No authentication. Notifications are stored, not sent. Escrow, delivery and refund are simulated balance changes.
