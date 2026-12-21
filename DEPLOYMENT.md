# Deployment configuration

![Deployment](deployment.png)

## Options
| Goal | Command |
|---|---|
| Database in Docker, app from source | `./run.sh` |
| Everything in containers | `docker compose up --build` |
| Tests | `make test` (database must be running) |
| Demonstration scenario | `scripts/demo.sh` |
| Database rules check | `scripts/check_constraints.sh -h localhost -U crop -d cropmarket` |

## Configuration
Environment variables (see `.env.example`): `DB_URL`, `DB_USER`, `DB_PASSWORD`. Business settings in `application.yml`:
`market.escrow-rate` (0.20), `market.price-floor-ratio` (0.60), `market.worker-delay-ms` (2000).

## Files
- `docker-compose.yml`: `db` (PostgreSQL 16, health check) and optional `app`.
- `Dockerfile`: multi-stage build (Maven with JDK 21, then a JRE-only image).
- `.github/workflows/ci.yml`: builds and tests with a PostgreSQL service on every push.

## Security notes
The passwords in the compose file are for local development only. Before any real deployment: change them, move them to
a secrets store, put TLS in front, add authentication, and do not expose port 5432.

## Status
Compose, Dockerfile and CI files are provided but have not been executed in the environment used for drafting. [[Record your own run result.]]
