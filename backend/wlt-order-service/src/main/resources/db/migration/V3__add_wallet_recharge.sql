ALTER TABLE payments
    ADD COLUMN biz_type VARCHAR(32) NOT NULL DEFAULT 'PRODUCT_ORDER' AFTER channel;

CREATE TABLE recharges
(
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    recharge_no VARCHAR(32)    NOT NULL,
    user_id     BIGINT         NOT NULL,
    amount      DECIMAL(18, 2) NOT NULL,
    status      VARCHAR(32)    NOT NULL,
    payment_no  VARCHAR(32)             DEFAULT NULL,
    created_at  DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_recharges_no (recharge_no),
    KEY idx_recharges_user (user_id, created_at),
    KEY idx_recharges_status (status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
