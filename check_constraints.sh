#!/usr/bin/env bash
# Checks that the database itself rejects invalid data. Everything runs in one transaction that is rolled back.
# Usage: scripts/check_constraints.sh [psql connection args]   e.g. -h localhost -U crop -d cropmarket
set -euo pipefail
psql "$@" -v ON_ERROR_STOP=1 -X -q -o /dev/null <<'SQL'
BEGIN;
CREATE FUNCTION pg_temp.expect_reject(label text, stmt text, expected text) RETURNS void LANGUAGE plpgsql AS $$
BEGIN
  EXECUTE stmt;
  RAISE NOTICE 'FAIL  % (statement was accepted)', label;
EXCEPTION WHEN OTHERS THEN
  IF SQLSTATE = expected THEN RAISE NOTICE 'PASS  % -> rejected (%)', label, SQLSTATE;
  ELSE RAISE NOTICE 'FAIL  % (got %, expected %)', label, SQLSTATE, expected; END IF;
END $$;

-- positive control: a valid pool must be accepted
INSERT INTO pool (buyer_id, commodity_id, target_kg, unit_price, harvest_date, delivery_date, status)
VALUES (1, 1, 1000, 400, '2027-06-01', '2027-06-02', 'OPEN');
DO $$ BEGIN RAISE NOTICE 'PASS  valid pool -> accepted'; END $$;

SELECT pg_temp.expect_reject('commodity base price 0', $q$INSERT INTO commodity VALUES (99,'X',2,0,5)$q$, '23514');
SELECT pg_temp.expect_reject('commodity shelf life 0', $q$INSERT INTO commodity VALUES (99,'X',2,10,0)$q$, '23514');
SELECT pg_temp.expect_reject('commodity in unknown category', $q$INSERT INTO commodity VALUES (99,'X',777,10,5)$q$, '23503');
SELECT pg_temp.expect_reject('volume discount 95 percent', $q$INSERT INTO volume_tier (category_id,min_kg,discount_pct) VALUES (2,50,95)$q$, '23514');
SELECT pg_temp.expect_reject('duplicate volume tier', $q$INSERT INTO volume_tier (category_id,min_kg,discount_pct) VALUES (1,500,7)$q$, '23505');
SELECT pg_temp.expect_reject('season month 13', $q$INSERT INTO season_factor (category_id,month,factor) VALUES (1,13,1)$q$, '23514');
SELECT pg_temp.expect_reject('freshness fraction 1.5', $q$INSERT INTO freshness_point (category_id,remaining_fraction,factor) VALUES (1,1.5,1)$q$, '23514');
SELECT pg_temp.expect_reject('buyer negative balance', $q$INSERT INTO buyer (name,balance) VALUES ('B',-1)$q$, '23514');
SELECT pg_temp.expect_reject('pool target 0 kg', $q$INSERT INTO pool (buyer_id,commodity_id,target_kg,unit_price,harvest_date,delivery_date,status) VALUES (1,1,0,400,'2027-06-01','2027-06-02','OPEN')$q$, '23514');
SELECT pg_temp.expect_reject('pool delivery before harvest', $q$INSERT INTO pool (buyer_id,commodity_id,target_kg,unit_price,harvest_date,delivery_date,status) VALUES (1,1,10,400,'2027-06-02','2027-06-01','OPEN')$q$, '23514');
SELECT pg_temp.expect_reject('pool for unknown buyer', $q$INSERT INTO pool (buyer_id,commodity_id,target_kg,unit_price,harvest_date,delivery_date,status) VALUES (999,1,10,400,'2027-06-01','2027-06-02','OPEN')$q$, '23503');
SELECT pg_temp.expect_reject('contribution of 0 kg', $q$INSERT INTO contribution (pool_id,supplier_id,quantity_kg) VALUES ((SELECT max(id) FROM pool),1,0)$q$, '23514');
INSERT INTO contribution (pool_id,supplier_id,quantity_kg) VALUES ((SELECT max(id) FROM pool),1,100);
SELECT pg_temp.expect_reject('same supplier twice in one pool', $q$INSERT INTO contribution (pool_id,supplier_id,quantity_kg) VALUES ((SELECT max(id) FROM pool),1,50)$q$, '23505');
INSERT INTO escrow (pool_id,buyer_id,amount,locked_at) VALUES ((SELECT max(id) FROM pool),1,10,now());
SELECT pg_temp.expect_reject('second escrow for one pool', $q$INSERT INTO escrow (pool_id,buyer_id,amount,locked_at) VALUES ((SELECT max(id) FROM pool),1,10,now())$q$, '23505');
SELECT pg_temp.expect_reject('delete category still in use', $q$DELETE FROM category WHERE id = 2$q$, '23503');
ROLLBACK;
SQL
