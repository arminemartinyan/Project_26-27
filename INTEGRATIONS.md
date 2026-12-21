# Integration specifications (external services)

Status: **specification and research only.** The current application simulates payments and stores notifications in the
database. This document describes how real services would be attached without changing the core rules.

![Integration design](integration.png)

## 1. Research summary
| Need | Options found | Findings relevant to this project | Decision |
|---|---|---|---|
| Card and wallet payments in AMD | ArCa-connected banks (for example Ameriabank vPOS, ACBA), Idram, Telcell | ArCa is the national card switching network and merchant acquiring runs through commercial banks; Idram and Telcell offer API endpoints for payment requests and confirmations; the ArCa integration manual is available in Russian; sandbox access follows after initial setup (Armenian Lawyer, 2026a, 2026b) | Use a bank or wallet adapter behind a port; choose the provider with the bank that will hold the buyer deposits |
| Escrow semantics | Card gateways accept payments; they do not by themselves provide escrow | A true escrow (funds held for several suppliers until delivery) needs an agreement with a bank or licensed operator. This is an open legal and commercial question | Model hold, capture, release and refund as separate operations so a bank product can be mapped onto them |
| SMS to farmers | International SMS APIs and aggregators | Numbers should be in E.164 form (+374...) and a pre-registered alphanumeric sender ID improves delivery (Sent, n.d.); one aggregator states that VivaCell requires sender ID or content whitelisting (BudgetSMS, n.d.); messages with non-GSM characters such as Armenian script use UCS-2 encoding, 70 characters per segment (Sent, n.d.) | SMS adapter with short templates; keep message text under one UCS-2 segment where possible |
| E-mail | Any SMTP or transactional e-mail API | Not researched in depth | Same port as SMS, different channel |

## 2. Ports (interfaces)
```java
public interface PaymentGateway {
    HoldResult hold(String buyerRef, BigDecimal amountAmd, String idempotencyKey);     // lock a deposit
    CaptureResult capture(String holdId, BigDecimal amountAmd, String idempotencyKey); // take payment on delivery
    void release(String holdId, String idempotencyKey);                                // unlock without charging
    RefundResult refund(String holdId, BigDecimal amountAmd, String idempotencyKey);
}
public interface NotificationSender {
    SendResult send(Channel channel, String recipient, String template, Map<String,String> params);
}
```
Mapping to the existing flow:
| Existing method | Port call |
|---|---|
| `ContractService.execute` (deposit) | `hold` |
| `ContractService.confirmDelivery` | `capture` of the remainder; supplier payouts from the clearing commands |
| `ContractService.cancel` | `refund` or `release` |
| rows in `notification` | picked up by a sender worker and passed to `NotificationSender` |

## 3. Rules every adapter must follow
1. **Idempotency:** the idempotency key is `pool-<id>-<operation>`; repeating a call must not charge twice.
2. **Timeouts and retries:** time out after 10 s; retry with back-off up to 5 times; after that mark the pool for operator attention.
3. **Callbacks:** providers confirm asynchronously. Endpoint `POST /api/integrations/payments/callback`; verify an HMAC-SHA256
   signature over the raw body with a shared secret; reject unsigned or replayed requests (timestamp window 5 minutes).
4. **Money:** amounts are decimal AMD with two digits; never floating point.
5. **Secrets:** read from environment variables or a secrets store; never commit them.
6. **No personal data in logs:** log references and amounts only.

## 4. Data contract examples
Hold request (internal):
```json
{ "buyerRef": "buyer-1", "amountAmd": "72000.00", "idempotencyKey": "pool-17-hold" }
```
Provider callback (illustrative; real field names come from the chosen provider):
```json
{ "holdId": "H-9F2A", "status": "CAPTURED", "amountAmd": "288000.00", "timestamp": "2027-06-03T09:00:00Z" }
```
Notification template (short, one UCS-2 segment):
`Dispatch {kg} kg by {date} at {price} AMD/kg. Pool {pool}.`

## 5. Schema changes needed (proposed V4)
```sql
ALTER TABLE notification ADD COLUMN channel VARCHAR(10) NOT NULL DEFAULT 'SMS';
ALTER TABLE notification ADD COLUMN sent_at TIMESTAMPTZ;
ALTER TABLE notification ADD COLUMN attempts INT NOT NULL DEFAULT 0;
ALTER TABLE escrow ADD COLUMN provider_ref VARCHAR(60);
```
Not yet added to the migrations. Add it only when an adapter exists.

## 6. Test plan
Contract tests against a fake provider that can delay, fail, repeat and reorder callbacks; the same tests later run against
the provider sandbox. Check idempotency, signature rejection and refund after a failed capture.

## 7. Open questions
Which bank holds deposits; whether the legal form permits pooled escrow; who pays transaction fees; data protection
obligations for farmer phone numbers.

## References
- Armenian Lawyer. (2026a). *Payment gateways and fintech solutions for businesses in Armenia (2026 guide)*. https://armenian-lawyer.com/business-immigration/payment-gateways-fintech-armenia/
- Armenian Lawyer. (2026b). *Integrating global payment gateways with Armenian business operations: Legal and technical considerations*. https://armenian-lawyer.com/business-immigration/armenian-business-global-payment-integration-guide
- BudgetSMS. (n.d.). *SMS gateway for Armenia*. https://budgetsms.net/sms-gateway-pricing/am/armenia
- Sent. (n.d.). *SMS API integration for Armenia*. https://sent.dm/resources/am_sms_guidance

These are secondary, commercial sources. Confirm every provider detail in the provider's own documentation before building.
