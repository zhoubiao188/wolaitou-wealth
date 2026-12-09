CREATE TABLE banners
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    title      VARCHAR(128) NOT NULL,
    subtitle   VARCHAR(255)          DEFAULT NULL,
    image_url  VARCHAR(512)          DEFAULT NULL,
    link_url   VARCHAR(512)          DEFAULT NULL,
    tag        VARCHAR(32)           DEFAULT NULL,
    sort_order INT          NOT NULL DEFAULT 0,
    enabled    TINYINT(1)   NOT NULL DEFAULT 1,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_banners_enabled (enabled, sort_order)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE help_articles
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    category   VARCHAR(64)  NOT NULL,
    question   VARCHAR(255) NOT NULL,
    answer     TEXT         NOT NULL,
    sort_order INT          NOT NULL DEFAULT 0,
    enabled    TINYINT(1)   NOT NULL DEFAULT 1,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_help_category (category, enabled, sort_order)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

INSERT INTO banners (title, subtitle, image_url, link_url, tag, sort_order, enabled)
VALUES ('稳健理财，从一笔小目标开始', '精选银行理财，起投低至 1,000 元，让每一分钱都认真生长', '/images/banner-1.svg',
        '/products', '稳健优选', 1, 1),
       ('年末加息季 · 精选产品', '90 天到 3 年期限，多档风险等级，总有一款适合你', '/images/banner-2.svg',
        '/products?sort=rate_desc', '限时活动', 2, 1),
       ('新客专享 45 天', '3.28% 业绩比较基准，10,000 元起投，新客的第一份理财礼物', '/images/banner-3.svg',
        '/products?termRange=31-90', '新客礼遇', 3, 1);

INSERT INTO help_articles (category, question, answer, sort_order, enabled)
VALUES ('常见问题', '我来投是什么平台？',
        '我来投是一个专注于银行理财的信息服务平台。我们聚合多家银行的稳健型理财产品，帮助用户更高效地比较期限、收益与风险，并提供从选购到持有的一站式体验。', 1, 1),
       ('常见问题', '投资有风险吗？',
        '任何投资都存在风险。平台展示的收益率均为业绩比较基准或预期年化收益率，不代表实际收益。请在购买前仔细阅读产品说明与风险揭示书，并根据自身风险承受能力做出决策。', 2, 1),
       ('购买指南', '如何购买理财产品？',
        '登录后进入「理财产品」页面，选择心仪产品并进入详情页。输入符合起投金额和递增规则的购买金额，确认订单后完成支付即可。支付成功后，订单会显示在「我的账户 - 我的订单」中。', 1, 1),
       ('购买指南', '起投金额和递增金额是什么意思？',
        '起投金额是购买该产品的最低金额；递增金额是在起投金额基础上每次追加购买的最小单位。例如起投 10,000 元、递增 1,000 元时，可购买 10,000 元、11,000 元、12,000 元等金额。', 2, 1),
       ('购买指南', '产品到期后资金何时到账？',
        '产品到期后，资金通常会在 1-3 个工作日内返回您的平台账户。具体到账时间以产品说明书中的清算规则为准，遇节假日可能顺延。', 3, 1),
       ('支付与提现', '支持哪些支付方式？',
        '当前演示环境使用模拟支付宝支付流程，您可以完整体验下单、扫码、支付结果查询等环节。正式环境可接入支付宝、微信支付及银行卡快捷支付。', 1, 1),
       ('支付与提现', '支付失败怎么办？',
        '请先确认支付单是否已过期（有效期为 15 分钟）。如已过期，可在订单详情页重新发起支付；如扣款成功但订单未更新，请保留支付凭证并联系客服处理。', 2, 1),
       ('账户安全', '如何修改登录密码？',
        '登录后进入「我的账户 - 账户设置」，输入原密码和新密码即可完成修改。建议使用字母、数字与符号组合的强密码，并定期更换。', 1, 1),
       ('账户安全', '忘记密码怎么办？',
        '在登录页点击「忘记密码」，通过注册手机号获取短信验证码后即可重置密码。为保障账户安全，验证码 5 分钟内有效且只能使用一次。', 2, 1),
       ('银行支持', '平台支持哪些银行？',
        '平台展示的理财产品来自招商银行、工商银行、建设银行、中国银行、交通银行、中信银行、浦发银行、兴业银行等多家机构。具体在售产品以产品列表页为准。', 1, 1),
       ('银行支持', '为什么不同银行收益率不同？',
        '产品收益率受期限、资产投向、风险等级、发行机构资金成本等多重因素影响。通常期限越长、风险等级越高，业绩比较基准也相对更高，但不代表实际收益。', 2, 1);
