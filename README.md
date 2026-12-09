# 我来投 · WLT Wealth 2.0

> 精选银行理财产品，用更透明的方式呈现期限、收益与风险。
> 一个完全重构的现代化理财平台示例：**Vue 3 用户端 + React 19 运营后台 + Spring Boot 3.5 / Spring Cloud 2025 微服务**。
>
> **旧版仓库（2019 年 Vue 2 + Spring Cloud Greenwich 版）**：<https://github.com/zhoubiao188/wolaitou>

[![Java](https://img.shields.io/badge/Java-17+-0e5c4a)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6db33f)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.0.3-6db33f)](https://spring.io/projects/spring-cloud)
[![Vue](https://img.shields.io/badge/Vue-3.5-42b883)](https://vuejs.org/)
[![React](https://img.shields.io/badge/React-19-61dafb)](https://react.dev/)
[![License](https://img.shields.io/badge/License-MIT-bd8638)](./LICENSE)

---

## 项目概览

原项目（[旧版仓库](https://github.com/zhoubiao188/wolaitou)）是 2019 年基于 Spring Boot 2.1 + Spring Cloud Greenwich + Vue 2 + Element UI 的课程/演示项目。本次重构保留了「用户、产品、订单、支付、内容」的核心业务域，并重新设计为：

- **两套独立前端体系**：Vue 3 面向投资用户，React 19 面向运营人员，各自拥有独立的路由、状态管理与设计语言。
- **面向 Spring Boot 3 的微服务拆分**：网关、认证、用户、产品、订单、内容、后台聚合服务，独立 schema、独立部署、服务间 Feign 调用。
- **可真实跑通的业务闭环**：注册登录 → 产品筛选 → 收益试算 → 下单 → 支付 → 订单/资产查询 → 后台运营。
- **可切换的支付通道**：完整接入支付宝沙箱当面付（预下单、验签、查单、异步通知）与账户余额充值；未配置商户参数时自动回退模拟收银台。
- **多种登录方式**：密码登录、阿里云短信验证码登录、手机号注册、微信开放平台扫码登录；未配置第三方参数时回退演示验证码并隐藏微信入口。

### 视觉风格

- **Vue 用户端**：参考腾讯理财通 2019 年底的 C 端风格重新设计——白色顶栏、蓝色主操作、浅灰页面底、大图 Hero、白色内容块、红色大号收益率、粉色标签、合作机构宫格、蓝色资产横幅。
- **React 运营后台**：保留深色侧栏的运营控制台风格，强调信息密度与操作效率，不与 C 端皮肤混用。

### 界面预览

| 用户端首页 | 买入理财 |
| --- | --- |
| ![用户端首页](docs/screenshots/vue-home.png) | ![买入理财](docs/screenshots/vue-products.png) |

| 产品详情 | 我的账户 |
| --- | --- |
| ![产品详情](docs/screenshots/vue-product-detail.png) | ![我的账户](docs/screenshots/vue-account.png) |

| 登录页 | 模拟支付收银台 |
| --- | --- |
| ![登录页](docs/screenshots/vue-login.png) | ![模拟支付](docs/screenshots/vue-payment.png) |

| 数据概览 | 用户管理 |
| --- | --- |
| ![数据概览](docs/screenshots/admin-dashboard.png) | ![用户管理](docs/screenshots/admin-users.png) |

| 产品管理 | 内容运营 |
| --- | --- |
| ![产品管理](docs/screenshots/admin-products.png) | ![内容运营](docs/screenshots/admin-content.png) |

---

## 架构

```mermaid
flowchart LR
    Vue["Vue 3 用户端<br/>:5173"] --> GW["API Gateway<br/>:9000"]
    React["React 19 运营后台<br/>:5174"] --> GW

    GW --> AUTH["auth-service<br/>:9001"]
    GW --> USER["user-service<br/>:9002"]
    GW --> PRODUCT["product-service<br/>:9003"]
    GW --> ORDER["order-service<br/>:9004"]
    GW --> CONTENT["content-service<br/>:9005"]
    GW --> ADMIN["admin-service (BFF)<br/>:9006"]

    AUTH -. Feign .-> USER
    ORDER -. Feign .-> PRODUCT
    ADMIN -. Feign .-> USER
    ADMIN -. Feign .-> PRODUCT
    ADMIN -. Feign .-> ORDER

    USER --> DBU[("wlt_user")]
    PRODUCT --> DBP[("wlt_product")]
    ORDER --> DBO[("wlt_order")]
    CONTENT --> DBC[("wlt_content")]
    REG[("Eureka<br/>:8761")] -. 服务发现 .- GW
```

### 服务与端口

| 模块 | 端口 | 职责 |
| --- | ---: | --- |
| `wlt-gateway` | 9000 | Spring Cloud Gateway 统一入口、JWT 鉴权、CORS、路由 |
| `wlt-registry` | 8761 | Eureka 注册中心 |
| `wlt-auth-service` | 9001 | 登录、注册、短信验证码、JWT 签发 |
| `wlt-user-service` | 9002 | 用户、角色、个人资料、冻结/解冻 |
| `wlt-product-service` | 9003 | 产品目录、筛选、上下架、销量 |
| `wlt-order-service` | 9004 | 订单、支付、收益、状态流转 |
| `wlt-content-service` | 9005 | 首页轮播图、帮助中心 |
| `wlt-admin-service` | 9006 | 管理后台 BFF，聚合用户/产品/订单指标 |

> 网关只暴露 `/api/**`；`/internal/**` 为服务间接口，由 `X-Internal-Key` 保护，不对外路由。

### 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端基础 | Java 17、Spring Boot 3.5.16、Spring Cloud 2025.0.3 |
| 微服务 | Eureka、Spring Cloud Gateway、OpenFeign、Spring Cloud LoadBalancer、Resilience4j |
| 安全 | Spring Security 6、OAuth2 Resource Server、HS256 JWT、BCrypt、方法级 `@PreAuthorize` |
| 第三方集成 | 支付宝沙箱 SDK、阿里云短信 SDK、微信开放平台 OAuth2 |
| 数据 | Spring Data JPA、Flyway、MySQL 8.4、独立 schema |
| 文档/运维 | Springdoc OpenAPI、Actuator |
| 用户端 | Vue 3.5、Vite 8、TypeScript、Vue Router 5、Pinia 4、Element Plus 2.14、Axios |
| 运营后台 | React 19、Vite 8、TypeScript、React Router 7、TanStack Query 5、Zustand 5、Ant Design 6、ECharts 6 |

---

## 目录结构

```text
wolaitou/
├── backend/
│   ├── pom.xml                    # Spring Boot 3.5 父工程
│   ├── mvnw / .mvn                # Maven Wrapper
│   ├── wlt-common/                # 统一响应、异常、JWT、安全自动配置、内部接口密钥
│   ├── wlt-registry/              # Eureka Server
│   ├── wlt-gateway/               # Spring Cloud Gateway + WebFlux Security
│   ├── wlt-auth-service/          # 登录/注册/验证码/Token
│   ├── wlt-user-service/          # 用户与角色（wlt_user）
│   ├── wlt-product-service/       # 理财产品（wlt_product）
│   ├── wlt-order-service/         # 订单与支付（wlt_order）
│   ├── wlt-content-service/       # 轮播图与帮助中心（wlt_content）
│   └── wlt-admin-service/         # 后台聚合 BFF
├── web-vue/                       # 用户端（Vue 3 + Element Plus）
├── web-react/                     # 运营后台（React 19 + Ant Design）
├── db/init.sql                    # 创建四个数据库 schema
├── docker-compose.yml             # 本地 MySQL 8.4
├── scripts/
│   ├── init-db.sh
│   ├── start-backend.sh
│   ├── stop-backend.sh
│   └── smoke-test.sh
├── docs/screenshots/
├── .env.example
└── README.md
```

---

## 快速开始

### 环境要求

- JDK 17+（推荐 21）
- Maven 3.9+（仓库自带 `backend/mvnw`）
- Node.js 20.19+ / 22.12+（Vite 8 要求）
- pnpm 9+（推荐 10+）
- MySQL 8.0+（推荐 8.4）

### 1. 准备数据库

使用本机 MySQL：

```bash
# 默认连接 localhost:3306，用户 root，空密码
bash scripts/init-db.sh
```

或使用 Docker：

```bash
docker compose up -d mysql
```

> 各服务 JDBC URL 带有 `createDatabaseIfNotExist=true`，首次启动时也会自动建库；
> 表结构与演示数据由各服务启动时的 Flyway 迁移自动创建。

如果 MySQL 有密码，复制环境变量模板并按需修改：

```bash
cp .env.example .env
# 编辑 .env：MYSQL_PASSWORD=你的密码
```

`start-backend.sh` 会自动加载根目录 `.env`。

### 2. 启动后端

```bash
# 方式一：先构建，再一键启动全部服务
cd backend && ./mvnw -DskipTests package && cd ..
bash scripts/start-backend.sh

# 方式二：脚本检测到缺少 jar 时自动构建
bash scripts/start-backend.sh --build
```

脚本按顺序启动注册中心与业务服务，并等待健康检查通过：

```text
用户端前端      http://localhost:5173
运营后台前端    http://localhost:5174
API 网关        http://localhost:9000
Eureka          http://localhost:8761
Swagger         http://localhost:9001/swagger-ui.html 等
```

停止后端：

```bash
bash scripts/stop-backend.sh
```

### 3. 启动前端

```bash
# 安装两套前端依赖
pnpm install:all

# 终端 A：用户端（Vue）
pnpm dev:vue     # http://localhost:5173

# 终端 B：运营后台（React）
pnpm dev:react   # http://localhost:5174
```

两套前端开发服务器均通过 Vite proxy 将 `/api` 转发到 `http://localhost:9000`。
如需直连其他网关地址，可在 `web-vue/.env` 或 `web-react/.env` 中设置 `VITE_API_BASE_URL`。

---

## 演示账户

| 账户 | 密码 | 角色 | 可访问 |
| --- | --- | --- | --- |
| `admin` | `admin123` | `ROLE_ADMIN` | 运营后台 + 用户端 |
| `demo` | `user123` | `ROLE_USER` | 用户端 |

> 短信注册/重置密码为演示模式：验证码会显示在页面提示与 `wlt-auth-service` 日志中。

---

## 功能清单

### Vue 用户端（`web-vue`）

- 首页：Hero、品牌数据、精选专题轮播、精选产品、平台价值、操作步骤、FAQ、CTA
- 理财产品：关键词/银行/期限/风险/收益筛选、排序、分页、URL 查询参数同步
- 产品详情：产品要素、收益计算器、快捷金额、预计收益/到期日、风险提示、同类推荐
- 登录/注册：账号或手机号登录、短信验证码注册、忘记密码重置
- 我的账户：资产概览、订单列表（状态筛选/分页）、待支付订单支付/取消、个人资料、修改密码
- 支付宝/微信支付：支付宝当面付 + 微信 Native 扫码充值，真实二维码、15 分钟倒计时、主动查单、异步通知验签；未配置时回退模拟支付
- 余额充值：1 - 50,000 元可选金额，支持支付宝/微信，到账后写入账户余额与流水，支持充值记录查询
- 提现：支付宝转账 / 微信零钱，申请时冻结余额，管理员审核通过后自动打款；支持取消、状态刷新与失败退回
- 阿里云短信：验证码登录、手机号注册、找回密码；未配置时使用演示验证码
- 微信登录：微信开放平台网站应用扫码登录，自动创建/绑定平台用户
- 帮助中心、关于我们、404

### React 运营后台（`web-react`）

- 管理员登录与 RBAC 校验（普通用户会被拒绝）
- 数据概览：用户/产品/订单/投资额指标、7 日趋势、订单状态分布、最近订单、热门产品
- 用户管理：搜索、状态筛选、冻结/解冻、角色调整、详情抽屉
- 产品管理：搜索、状态筛选、新建/编辑、上下架、删除、日期与收益要素
- 订单管理：搜索、状态筛选、订单详情、删除
- 提现审核：状态/渠道筛选、提现详情、通过/驳回、打款状态同步
- 内容运营：轮播图 CRUD、启用/停用、帮助中心 CRUD
- 系统状态：服务拓扑、端口、技术栈、Swagger/Eureka 入口、演示说明
- 路由级代码分割、TanStack Query 缓存与失效、ECharts 按需加载

---

## 核心业务流

### 订单状态机

```text
PENDING_PAYMENT ──支付成功──> PAID ──起息日到达──> EARNING ──到期日到达──> COMPLETED
       │
       ├──用户取消 / 超过 30 分钟未支付──> CANCELLED
       │
       └──支付单 15 分钟未支付──> 支付单 EXPIRED（订单仍可重新发起支付）
```

- 下单时保存产品快照（名称、银行、利率、期限、起息日、到期日），后续产品变更不影响历史订单。
- 收益按 `本金 × 年化利率 × 期限天数 / 365` 估算，保留两位小数。
- 订单服务定时任务每分钟推进 `PAID → EARNING → COMPLETED`，并关闭超时未支付订单。

### 提现状态机

```text
PENDING_REVIEW ──管理员通过──> APPROVED ──打款任务领取──> PROCESSING ──渠道成功──> SUCCESS
       │                              │                        │
       │                              │                        ├──微信待确认──> WAIT_USER_CONFIRM ──用户确认──> SUCCESS
       │                              │                        └──渠道失败──> FAILED
       ├──管理员驳回──> REJECTED
       └──用户取消────> CANCELLED
```

- 申请时冻结余额，`REJECTED / CANCELLED / FAILED` 会把冻结金额退回可用余额。
- `SUCCESS` 时扣除冻结余额，总资产减少。
- 支付宝转账以同步返回 + 定时查单为准；微信商家转账同时支持回调和定时查单。

### 支付宝沙箱支付（当面付扫码）

支付服务支持两种模式，由 `ALIPAY_ENABLED` 切换：

- `false`（默认）：本地模拟支付，便于无支付宝账号时体验完整流程。
- `true`：调用真实支付宝 SDK，使用沙箱/生产网关的 `alipay.trade.precreate` 当面付预下单。

真实支付宝模式流程：

1. `POST /api/orders/{orderNo}/pay` 创建支付单，调用 `alipay.trade.precreate` 获取真实 `qr_code`，保存支付单并返回前端。
2. 前端用 `qrcode` 库把 `qr_code` 渲染为二维码；用户使用支付宝沙箱 App 扫码支付。
3. 前端每 3 秒调用 `POST /api/payments/{paymentNo}/sync` 主动查单（`alipay.trade.query`），支付成功后订单自动变为 `PAID`。
4. 支付宝异步通知 `POST /api/payments/alipay/notify`：RSA2 验签 → 校验 `app_id`、金额、支付通道 → 幂等更新支付单与订单。该接口在网关和服务端均匿名放行，安全依赖验签。
5. 启用支付宝后，`mock-confirm` 接口会直接返回 403，避免误用模拟回调。

#### 配置支付宝沙箱

1. 登录 [支付宝开放平台](https://open.alipay.com/develop/sandbox/app)，进入沙箱应用，获取 **APPID**，并确认应用已开通「当面付」能力。
2. 使用支付宝密钥工具（或 OpenSSL）生成 RSA2 应用密钥，上传应用公钥，并获取支付宝公钥：

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out app_private_key.pem
openssl rsa -pubout -in app_private_key.pem -out app_public_key.pem
```

> 应用私钥请使用 PKCS8、无密码格式（`openssl genpkey` 生成即为 PKCS8）。应用私钥只放在后端，绝不能下发到前端。

3. 将密钥放到本地（推荐，避免环境变量换行问题），例如：
   - `backend/secrets/alipay_app_private_key.pem`
   - `backend/secrets/alipay_public_key.pem`（支付宝开放平台提供的支付宝公钥）
4. 在根目录 `.env` 中配置：

```bash
ALIPAY_ENABLED=true
ALIPAY_APP_ID=你的沙箱APPID
ALIPAY_PRIVATE_KEY_PATH=/absolute/path/to/alipay_app_private_key.pem
ALIPAY_PUBLIC_KEY_PATH=/absolute/path/to/alipay_public_key.pem
ALIPAY_GATEWAY_URL=https://openapi-sandbox.dl.alipaydev.com/gateway.do
ALIPAY_NOTIFY_URL=https://your-public-domain/api/payments/alipay/notify
```

也可以使用 `ALIPAY_PRIVATE_KEY` / `ALIPAY_PUBLIC_KEY` 直接传密钥内容（支持换行转义与 PEM 头）。

5. 重启 `wlt-order-service` 和 `wlt-gateway`（配置变更无需重新构建）：

```bash
# 服务由脚本启动时
bash scripts/stop-backend.sh
bash scripts/start-backend.sh
```

> 如果是手动启动的服务，请先终止 9000 与 9004 端口上的进程，再执行 `start-backend.sh`。

6. 使用沙箱买家账号登录「沙箱版支付宝」App 扫码。**本地开发不需要公网回调**：前端主动查单即可完成订单状态同步。
7. 如需验证真实异步通知，用 cloudflared / ngrok 将 `9000` 暴露为 HTTPS，并把 `ALIPAY_NOTIFY_URL` 指向公网地址。
8. 生产环境把 `ALIPAY_GATEWAY_URL` 切换为 `https://openapi.alipay.com/gateway.do`，并使用正式应用密钥。

> 沙箱网关偶有调整，`ALIPAY_GATEWAY_URL` 可按开放平台文档覆盖，无需改代码。

### 余额充值（支付宝 / 微信）

订单服务新增充值单与余额流水：

1. `POST /api/wallet/recharges` 创建充值单，金额范围 1 - 50,000 元，请求体支持 `{ "amount": 100, "channel": "ALIPAY" | "WECHAT" }`。
2. 支付宝复用当面付预下单；微信使用 Native 下单（`bizType=RECHARGE`）。
3. 支付成功（异步通知、主动查单或模拟回调）后，订单服务调用用户服务 `/internal/users/{id}/wallet/credit` 入账。
4. 入账使用 `referenceNo = paymentNo` 唯一约束，重复通知不会重复加钱。
5. 用户服务使用 `balance` 字段与 `wallet_transactions` 流水表；`GET /api/users/me` 返回可用余额与冻结余额。
6. 账户页展示账户余额、充值弹窗与充值记录，支持快捷金额和支付宝/微信渠道切换。

### 微信 Native 扫码充值

1. `POST /api/wallet/recharges` 传入 `{"amount":100,"channel":"WECHAT"}`。
2. order-service 调用 `POST /v3/pay/transactions/native`，把返回的 `code_url` 写入支付单 `qrCode`。
3. 前端用 `qrcode` 渲染二维码，用户微信扫码；前端每 3 秒调用 `/api/payments/{paymentNo}/sync` 查单。
4. 微信异步通知 `POST /api/payments/wechat/notify`：验签、AES-256-GCM 解密、校验 appid/mchid/金额后幂等入账。
5. 未配置 `WECHAT_PAY_ENABLED=true` 时回退模拟支付，页面显示「模拟收银台」。

配置 `WECHAT_PAY_*`（见配置项表）。商户私钥建议放文件，`WECHAT_PAY_MERCHANT_SERIAL_NO` 是商户 API 证书序列号；服务启动时由 `RSAAutoCertificateConfig` 自动下载微信支付平台证书。回调地址必须是公网 HTTPS，本地调试可用前端主动查单或 cloudflared/ngrok。

> 微信支付 AppID 建议与微信登录 `WECHAT_APP_ID` 保持一致，否则提现时无法复用登录时保存的 openid。

### 提现与审核

提现走「申请冻结 → 管理员审核 → 自动打款」：

1. `POST /api/wallet/withdrawals`：金额 1 - 50,000，渠道 `ALIPAY`（填写支付宝账号）或 `WECHAT`（使用当前绑定微信）。
2. user-service 将金额从 `balance` 转入 `frozen_balance`，提现单状态 `PENDING_REVIEW`。
3. 运营后台「提现审核」通过后状态 `APPROVED`，打款任务每 15 秒扫描并调用渠道：
   - 支付宝：`alipay.fund.trans.uni.transfer`，同步返回 + 定时查单。
   - 微信：`POST /v3/fund-app/mch-transfer/transfer-bills`；返回 `WAIT_USER_CONFIRM` 时，用户需在微信客户端确认收款。
4. 成功 → `SUCCESS`，扣除冻结余额；失败/驳回 → `FAILED / REJECTED`，冻结余额退回可用余额。
5. 用户可取消 `PENDING_REVIEW` 的提现，资金立即退回。

配置开关：`ALIPAY_TRANSFER_ENABLED`（要求 `ALIPAY_ENABLED=true`）、`WECHAT_TRANSFER_ENABLED`（复用微信支付商户参数）。未开启时对应渠道走模拟打款，后台显示「模拟」标签。

> 真实微信零钱提现需要商户号开通「商家转账」，并由用户在微信内确认收款。网站只负责发起、查单和展示状态；超过 24 小时未确认，微信会关闭转账单并原路退回。

### 阿里云短信验证码

认证服务支持 `MOCK` 与 `ALIYUN` 两种短信通道，由 `ALIYUN_SMS_ENABLED` 切换。

1. 在阿里云短信控制台创建签名与模板，模板变量为 `code`（服务端发送 `{"code":"123456"}`）。
2. 为 RAM 用户授予 `dysms:SendSms` 权限，配置环境变量：

```bash
ALIYUN_SMS_ENABLED=true
ALIYUN_ACCESS_KEY_ID=你的AccessKeyId
ALIYUN_ACCESS_KEY_SECRET=你的AccessKeySecret
ALIYUN_SMS_SIGN_NAME=你的短信签名
ALIYUN_SMS_TEMPLATE_CODE=SMS_xxxxxx
ALIYUN_SMS_REGION_ID=cn-hangzhou
```

3. 重启 `wlt-auth-service`。`GET /api/auth/providers` 会返回 `smsProvider=ALIYUN`。
4. 新增接口：
   - `POST /api/auth/login/sms`：手机号 + 验证码登录。
   - `POST /api/auth/register/phone`：手机号 + 验证码 + 密码注册，自动生成用户名。
   - 验证码 60 秒重发限制、5 分钟有效、一次使用即失效。
5. 启用阿里云短信后，服务端不会再在响应中回显真实验证码；未启用时保留演示验证码回显。

### 微信扫码登录

基于微信开放平台「网站应用」OAuth2：

1. 在微信开放平台创建网站应用，获取 `AppID` / `AppSecret`，配置授权回调域。
2. 配置环境变量：

```bash
WECHAT_ENABLED=true
WECHAT_APP_ID=你的AppID
WECHAT_APP_SECRET=你的AppSecret
WECHAT_CALLBACK_URL=https://your-public-domain/api/auth/wechat/callback
WECHAT_FRONTEND_REDIRECT_URL=https://your-frontend-domain/login
```

3. 重启 `wlt-auth-service`。登录页在 `wechatLogin=true` 时展示「微信扫码登录」按钮。
4. 流程：
   - `GET /api/auth/wechat/authorize-url` 生成带 state 的授权地址。
   - 微信回调 `GET /api/auth/wechat/callback` 校验 state、换取 openid、自动创建/查找用户。
   - 回调重定向到前端登录页并携带一次性 `wechatTicket`，前端调用 `POST /api/auth/wechat/exchange` 换取 JWT。
5. 用户表新增 `wechat_openid` / `wechat_unionid`；同一 openid 重复登录会复用账户。
6. 本地调试需要 cloudflared / ngrok 暴露回调；state 与 ticket 存储在 auth 服务内存，多实例部署应替换为 Redis。

### 安全设计

- 网关与各服务都是 OAuth2 Resource Server，独立校验 HS256 JWT。
- JWT claims：`sub`（用户 ID）、`username`、`roles`（`ROLE_USER` / `ROLE_ADMIN`）。
- `/api/admin/**` 在网关与服务端双重要求 `ROLE_ADMIN`。
- `/internal/**` 由 `X-Internal-Key` 过滤器保护，Feign 自动携带；网关不暴露该路径。
- 密码使用 BCrypt 存储；用户被冻结后无法登录。
- 统一异常处理返回 `{ code, message, data, timestamp }`。

> 默认 JWT 密钥与内部接口密钥仅用于本地演示。部署前请通过 `JWT_SECRET`、`INTERNAL_API_KEY` 替换，并关闭 `SMS_EXPOSE_CODE`。

---

## API 速览

| 前缀 | 服务 | 说明 |
| --- | --- | --- |
| `POST /api/auth/login` | auth | 用户名/手机号 + 密码登录 |
| `POST /api/auth/register` | auth | 短信验证码注册 |
| `POST /api/auth/sms-code` | auth | 发送验证码（演示回显） |
| `POST /api/auth/password/reset` | auth | 手机号验证码重置密码 |
| `POST /api/auth/login/sms` | auth | 手机号 + 验证码登录 |
| `POST /api/auth/register/phone` | auth | 手机号验证码注册 |
| `GET /api/auth/providers` | auth | 查询短信/微信登录可用状态 |
| `GET /api/auth/wechat/authorize-url` | auth | 获取微信授权地址 |
| `GET /api/auth/wechat/callback` | auth | 微信授权回调 |
| `POST /api/auth/wechat/exchange` | auth | 用一次性 ticket 换取 JWT |
| `GET /api/products` | product | 产品筛选分页 |
| `GET /api/products/{id}` | product | 产品详情 |
| `GET /api/products/featured` | product | 首页精选 |
| `GET /api/contents/banners` | content | 首页轮播图 |
| `GET /api/contents/help` | content | 帮助中心 |
| `POST /api/orders` | order | 创建订单 |
| `GET /api/orders` | order | 我的订单 |
| `GET /api/orders/summary` | order | 我的资产/收益汇总 |
| `POST /api/orders/{orderNo}/pay` | order | 发起支付 |
| `POST /api/wallet/recharges` | order | 创建余额充值单（支付宝/微信） |
| `GET /api/wallet/recharges` | order | 我的充值记录 |
| `POST /api/wallet/withdrawals` | order | 申请提现（支付宝/微信） |
| `GET /api/wallet/withdrawals` | order | 我的提现记录 |
| `POST /api/wallet/withdrawals/{no}/cancel` | order | 取消待审核提现并解冻 |
| `POST /api/wallet/withdrawals/{no}/sync` | order | 主动刷新提现打款状态 |
| `POST /api/payments/{paymentNo}/sync` | order | 主动查询支付宝/微信支付结果 |
| `POST /api/payments/alipay/notify` | order | 支付宝异步通知（匿名 + RSA2 验签） |
| `POST /api/payments/wechat/notify` | order | 微信支付回调（匿名 + 验签解密） |
| `POST /api/payments/wechat/transfer-notify` | order | 微信商家转账回调（匿名 + 验签解密） |
| `POST /api/payments/{paymentNo}/mock-confirm` | order | 模拟支付回调（真实通道单禁用） |
| `GET /api/users/me` | user | 当前用户资料（含冻结余额） |
| `GET /api/admin/dashboard` | admin | 后台聚合指标 |
| `GET /api/admin/withdrawals` | order | 提现审核列表 |
| `POST /api/admin/withdrawals/{no}/approve` | order | 审核通过提现 |
| `POST /api/admin/withdrawals/{no}/reject` | order | 驳回提现并解冻 |
| `GET /api/admin/users` | user | 用户管理 |
| `GET /api/admin/products` | product | 产品管理 |
| `GET /api/admin/orders` | order | 订单管理 |
| `GET /api/admin/contents/**` | content | 内容管理 |

完整接口可通过各服务的 Swagger UI 查看：

- Auth：<http://localhost:9001/swagger-ui.html>
- User：<http://localhost:9002/swagger-ui.html>
- Product：<http://localhost:9003/swagger-ui.html>
- Order：<http://localhost:9004/swagger-ui.html>
- Content：<http://localhost:9005/swagger-ui.html>
- Admin：<http://localhost:9006/swagger-ui.html>

---

## 验证与构建

```bash
# 后端编译（含全部模块）
cd backend && ./mvnw -DskipTests package

# 前端类型检查
pnpm typecheck:all

# 前端生产构建
pnpm build:all

# 端到端冒烟测试（需要后端已启动）
bash scripts/smoke-test.sh
```

冒烟脚本会验证：公开产品/内容接口 → 管理员登录 → 聚合指标 → 普通用户登录 → 创建订单 → 发起支付 →（模拟模式）回调确认 /（支付宝模式）确认支付单创建 → 资产汇总。启用支付宝沙箱时需人工扫码，脚本会跳过自动确认。

---

## 配置项

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `MYSQL_HOST` | `localhost` | MySQL 主机 |
| `MYSQL_PORT` | `3306` | MySQL 端口 |
| `MYSQL_USER` | `root` | MySQL 用户 |
| `MYSQL_PASSWORD` | 空 | MySQL 密码 |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | 注册中心地址 |
| `JWT_SECRET` | 内置开发密钥 | JWT HS256 共享密钥，至少 32 字节 |
| `INTERNAL_API_KEY` | 内置开发密钥 | `/internal/**` 服务间密钥 |
| `SMS_EXPOSE_CODE` | `true` | 是否在响应中回显短信验证码 |
| `ALIPAY_ENABLED` | `false` | 是否启用真实支付宝支付 |
| `ALIPAY_APP_ID` | 空 | 支付宝沙箱/正式应用 APPID |
| `ALIPAY_PRIVATE_KEY` | 空 | 应用私钥内容（PKCS8） |
| `ALIPAY_PRIVATE_KEY_PATH` | 空 | 应用私钥文件路径（优先于内容） |
| `ALIPAY_PUBLIC_KEY` | 空 | 支付宝公钥内容 |
| `ALIPAY_PUBLIC_KEY_PATH` | 空 | 支付宝公钥文件路径 |
| `ALIPAY_GATEWAY_URL` | 沙箱网关 | 支付宝网关地址 |
| `ALIPAY_NOTIFY_URL` | `http://localhost:9000/api/payments/alipay/notify` | 异步通知地址 |
| `ALIPAY_SIGN_TYPE` | `RSA2` | 签名算法 |
| `ALIPAY_TRANSFER_ENABLED` | `false` | 是否启用支付宝提现（要求同时启用支付宝支付） |
| `ALIYUN_SMS_ENABLED` | `false` | 是否启用阿里云短信 |
| `ALIYUN_ACCESS_KEY_ID` | 空 | 阿里云 AccessKeyId |
| `ALIYUN_ACCESS_KEY_SECRET` | 空 | 阿里云 AccessKeySecret |
| `ALIYUN_SMS_SIGN_NAME` | 空 | 短信签名 |
| `ALIYUN_SMS_TEMPLATE_CODE` | 空 | 短信模板 Code |
| `ALIYUN_SMS_REGION_ID` | `cn-hangzhou` | 短信区域 |
| `WECHAT_ENABLED` | `false` | 是否启用微信登录 |
| `WECHAT_APP_ID` | 空 | 微信开放平台 AppID |
| `WECHAT_APP_SECRET` | 空 | 微信开放平台 AppSecret |
| `WECHAT_CALLBACK_URL` | 本地回调 | 微信授权回调地址 |
| `WECHAT_FRONTEND_REDIRECT_URL` | `http://localhost:5173/login` | 授权完成后前端跳转地址 |
| `WECHAT_PAY_ENABLED` | `false` | 是否启用微信 Native 扫码充值 |
| `WECHAT_TRANSFER_ENABLED` | `false` | 是否启用微信商家转账提现 |
| `WECHAT_PAY_APP_ID` | 复用 `WECHAT_APP_ID` | 微信支付 AppID，建议与登录 AppID 一致 |
| `WECHAT_PAY_MCH_ID` | 空 | 微信支付商户号 |
| `WECHAT_PAY_API_V3_KEY` | 空 | API v3 密钥（32 位） |
| `WECHAT_PAY_MERCHANT_SERIAL_NO` | 空 | 商户 API 证书序列号 |
| `WECHAT_PAY_PRIVATE_KEY(_PATH)` | 空 | 商户私钥内容/文件路径 |
| `WECHAT_PAY_NOTIFY_URL` | 本地回调 | Native 支付回调地址 |
| `WECHAT_PAY_TRANSFER_NOTIFY_URL` | 本地回调 | 商家转账回调地址 |
| `WECHAT_TRANSFER_SCENE_ID` | 空 | 商家转账场景 ID |
| `WECHAT_TRANSFER_SCENE_INFO_TYPE` | `岗位类型` | 场景报备信息类型（以商户平台为准） |
| `WECHAT_TRANSFER_SCENE_INFO_CONTENT` | `其他` | 场景报备信息内容（以商户平台为准） |
| `WITHDRAWAL_SCAN_MS` | `15000` | 提现打款任务扫描间隔 |

---

## 已知边界（演示项目）

- 支付宝沙箱、微信支付、阿里云短信、微信登录均需要各自平台的应用参数；未配置时分别回退模拟支付/模拟打款、演示验证码、隐藏微信入口。
- 微信零钱真实提现需要商户号开通「商家转账」，且用户必须在微信客户端确认收款；网站只负责发起、查单和展示状态。微信登录 AppID 与支付 AppID 不一致时，需要额外的 openid 绑定流程（本期未实现）。
- 支付宝提现需要应用开通「单笔转账到支付宝账户」权限；未开通时对应渠道走模拟打款。
- 支付宝退款、余额直接购买理财暂未开放；微信支付仅接入 Native 充值与商家转账，不含 JSAPI/小程序支付。
- 短信验证码、微信 state/ticket 存储在单机内存中，重启失效；多实例部署应使用 Redis。
- JWT 为无状态令牌，暂未实现刷新令牌、黑名单与强制下线。
- Eureka 为单节点，未接入 Spring Cloud Config、Bus、链路追踪与集中日志。
- 管理后台聚合接口在依赖服务暂时不可用时返回零值并记录告警，可点击「刷新数据」重试。
- 所有产品与收益数据均为演示数据，不构成投资建议。

---

## License

[MIT](./LICENSE) · 原始项目 Copyright (c) 2019 技术无止境

> 用户端首页与登录页背景照片来自 Unsplash，遵循 [Unsplash License](https://unsplash.com/license)。
