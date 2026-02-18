CREATE TABLE IF NOT EXISTS orders (
    id         VARCHAR(36)  PRIMARY KEY,
    user_id    VARCHAR(36)   NOT NULL,
    status     VARCHAR(50)   NOT NULL,
    total      DECIMAL(19,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS order_items (
    id         VARCHAR(36)  PRIMARY KEY,
    order_id   VARCHAR(36)   NOT NULL,
    product_id VARCHAR(36)   NOT NULL,
    quantity   INT           NOT NULL,
    price      DECIMAL(19,2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_order_items_order_id ON order_items(order_id);
