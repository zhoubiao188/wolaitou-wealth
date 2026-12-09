#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:9000}"
PYTHON_BIN="${PYTHON_BIN:-python3}"

if ! command -v curl >/dev/null 2>&1 || ! command -v "${PYTHON_BIN}" >/dev/null 2>&1; then
  echo "需要 curl 与 python3。" >&2
  exit 1
fi

json() {
  "${PYTHON_BIN}" -c "import sys,json; d=json.load(sys.stdin); print(eval(sys.argv[1]))" "$1"
}

echo "1. 检查公开接口"
curl -sf "${BASE_URL}/api/products?size=3" >/dev/null
curl -sf "${BASE_URL}/api/contents/banners" >/dev/null
echo "   产品与内容接口正常"

echo "2. 管理员登录"
ADMIN_RESP="$(curl -sf -X POST "${BASE_URL}/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}')"
ADMIN_TOKEN="$(echo "${ADMIN_RESP}" | json "d['data']['token']")"
ADMIN_ROLES="$(echo "${ADMIN_RESP}" | json "','.join(d['data']['user']['roles'])")"
[[ "${ADMIN_ROLES}" == *"ROLE_ADMIN"* ]] || { echo "管理员角色异常" >&2; exit 1; }
echo "   admin 登录成功"

echo "3. 管理员聚合指标"
curl -sf -H "Authorization: Bearer ${ADMIN_TOKEN}" "${BASE_URL}/api/admin/dashboard" \
  | json "'   用户 %s / 产品 %s / 订单 %s' % (d['data']['totalUsers'], d['data']['totalProducts'], d['data']['totalOrders'])"

echo "4. 普通用户登录"
DEMO_RESP="$(curl -sf -X POST "${BASE_URL}/api/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"username":"demo","password":"user123"}')"
DEMO_TOKEN="$(echo "${DEMO_RESP}" | json "d['data']['token']")"
echo "   demo 登录成功"

echo "5. 登录方式探针"
curl -sf "${BASE_URL}/api/auth/providers" \
  | json "'   短信登录:%s 微信登录:%s 短信通道:%s' % (d['data']['smsLogin'], d['data']['wechatLogin'], d['data']['smsProvider'])"

echo "6. 选择一款可购买产品"
PRODUCT_RESP="$(curl -sf "${BASE_URL}/api/products?size=50")"
PRODUCT="$(echo "${PRODUCT_RESP}" | "${PYTHON_BIN}" -c "
import sys, json
items = json.load(sys.stdin)['data']['items']
product = next(p for p in items if p['status'] in ('ON_SALE', 'PRESALE'))
print(json.dumps(product))
")"
PRODUCT_ID="$(echo "${PRODUCT}" | json "d['id']")"
PRODUCT_NAME="$(echo "${PRODUCT}" | json "d['name']")"
MIN_AMOUNT="$(echo "${PRODUCT}" | json "str(d['minAmount'])")"
echo "   ${PRODUCT_NAME} (id=${PRODUCT_ID}, 起投 ${MIN_AMOUNT})"

echo "7. 创建订单、发起支付、模拟回调"
ORDER_RESP="$(curl -sf -X POST "${BASE_URL}/api/orders" \
  -H "Authorization: Bearer ${DEMO_TOKEN}" \
  -H 'Content-Type: application/json' \
  -d "{\"productId\":${PRODUCT_ID},\"amount\":${MIN_AMOUNT}}")"
ORDER_NO="$(echo "${ORDER_RESP}" | json "d['data']['orderNo']")"
echo "   订单号 ${ORDER_NO}"

PAY_RESP="$(curl -sf -X POST "${BASE_URL}/api/orders/${ORDER_NO}/pay" \
  -H "Authorization: Bearer ${DEMO_TOKEN}")"
PAYMENT_NO="$(echo "${PAY_RESP}" | json "d['data']['paymentNo']")"
echo "   支付单 ${PAYMENT_NO}"

curl -sf -X POST "${BASE_URL}/api/payments/${PAYMENT_NO}/mock-confirm" \
  -H "Authorization: Bearer ${DEMO_TOKEN}" \
  | json "'   支付结果：%s / 订单状态：%s' % (d['data']['status'], d['data']['orderStatus'])"

echo "8. 账户余额充值"
BALANCE_BEFORE="$(curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" "${BASE_URL}/api/users/me" | json "str(d['data']['balance'])")"
RECHARGE_RESP="$(curl -sf -X POST "${BASE_URL}/api/wallet/recharges" \
  -H "Authorization: Bearer ${DEMO_TOKEN}" \
  -H 'Content-Type: application/json' \
  -d '{"amount":1}')"
RECHARGE_PAYMENT_NO="$(echo "${RECHARGE_RESP}" | json "d['data']['paymentNo']")"
RECHARGE_PROVIDER="$(echo "${RECHARGE_RESP}" | json "d['data'].get('provider') or 'MOCK'")"
if [[ "${RECHARGE_PROVIDER}" == ALIPAY* ]]; then
  echo "   支付宝沙箱已启用：充值单 ${RECHARGE_PAYMENT_NO} 创建成功，请扫码后使用 /sync 查单"
else
  curl -sf -X POST "${BASE_URL}/api/payments/${RECHARGE_PAYMENT_NO}/mock-confirm" \
    -H "Authorization: Bearer ${DEMO_TOKEN}" >/dev/null
fi
BALANCE_AFTER="$(curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" "${BASE_URL}/api/users/me" | json "str(d['data']['balance'])")"
echo "   余额 ${BALANCE_BEFORE} -> ${BALANCE_AFTER}（充值通道 ${RECHARGE_PROVIDER}）"

echo "9. 微信渠道充值"
WECHAT_RECHARGE_RESP="$(curl -sf -X POST "${BASE_URL}/api/wallet/recharges" \
  -H "Authorization: Bearer ${DEMO_TOKEN}" \
  -H 'Content-Type: application/json' \
  -d '{"amount":10,"channel":"WECHAT"}')"
WECHAT_PAYMENT_NO="$(echo "${WECHAT_RECHARGE_RESP}" | json "d['data']['paymentNo']")"
WECHAT_PROVIDER="$(echo "${WECHAT_RECHARGE_RESP}" | json "d['data'].get('provider') or 'MOCK'")"
if [[ "${WECHAT_PROVIDER}" == WECHAT ]]; then
  echo "   微信真实支付已启用：支付单 ${WECHAT_PAYMENT_NO} 创建成功，需扫码完成"
else
  curl -sf -X POST "${BASE_URL}/api/payments/${WECHAT_PAYMENT_NO}/mock-confirm" \
    -H "Authorization: Bearer ${DEMO_TOKEN}" >/dev/null
  echo "   微信模拟支付完成"
fi
BALANCE_AFTER_WECHAT="$(curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" "${BASE_URL}/api/users/me" | json "str(d['data']['balance'])")"
echo "   当前可用余额 ${BALANCE_AFTER_WECHAT}（微信通道 ${WECHAT_PROVIDER}）"

echo "10. 提现申请与审核"
if ! "${PYTHON_BIN}" -c "import sys; raise SystemExit(0 if float(sys.argv[1]) >= 2 else 1)" "${BALANCE_AFTER_WECHAT}"; then
  echo "   余额不足 2 元（真实支付通道需人工扫码），跳过提现流程"
else
  WITHDRAW_RESP="$(curl -sf -X POST "${BASE_URL}/api/wallet/withdrawals" \
    -H "Authorization: Bearer ${DEMO_TOKEN}" \
    -H 'Content-Type: application/json' \
    -d '{"amount":1,"channel":"ALIPAY","account":"smoke-test@example.com"}')"
  WITHDRAW_NO="$(echo "${WITHDRAW_RESP}" | json "d['data']['withdrawalNo']")"
  WITHDRAW_MOCK="$(echo "${WITHDRAW_RESP}" | json "d['data']['mock']")"
  WITHDRAW_STATUS="$(echo "${WITHDRAW_RESP}" | json "d['data']['status']")"
  FROZEN_AFTER_APPLY="$(curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" "${BASE_URL}/api/users/me" | json "str(d['data']['frozenBalance'])")"
  echo "   提现单 ${WITHDRAW_NO} 状态 ${WITHDRAW_STATUS}，冻结余额 ${FROZEN_AFTER_APPLY}"

  if [[ "${WITHDRAW_MOCK}" == "True" ]]; then
    curl -sf -X POST "${BASE_URL}/api/admin/withdrawals/${WITHDRAW_NO}/approve" \
      -H "Authorization: Bearer ${ADMIN_TOKEN}" \
      -H 'Content-Type: application/json' \
      -d '{"remark":"smoke test approve"}' >/dev/null
    WITHDRAW_STATUS="$(curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" \
      "${BASE_URL}/api/wallet/withdrawals/${WITHDRAW_NO}" | json "d['data']['status']")"
    for _ in $(seq 1 20); do
      [[ "${WITHDRAW_STATUS}" == "SUCCESS" ]] && break
      sleep 2
      WITHDRAW_STATUS="$(curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" \
        "${BASE_URL}/api/wallet/withdrawals/${WITHDRAW_NO}" | json "d['data']['status']")"
    done
    echo "   审核通过后状态 ${WITHDRAW_STATUS}"
    [[ "${WITHDRAW_STATUS}" == "SUCCESS" ]] || { echo "提现打款未在预期时间内完成" >&2; exit 1; }
    curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" "${BASE_URL}/api/users/me" \
      | json "'   打款后可用余额 %s / 冻结余额 %s' % (d['data']['balance'], d['data']['frozenBalance'])"

    WITHDRAW2_RESP="$(curl -sf -X POST "${BASE_URL}/api/wallet/withdrawals" \
      -H "Authorization: Bearer ${DEMO_TOKEN}" \
      -H 'Content-Type: application/json' \
      -d '{"amount":1,"channel":"ALIPAY","account":"smoke-test@example.com"}')"
    WITHDRAW2_NO="$(echo "${WITHDRAW2_RESP}" | json "d['data']['withdrawalNo']")"
    curl -sf -X POST "${BASE_URL}/api/admin/withdrawals/${WITHDRAW2_NO}/reject" \
      -H "Authorization: Bearer ${ADMIN_TOKEN}" \
      -H 'Content-Type: application/json' \
      -d '{"remark":"smoke test reject"}' >/dev/null
    WITHDRAW2_STATUS="$(curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" \
      "${BASE_URL}/api/wallet/withdrawals/${WITHDRAW2_NO}" | json "d['data']['status']")"
    echo "   驳回后状态 ${WITHDRAW2_STATUS}"
    [[ "${WITHDRAW2_STATUS}" == "REJECTED" ]] || { echo "提现驳回状态异常" >&2; exit 1; }
    curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" "${BASE_URL}/api/users/me" \
      | json "'   驳回后可用余额 %s / 冻结余额 %s' % (d['data']['balance'], d['data']['frozenBalance'])"
  else
    echo "   真实提现已启用，跳过自动审核/打款，避免触发真实转账"
  fi
fi

echo "11. 用户资产汇总"
curl -sf -H "Authorization: Bearer ${DEMO_TOKEN}" "${BASE_URL}/api/orders/summary" \
  | json "'   持有资产 %s 元 / 预计收益 %s 元' % (d['data']['totalInvested'], d['data']['expectedInterest'])"

echo
echo "冒烟测试通过。"
