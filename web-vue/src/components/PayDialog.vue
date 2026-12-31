<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import dayjs from 'dayjs'
import QRCode from 'qrcode'
import { ElDialog, ElMessage } from 'element-plus'
import { orderApi } from '@/api/orders'
import type { PaymentView } from '@/types'

const props = defineProps<{
  open: boolean
  payment: PaymentView | null
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  paid: [payment: PaymentView]
  retry: []
  done: []
}>()

const confirming = ref(false)
const success = ref(false)
const remaining = ref(0)
const latest = ref<PaymentView | null>(null)
const qrDataUrl = ref('')
const syncing = ref(false)
let timer: number | undefined
let pollTimer: number | undefined

const payment = computed(() => latest.value || props.payment)
const isAlipay = computed(() => Boolean(payment.value?.provider?.startsWith('ALIPAY')))
const isWechat = computed(() => payment.value?.provider === 'WECHAT')
const isWechatChannel = computed(() => payment.value?.channel === 'WECHAT')
const isRealPay = computed(() => isAlipay.value || isWechat.value)
const isSandbox = computed(
  () => payment.value?.provider === 'ALIPAY_SANDBOX' || payment.value?.sandbox === true
)
const isRecharge = computed(() => payment.value?.bizType === 'RECHARGE')
const expired = computed(() => remaining.value <= 0)
const remainingText = computed(() => {
  const minutes = Math.floor(remaining.value / 60)
  const seconds = remaining.value % 60
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
})
const amountText = computed(() =>
  payment.value ? Number(payment.value.amount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) : '0.00'
)

const qrRects = computed(() => {
  const seed = payment.value?.paymentNo || 'wolaitou'
  const size = 25
  const cells = new Array<boolean>(size * size).fill(false)
  let hash = 2166136261
  for (let i = 0; i < seed.length; i += 1) {
    hash = Math.imul(hash ^ seed.charCodeAt(i), 16777619)
  }
  const next = () => {
    hash ^= hash << 13
    hash ^= hash >>> 17
    hash ^= hash << 5
    return (hash >>> 0) / 4294967296
  }
  for (let i = 0; i < cells.length; i += 1) {
    cells[i] = next() > 0.52
  }
  const drawFinder = (ox: number, oy: number) => {
    for (let y = 0; y < 7; y += 1) {
      for (let x = 0; x < 7; x += 1) {
        const border = x === 0 || x === 6 || y === 0 || y === 6
        const center = x >= 2 && x <= 4 && y >= 2 && y <= 4
        cells[(oy + y) * size + ox + x] = border || center
      }
    }
  }
  drawFinder(0, 0)
  drawFinder(size - 7, 0)
  drawFinder(0, size - 7)
  const rects: Array<{ x: number; y: number }> = []
  cells.forEach((on, index) => {
    if (on) rects.push({ x: index % size, y: Math.floor(index / size) })
  })
  return rects
})

function tick() {
  if (!payment.value) {
    remaining.value = 0
    return
  }
  remaining.value = Math.max(0, dayjs(payment.value.expiresAt).diff(dayjs(), 'second'))
  if (remaining.value <= 0) {
    stopPolling()
  }
}

function startTimer() {
  stopTimer()
  tick()
  timer = window.setInterval(tick, 1000)
}

function stopTimer() {
  if (timer !== undefined) {
    window.clearInterval(timer)
    timer = undefined
  }
}

watch(
  () => [props.open, props.payment?.paymentNo] as const,
  async ([open]) => {
    if (open) {
      latest.value = null
      success.value = props.payment?.status === 'SUCCESS'
      confirming.value = false
      qrDataUrl.value = ''
      startTimer()
      await renderQr(props.payment)
      if (success.value) {
        stopTimer()
        stopPolling()
      } else {
        startPolling()
      }
    } else {
      stopTimer()
      stopPolling()
    }
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  stopTimer()
  stopPolling()
})

function stopPolling() {
  if (pollTimer !== undefined) {
    window.clearInterval(pollTimer)
    pollTimer = undefined
  }
}

function startPolling() {
  stopPolling()
  if (!isRealPay.value) return
  pollTimer = window.setInterval(() => {
    void syncPayment(true)
  }, 3000)
}

async function renderQr(source: PaymentView | null) {
  qrDataUrl.value = ''
  if (!source?.qrCode) return
  try {
    qrDataUrl.value = await QRCode.toDataURL(source.qrCode, {
      margin: 1,
      width: 360,
      color: { dark: '#1f2329', light: '#ffffff' }
    })
  } catch {
    qrDataUrl.value = ''
  }
}

async function syncPayment(silent = false) {
  if (!payment.value || syncing.value) return
  syncing.value = true
  try {
    const result = await orderApi.syncPayment(payment.value.paymentNo)
    latest.value = result
    await renderQr(result)
    if (result.status === 'SUCCESS' || result.orderStatus === 'PAID') {
      success.value = true
      stopTimer()
      stopPolling()
      if (!silent) ElMessage.success('支付成功，订单已生效')
      emit('paid', result)
    } else if (!silent) {
      ElMessage.info('暂未查询到支付结果，请完成扫码后再试')
    }
  } catch (error) {
    if (!silent) ElMessage.error(error instanceof Error ? error.message : '支付状态查询失败')
  } finally {
    syncing.value = false
  }
}

async function confirmPayment() {
  if (isRealPay.value) {
    await syncPayment(false)
    return
  }
  if (!payment.value || confirming.value) return
  confirming.value = true
  try {
    const result = await orderApi.mockConfirm(payment.value.paymentNo)
    latest.value = result
    success.value = true
    stopTimer()
    stopPolling()
    ElMessage.success('支付成功，订单已生效')
    emit('paid', result)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '支付确认失败')
  } finally {
    confirming.value = false
  }
}
</script>

<template>
  <el-dialog
    :model-value="open"
    width="440px"
    align-center
    append-to-body
    class="pay-dialog"
    @update:model-value="emit('update:open', $event)"
  >
    <template #header>
      <div class="pay-head">
        <span class="pay-head__brand">
          <span class="pay-head__dot" />
          {{
            isWechat
              ? '微信支付 · 扫码充值'
              : isAlipay
                ? isSandbox
                  ? '支付宝 · 沙箱收银台'
                  : '支付宝 · 在线收银台'
                : `${isWechatChannel ? '微信支付' : '支付宝'} · 模拟收银台`
          }}
        </span>
        <span v-if="payment" class="pay-head__no">{{ payment.paymentNo }}</span>
      </div>
    </template>

    <div v-if="!payment" class="pay-empty">支付信息加载中…</div>

    <div v-else-if="success" class="pay-success">
      <div class="pay-success__icon">
        <svg width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M5 12.5l4.5 4.5L19 7.5" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </div>
      <h3>{{ isRecharge ? '充值成功' : '支付成功' }}</h3>
      <p>
        {{ isRecharge
          ? '充值金额已到账，可在「我的账户 - 账户余额」中查看。'
          : '订单已生效，可在「我的账户 - 我的订单」中查看持有情况。' }}
      </p>
      <div class="pay-success__amount">¥ {{ amountText }}</div>
      <button class="btn btn--primary btn--block" type="button" @click="emit('done')">
        {{ isRecharge ? '查看我的账户' : '查看我的订单' }}
      </button>
    </div>

    <div v-else class="pay-body">
      <div class="pay-qr">
        <img v-if="qrDataUrl" :src="qrDataUrl" class="pay-qr__image" alt="支付二维码" />
        <svg v-else-if="!isRealPay" viewBox="0 0 25 25" class="pay-qr__svg" aria-label="模拟支付二维码">
          <rect width="25" height="25" fill="#ffffff" />
          <rect v-for="(rect, index) in qrRects" :key="index" :x="rect.x" :y="rect.y" width="1" height="1" fill="#12231e" />
        </svg>
        <div v-else class="pay-qr__loading">二维码生成中…</div>
        <span class="pay-qr__badge">{{ isWechat ? 'WECHAT' : isAlipay ? 'ALIPAY' : 'WLT' }}</span>
      </div>

      <p class="pay-amount">¥ {{ amountText }}</p>
      <p class="pay-countdown" :class="{ 'is-expired': expired }">
        <template v-if="!expired">支付剩余时间 <strong>{{ remainingText }}</strong></template>
        <template v-else>支付单已过期，请重新发起支付</template>
      </p>

      <div class="pay-details">
        <div><span>{{ isRecharge ? '充值单号' : '订单号' }}</span><b>{{ payment.orderNo }}</b></div>
        <div>
          <span>支付方式</span>
          <b>{{
            isWechat
              ? '微信支付'
              : isAlipay
                ? isSandbox
                  ? '支付宝（沙箱）'
                  : '支付宝'
                : `${isWechatChannel ? '微信支付' : '支付宝'}（模拟）`
          }}</b>
        </div>
        <div><span>商品说明</span><b>{{ isRecharge ? '账户余额充值' : '我来投理财申购' }}</b></div>
      </div>

      <template v-if="!expired">
        <template v-if="isRealPay">
          <button class="btn btn--primary btn--block" type="button" :disabled="syncing" @click="syncPayment(false)">
            {{ syncing ? '正在查询支付结果…' : '我已完成支付，刷新状态' }}
          </button>
          <p class="pay-tip">
            <template v-if="isWechat">
              请使用微信扫一扫上方二维码完成支付。支付成功后会自动刷新，也可点击按钮主动查单。
            </template>
            <template v-else>
              请使用支付宝沙箱 App 扫描上方二维码完成支付。支付成功后会自动刷新，也可点击按钮主动查单。
            </template>
          </p>
        </template>
        <template v-else>
          <button class="btn btn--primary btn--block" type="button" :disabled="confirming" @click="confirmPayment">
            {{ confirming ? '正在确认…' : '模拟支付成功' }}
          </button>
          <p class="pay-tip">
            演示环境：点击按钮模拟支付回调；配置真实支付参数后将切换为对应渠道的二维码。
          </p>
        </template>
      </template>
      <button v-else class="btn btn--ghost btn--block" type="button" @click="emit('retry')">
        重新发起支付
      </button>
    </div>
  </el-dialog>
</template>

<style scoped>
.pay-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.pay-head__brand {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
}

.pay-head__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #1677ff;
  box-shadow: 0 0 0 4px rgba(22, 119, 255, 0.12);
}

.pay-head__no {
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 10px;
}

.pay-empty {
  padding: 40px;
  color: var(--ink-faint);
  text-align: center;
}

.pay-body {
  padding: 4px 4px 0;
  text-align: center;
}

.pay-qr {
  position: relative;
  width: 190px;
  height: 190px;
  margin: 6px auto 18px;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fff;
  box-shadow: var(--shadow-sm);
}

.pay-qr__svg {
  width: 100%;
  height: 100%;
}

.pay-qr__image {
  width: 100%;
  height: 100%;
  border-radius: 2px;
  object-fit: contain;
}

.pay-qr__loading {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  color: var(--ink-faint);
  font-size: 12px;
}

.pay-qr__badge {
  position: absolute;
  right: 12px;
  bottom: 12px;
  padding: 2px 6px;
  border-radius: 0;
  background: var(--brand);
  color: #fff8e9;
  font-size: 8px;
  font-weight: 700;
  letter-spacing: 0.12em;
}

.pay-amount {
  color: var(--red);
  font-family: var(--font-mono);
  font-size: 34px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.pay-countdown {
  margin-top: 4px;
  color: var(--ink-soft);
  font-size: 12px;
}

.pay-countdown strong {
  color: var(--gold);
  font-family: var(--font-mono);
}

.pay-countdown.is-expired {
  color: var(--rose);
}

.pay-details {
  display: grid;
  gap: 8px;
  margin: 20px 0;
  padding: 16px;
  border-radius: 2px;
  background: #f7f9fc;
  text-align: left;
}

.pay-details > div {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 12px;
}

.pay-details span {
  color: var(--ink-faint);
}

.pay-details b {
  max-width: 220px;
  overflow: hidden;
  font-weight: 500;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pay-tip {
  margin-top: 12px;
  color: var(--ink-faint);
  font-size: 11px;
  line-height: 1.7;
}

.pay-success {
  padding: 10px 8px 4px;
  text-align: center;
}

.pay-success__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 68px;
  height: 68px;
  border-radius: 50%;
  background: #e8f8f1;
  color: var(--green);
}

.pay-success h3 {
  margin-top: 16px;
  font-size: 22px;
  font-weight: 600;
}

.pay-success p {
  margin: 8px auto 0;
  max-width: 300px;
  color: var(--ink-soft);
  font-size: 13px;
}

.pay-success__amount {
  margin: 18px 0;
  color: var(--green);
  font-family: var(--font-mono);
  font-size: 30px;
  font-weight: 700;
}
</style>
