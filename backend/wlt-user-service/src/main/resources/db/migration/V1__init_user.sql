CREATE TABLE roles
(
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(64) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_roles_code (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE users
(
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(64)  NOT NULL,
    password      VARCHAR(100) NOT NULL,
    email         VARCHAR(128)          DEFAULT NULL,
    phone         VARCHAR(32)           DEFAULT NULL,
    status        INT          NOT NULL DEFAULT 0 COMMENT '0 正常，1 冻结',
    avatar        VARCHAR(512)          DEFAULT NULL,
    last_login_at DATETIME(6)           DEFAULT NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username),
    UNIQUE KEY uk_users_phone (phone),
    KEY idx_users_created_at (created_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE user_roles
(
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    KEY idx_user_roles_role_id (role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

INSERT INTO roles (id, code, name)
VALUES (1, 'ROLE_USER', '普通用户'),
       (2, 'ROLE_ADMIN', '管理员');

-- 演示账户：admin / admin123，demo / user123
INSERT INTO users (id, username, password, email, phone, status, avatar)
VALUES (1, 'admin', '$2a$10$wskwX8mu/qVw1h4o8L2KkONZtB7Dm5.LWX2tRJR89ylZ8Qj/G2rk.',
        'admin@wolaitou.cn', '13800000000', 0, NULL),
       (2, 'demo', '$2a$10$K59zFjMkiyV5uwOI7pBwaOWQfXDms4EV.e7sIHV3To4qSHDrvM87a',
        'demo@wolaitou.cn', '13900000000', 0, NULL);

INSERT INTO user_roles (user_id, role_id)
VALUES (1, 2),
       (2, 1);
