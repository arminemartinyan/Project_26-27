#!/usr/bin/env bash
# Runs the real pricing, integrity and life-cycle classes with only a JDK (no Maven, no database).
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
javac -d "$OUT" src/main/java/am/cropmarket/audit/*.java src/main/java/am/cropmarket/domain/PoolStatus.java \
  src/main/java/am/cropmarket/domain/PoolTransitions.java src/main/java/am/cropmarket/pricing/{PriceRules,PriceQuote,PricingEngine}.java \
  scripts/IntegrityDemo.java
java -cp "$OUT" IntegrityDemo
