# Test strategy

| Level | Where | What | Needs |
|---|---|---|---|
| Unit | `PricingEngineTest`, `IntegrityTest` | Pricing formula, hash chain, contract fingerprint, life-cycle table | JDK only |
| Integration | `MarketFlowTest` | Pooling, repricing, worker, escrow, delivery, cancel, tampering, concurrency, validation errors | PostgreSQL |
| Database rules | `scripts/check_constraints.sh` | 16 invalid or valid inserts and deletes | PostgreSQL |
| Scenario | `scripts/demo.sh` | Whole workflow through HTTP | Running app |

Run: `make test`. Integration tests add rows to the database they use; point `DB_URL` at a scratch database.

Status at drafting time: pricing and integrity logic checked with a plain-Java harness (20 checks pass); database rules check
passes 16 of 16 on PostgreSQL 16; JUnit and Spring tests written but not yet run. [[Record your own result.]]
