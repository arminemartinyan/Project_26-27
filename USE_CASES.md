# Requirements and user scenarios

![Use cases](use_cases.png)

## Actors
Farmer (supplier), restaurant buyer, operator, and the contract worker (a system actor).

## Scenarios
| ID | Actor | Scenario | Expected result |
|---|---|---|---|
| UC1 | Buyer | Opens a demand pool: commodity, target volume, harvest and delivery dates | Pool is OPEN; initial price is shown with its explanation |
| UC2 | Farmer | Joins the pool with a quantity | Volume and price are updated together; one entry per farmer per pool |
| UC3 | Farmer, buyer | Looks at the price and the reasons behind it | Price history lists volume, price and reason for every change |
| UC4 | Worker | Target volume reached | Deposit locked, clearing commands and notifications created, contract number issued |
| UC5 | Buyer | Balance too low at contract time | Pool becomes ESCROW_FAILED; after a top-up it is retried |
| UC6 | Buyer | Confirms delivery | Remainder charged, deposit released, status DELIVERED |
| UC7 | Buyer | Cancels a pool | Locked deposit refunded, status CANCELLED |
| UC8 | Operator, buyer | Verifies a pool | Price history chain and contract fingerprint reported intact or broken |
| UC9 | Anyone | Submits invalid data | Plain-language error naming the field and the rule |

## Non-functional requirements
Correct under concurrent joins; invalid data rejected at the API and again in the database; restart-safe automation;
a one-command local start; accessible demonstration console.

## Out of scope in this version
Authentication, real payments, real SMS or e-mail, quality grading.
