# Database design and data validation

PostgreSQL 16; schema managed by Flyway (`V1__schema.sql`, `V2__seed.sql`, `V3__integrity.sql`).
Hibernate runs with `ddl-auto: validate`, so the application refuses to start if entities and schema disagree.

![ER diagram](er.png)

## Design decisions
- **Taxonomy as a tree** (`category.parent_id`): rule tables (`volume_tier`, `season_factor`, `freshness_point`) attach to any
  category and are inherited by descendants, so a rule is stored once.
- **Money and quantities** are `NUMERIC` (never floating point): prices `NUMERIC(12,2)`, quantities `NUMERIC(12,2)`.
- **One row per fact:** `contribution` is unique per (pool, supplier); `escrow` is unique per pool; `clearing_command` is unique per contribution.
- **Concurrency:** `pool.version` (optimistic check) together with a pessimistic row lock in the service.
- **Integrity:** `price_history.prev_hash/entry_hash`, `pool.contract_digest/contract_number` (V3).
- **Auditability:** `price_history` is append-only in normal operation; every price carries its explanation.

## Validation in two layers
| Rule | API layer (Bean Validation) | Database layer |
|---|---|---|
| Quantity greater than zero | `@Positive` | `CHECK (quantity_kg > 0)` |
| Target volume greater than zero | `@Positive` | `CHECK (target_kg > 0)` |
| Delivery not before harvest | service check | `CHECK (delivery_date >= harvest_date)` |
| Base price greater than zero | n/a (seed data) | `CHECK (base_price > 0)` |
| Discount 0 to 90 percent | n/a | `CHECK (discount_pct BETWEEN 0 AND 90)` |
| Month 1 to 12 | n/a | `CHECK (month BETWEEN 1 AND 12)` |
| Non-negative balance | `@PositiveOrZero` | `CHECK (balance >= 0)` |
| One contribution per supplier per pool | service check | `UNIQUE (pool_id, supplier_id)` |
| One escrow per pool | service logic | `UNIQUE (pool_id)` |
| Referenced rows exist | service lookup | foreign keys |
| Digits and length limits | `@Digits`, `@Size` | column types |

The API gives a friendly message; the database is the last line of defence if code has a defect.
`scripts/check_constraints.sh` proves the database layer: 16 checks, all run in a rolled-back transaction.

## Changing the schema
Never edit an applied migration. Add `V4__...sql`. Run `scripts/check_constraints.sh` and `mvn test` afterwards.

## Limits
No indexes beyond keys and `idx_pool_status`; tuned for demonstration volumes only. Seed data is illustrative.
