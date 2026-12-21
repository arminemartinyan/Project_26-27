-- Tamper-evident price history, contract identity, escrow life cycle
ALTER TABLE price_history ADD COLUMN prev_hash  VARCHAR(64) NOT NULL DEFAULT '';
ALTER TABLE price_history ADD COLUMN entry_hash VARCHAR(64) NOT NULL DEFAULT '';
ALTER TABLE pool   ADD COLUMN contract_number VARCHAR(40);
ALTER TABLE pool   ADD COLUMN contract_digest VARCHAR(64);
ALTER TABLE escrow ADD COLUMN status VARCHAR(12) NOT NULL DEFAULT 'LOCKED';
