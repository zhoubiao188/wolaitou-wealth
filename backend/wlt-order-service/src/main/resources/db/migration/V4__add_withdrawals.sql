ALTER TABLE recharges
    ADD COLUMN channel VARCHAR(16) NOT NULL DEFAULT 'ALIPAY' AFTER payment_no;

CREATE TABLE withdrawals
(
    id                    BIGINT         NOT NULL AUTO_INCREMENT,
    withdrawal_no         VARCHAR(32)    NOT NULL,
    user_id               BIGINT         NOT NULL,
    username              VARCHAR(64)             DEFAULT NULL,
    amount                DECIMAL(18, 2) NOT NULL,
    channel               VARCHAR(16)    NOT NULL COMMENT 'ALIPAY / WECHAT',
    account               VARCHAR(128)            DEFAULT NULL COMMENT '支付宝登录号；微信提现为空',
    real_name             VARCHAR(64)             DEFAULT NULL,
    mode                  VARCHAR(16)    NOT NULL COMMENT 'MOCK / REAL',
    status                VARCHAR(32)    NOT NULL,
    reviewer_id           BIGINT                  DEFAULT NULL,
    reviewer_name         VARCHAR(64)             DEFAULT NULL,
    review_remark         VARCHAR(255)            DEFAULT NULL,
    reviewed_at           DATETIME(6)             DEFAULT NULL,
    transfer_no           VARCHAR(64)             DEFAULT NULL,
    transfer_bill_no      VARCHAR(64)             DEFAULT NULL,
    package_info          VARCHAR(512)            DEFAULT NULL,
    fail_reason           VARCHAR(255)            DEFAULT NULL,
    transfer_requested_at DATETIME(6)             DEFAULT NULL,
    retry_count           INT            NOT NULL DEFAULT 0,
    created_at            DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at            DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_withdrawals_no (withdrawal_no),
    KEY idx_withdrawals_user (user_id, created_at),
    KEY idx_withdrawals_status (status, created_at),
    KEY idx_withdrawals_channel (channel)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;
