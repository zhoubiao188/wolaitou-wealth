ALTER TABLE payments
    ADD COLUMN provider VARCHAR(32) NULL AFTER channel,
    ADD COLUMN qr_code VARCHAR(512) NULL AFTER platform_trade_no,
    ADD COLUMN buyer_id VARCHAR(64) NULL AFTER qr_code;
