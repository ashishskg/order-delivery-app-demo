CREATE TABLE IF NOT EXISTS notifications (
    id         VARCHAR(36)  PRIMARY KEY,
    user_id    VARCHAR(36)   NOT NULL,
    channel    VARCHAR(50)   NOT NULL,
    payload    VARCHAR(2000),
    status     VARCHAR(50)   NOT NULL,
    sent_at    TIMESTAMP,
    created_at TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_notifications_user_id ON notifications(user_id);
CREATE INDEX idx_notifications_status ON notifications(status);
