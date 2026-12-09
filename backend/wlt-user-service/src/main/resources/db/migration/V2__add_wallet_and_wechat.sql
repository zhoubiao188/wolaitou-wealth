ALTER TABLE users
    ADD COLUMN balance DECIMAL(18, 2) NOT NULL DEFAULT 0.00 AFTER avatar,
    ADD COLUMN wechat_openid VARCHAR(64) NULL AFTER balance,
    ADD COLUMN wechat_unionid VARCHAR(64) NULL AFTER wechat_openid,
    ADD UNIQUE KEY uk_users_wechat_openid (wechat_openid);

CREATE TABLE wallet_transactions
(
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    user_id      BIGINT         NOT NULL,
    type         VARCHAR(32)    NOT NULL COMMENT 'RECHARGE / CONSUME / REFUND',
    amount       DECIMAL(18, 2) NOT NULL,
    reference_no VARCHAR(64)    NOT NULL,
    remark       VARCHAR(255)            DEFAULT NULL,
    created_at   DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_wallet_reference (reference_no),
    KEY idx_wallet_user (user_id, created_at),
    CONSTRAINT fk_wallet_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
