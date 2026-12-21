CREATE TABLE users (
    id          VARCHAR(64) PRIMARY KEY,
    role        VARCHAR(32) NOT NULL,
    capacity    INTEGER NOT NULL DEFAULT 1,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE orders (
    id              VARCHAR(64) PRIMARY KEY,
    customer_id     VARCHAR(64) NOT NULL REFERENCES users(id),
    restaurant_id   VARCHAR(64) NOT NULL,
    rider_id        VARCHAR(64) REFERENCES users(id),
    idempotency_key VARCHAR(128) NOT NULL UNIQUE,
    status          VARCHAR(32) NOT NULL,
    payment_status  VARCHAR(32) NOT NULL,
    total           NUMERIC(12, 2) NOT NULL,
    dest_lat        DOUBLE PRECISION NOT NULL,
    dest_lng        DOUBLE PRECISION NOT NULL,
    version         BIGINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE dispatch_offers (
    offer_id    VARCHAR(64) PRIMARY KEY,
    order_id    VARCHAR(64) NOT NULL REFERENCES orders(id),
    rider_id    VARCHAR(64) NOT NULL REFERENCES users(id),
    status      VARCHAR(32) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_dispatch_offers_order_rider UNIQUE (order_id, rider_id)
);

CREATE TABLE order_assignments (
    order_id    VARCHAR(64) PRIMARY KEY REFERENCES orders(id),
    rider_id    VARCHAR(64) NOT NULL REFERENCES users(id),
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE processed_webhook_events (
    event_id     VARCHAR(128) PRIMARY KEY,
    event_type   VARCHAR(64) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Indexes for order status lookups and active rider offer queries
CREATE INDEX idx_orders_status ON orders (status);
CREATE INDEX idx_orders_customer_id ON orders (customer_id);
CREATE INDEX idx_orders_rider_id ON orders (rider_id) WHERE rider_id IS NOT NULL;
CREATE INDEX idx_dispatch_offers_rider_status_expires ON dispatch_offers (rider_id, status, expires_at);
CREATE INDEX idx_dispatch_offers_order_id ON dispatch_offers (order_id);
