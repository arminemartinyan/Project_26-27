#!/usr/bin/env bash
# One-command local start: database in Docker, application with Maven.
set -euo pipefail
cd "$(dirname "$0")"
command -v java >/dev/null || { echo "Java 21 is required"; exit 1; }
command -v mvn  >/dev/null || { echo "Maven 3.9 is required"; exit 1; }
command -v docker >/dev/null || { echo "Docker is required (or start your own PostgreSQL, see .env.example)"; exit 1; }
docker compose up -d db
echo "Waiting for PostgreSQL..."
for _ in $(seq 1 30); do
  docker compose exec -T db pg_isready -U crop -d cropmarket >/dev/null 2>&1 && break
  sleep 2
done
echo "Starting the application: http://localhost:8080/  (Ctrl+C to stop)"
exec mvn -B spring-boot:run
