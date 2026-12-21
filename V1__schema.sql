-- Wholesale commodity taxonomy: categories form a tree
CREATE TABLE category (
    id        BIGINT PRIMARY KEY,
    name      VARCHAR(80) NOT NULL,
    parent_id BIGINT REFERENCES category(id)
);
CREATE TABLE commodity (
    id              BIGINT PRIMARY KEY,
    name            VARCHAR(80) NOT NULL,
    category_id     BIGINT NOT NULL REFERENCES category(id),
    base_price      NUMERIC(12,2) NOT NULL CHECK (base_price > 0),  -- AMD per kg
    shelf_life_days INT NOT NULL CHECK (shelf_life_days > 0)
);
-- Rule curves, attached to a category and inherited by its descendants
CREATE TABLE volume_tier (
    id           BIGSERIAL PRIMARY KEY,
    category_id  BIGINT NOT NULL REFERENCES category(id),
    min_kg       NUMERIC(12,2) NOT NULL,
    discount_pct NUMERIC(5,2) NOT NULL CHECK (discount_pct BETWEEN 0 AND 90),
    UNIQUE (category_id, min_kg)
);
CREATE TABLE season_factor (
    id          BIGSERIAL PRIMARY KEY,
    category_id BIGINT NOT NULL REFERENCES category(id),
    month       INT NOT NULL CHECK (month BETWEEN 1 AND 12),
    factor      NUMERIC(5,3) NOT NULL CHECK (factor > 0),
    UNIQUE (category_id, month)
);
CREATE TABLE freshness_point (
    id                 BIGSERIAL PRIMARY KEY,
    category_id        BIGINT NOT NULL REFERENCES category(id),
    remaining_fraction NUMERIC(4,3) NOT NULL CHECK (remaining_fraction BETWEEN 0 AND 1),
    factor             NUMERIC(5,3) NOT NULL CHECK (factor > 0),
    UNIQUE (category_id, remaining_fraction)
);

CREATE TABLE supplier (
    id     BIGSERIAL PRIMARY KEY,
    name   VARCHAR(120) NOT NULL,
    region VARCHAR(80)  NOT NULL
);
CREATE TABLE buyer (
    id      BIGSERIAL PRIMARY KEY,
    name    VARCHAR(120) NOT NULL,
    balance NUMERIC(14,2) NOT NULL CHECK (balance >= 0)
);
CREATE TABLE pool (
    id             BIGSERIAL PRIMARY KEY,
    buyer_id       BIGINT NOT NULL REFERENCES buyer(id),
    commodity_id   BIGINT NOT NULL REFERENCES commodity(id),
    target_kg      NUMERIC(12,2) NOT NULL CHECK (target_kg > 0),
    pooled_kg      NUMERIC(12,2) NOT NULL DEFAULT 0,
    unit_price     NUMERIC(12,2) NOT NULL,
    harvest_date   DATE NOT NULL,
    delivery_date  DATE NOT NULL CHECK (delivery_date >= harvest_date),
    status         VARCHAR(20) NOT NULL,
    version        BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE contribution (
    id          BIGSERIAL PRIMARY KEY,
    pool_id     BIGINT NOT NULL REFERENCES pool(id),
    supplier_id BIGINT NOT NULL REFERENCES supplier(id),
    quantity_kg NUMERIC(12,2) NOT NULL CHECK (quantity_kg > 0),
    UNIQUE (pool_id, supplier_id)
);
CREATE TABLE price_history (
    id          BIGSERIAL PRIMARY KEY,
    pool_id     BIGINT NOT NULL REFERENCES pool(id),
    pooled_kg   NUMERIC(12,2) NOT NULL,
    unit_price  NUMERIC(12,2) NOT NULL,
    explanation VARCHAR(500) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL
);
CREATE TABLE escrow (
    id        BIGSERIAL PRIMARY KEY,
    pool_id   BIGINT NOT NULL UNIQUE REFERENCES pool(id),
    buyer_id  BIGINT NOT NULL REFERENCES buyer(id),
    amount    NUMERIC(14,2) NOT NULL,
    locked_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE clearing_command (
    id              BIGSERIAL PRIMARY KEY,
    contribution_id BIGINT NOT NULL UNIQUE REFERENCES contribution(id),
    quantity_kg     NUMERIC(12,2) NOT NULL,
    payout          NUMERIC(14,2) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL
);
CREATE TABLE notification (
    id             BIGSERIAL PRIMARY KEY,
    pool_id        BIGINT NOT NULL REFERENCES pool(id),
    recipient      VARCHAR(160) NOT NULL,
    message        VARCHAR(500) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_pool_status ON pool(status);
