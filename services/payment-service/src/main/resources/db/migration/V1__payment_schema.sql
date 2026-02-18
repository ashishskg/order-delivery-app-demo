CREATE TABLE IF NOT EXISTS payments (
    id               VARCHAR(36)   PRIMARY KEY,
    order_id         VARCHAR(36)   NOT NULL,
    amount           DECIMAL(19,2) NOT NULL,
    status           VARCHAR(50)   NOT NULL,
    idempotency_key  VARCHAR(255)  UNIQUE,
    external_id      VARCHAR(255),
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE INDEX idx_payments_order_id ON payments(order_id);
CREATE UNIQUE INDEX idx_payments_idempotency ON payments(idempotency_key);
