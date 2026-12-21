#!/usr/bin/env bash
# Runs the demonstration scenario against a running application and prints each step.
# Usage: scripts/demo.sh [base-url]
set -euo pipefail
BASE="${1:-http://localhost:8080}/api"
day() { date -d "+$1 days" +%F 2>/dev/null || date -v+"$1"d +%F; }   # GNU or BSD date
post() { curl -sS -X POST "$BASE$1" -H 'Content-Type: application/json' ${2:+-d "$2"}; }
show() { printf '\n== %s\n%s\n' "$1" "$2"; }

HARVEST=$(day 30); DELIVERY=$(day 31)
R=$(post /pools "{\"buyerId\":1,\"commodityId\":1,\"targetKg\":1000,\"harvestDate\":\"$HARVEST\",\"deliveryDate\":\"$DELIVERY\"}")
show "1. Pool opened (expect unitPrice 400.00)" "$R"
ID=$(printf '%s' "$R" | sed -n 's/.*"id": *\([0-9]*\).*/\1/p' | head -1)
[ -n "$ID" ] || { echo "Could not read the pool id"; exit 1; }

show "2. Farm A joins with 600 kg (expect 380.00)" "$(post /pools/$ID/contributions '{"supplierId":1,"quantityKg":600}')"
show "3. Farm B joins with 400 kg (expect 360.00, TARGET_REACHED)" "$(post /pools/$ID/contributions '{"supplierId":2,"quantityKg":400}')"
echo; echo "Waiting for the contract worker..."; sleep 4
show "4. Pool after automation (expect CONTRACTED, escrow 72000.00)" "$(curl -sS "$BASE/pools/$ID")"
show "5. Integrity check (expect priceHistoryIntact true, contractIntact true)" "$(curl -sS "$BASE/pools/$ID/verification")"
show "6. Delivery confirmed (expect DELIVERED)" "$(post /pools/$ID/delivery)"
show "7. Invalid input gives a readable error" "$(post /pools/$ID/contributions '{"supplierId":1,"quantityKg":-5}')"
printf '\nTamper test (optional): change a stored price, then re-run verification:\n'
printf '  docker compose exec db psql -U crop -d cropmarket -c "update price_history set unit_price = 1 where pool_id = %s and pooled_kg = 600"\n' "$ID"
printf '  curl %s/pools/%s/verification\n' "$BASE" "$ID"
