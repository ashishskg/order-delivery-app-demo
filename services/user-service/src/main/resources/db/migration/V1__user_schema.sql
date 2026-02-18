CREATE TABLE IF NOT EXISTS profiles (
    user_id     VARCHAR(36)  PRIMARY KEY,
    name        VARCHAR(255),
    address     VARCHAR(500),
    preferences VARCHAR(1000),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS audit_log (
    id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id    VARCHAR(36)  NOT NULL,
    action     VARCHAR(100) NOT NULL,
    details    VARCHAR(2000),
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_log_user_id ON audit_log(user_id);
