<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElDialog, ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import BankMark from '@/components/BankMark.vue'
import ProductCard from '@/components/ProductCard.vue'
import PayDialog from '@/components/PayDialog.vue'
import { productApi } from '@/api/products'
import { orderApi } from '@/api/orders'
import { useAuthStore } from '@/stores/auth'
import type { OrderView, PaymentView, Product } from '@/types'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const product = ref<Product | null>(null)
const related = ref<Product[]>([])
const loading = ref(true)
const failed = ref(false)
const amount = ref<number>(0)
const purchaseOpen = ref(false)
const payOpen = ref(false)
const payment = ref<PaymentView | null>(null)
const currentOrder = ref<OrderView | null>(null)
const creating = ref(false)

const rateText = computed(() => {
  if (!product.value) return '—'
  const min = Number(product.value.annualRateMin)
  const max = product.value.annualRateMax == null ? min : Number(product.value.annualRateMax)
  return min === max ? min.toFixed(2) : `${min.toFixed(2)}–${max.toFixed(2)}`
})

const buyable = computed(
  () => product.value?.status === 'ON_SALE' || product.value?.status === 'PRESALE'
)

const statusLabel = computed(() => {
  switch (product.value?.status) {
    case 'PRESALE':
      return '预售中'
    case 'SOLD_OUT':
      return '已售罄'
    case 'OFF_SHELF':
      return '已下架'
    default:
      return '在售'
  }
})

const amountNumber = computed(() => Number(amount.value) || 0)

const amountIssue = computed(() => {
  if (!product.value) return ''
  const min = Number(product.value.minAmount)
  const max = product.value.maxAmount == null ? Number.POSITIVE_INFINITY : Number(product.value.maxAmount)
  const step = Number(product.value.stepAmount)
  if (amountNumber.value <= 0) return '请输入购买金额'
  if (amountNumber.value < min) {
    return `起投金额为 ${min.toLocaleString('zh-CN')} 元`
  }
  if (amountNumber.value > max) {
    return `单笔最高 ${max.toLocaleString('zh-CN')} 元`
  }
  const remainder = (amountNumber.value - min) % step
  if (step > 0 && Math.abs(remainder) > 0.0001) {
    return `购买金额需以 ${step.toLocaleString('zh-CN')} 元递增`
  }
  return ''
})

const expectedInterest = computed(() => {
  if (!product.value) return 0
  const rate = Number(product.value.annualRateMin) / 100
  return (amountNumber.value * rate * product.value.termDays) / 365
})

const interestText = computed(() =>
  expectedInterest.value.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
)

const maturityText = computed(() => {
  if (!product.value) return '—'
  if (product.value.maturityDate) return dayjs(product.value.maturityDate).format('YYYY年MM月DD日')
  const start = product.value.interestStart ? dayjs(product.value.interestStart) : dayjs().add(1, 'day')
  return start.add(product.value.termDays, 'day').format('YYYY年MM月DD日')
})

const minAmountText = computed(() =>
  product.value ? Number(product.value.minAmount).toLocaleString('zh-CN') : '—'
)

const stepAmountText = computed(() =>
  product.value ? Number(product.value.stepAmount).toLocaleString('zh-CN') : '—'
)

const facts = computed(() => {
  if (!product.value) return []
  return [
    { label: '产品期限', value: product.value.termLabel || `${product.value.termDays} 天` },
    { label: '起投金额', value: `${minAmountText.value} 元` },
    { label: '递增金额', value: `${stepAmountText.value} 元` },
    { label: '风险等级', value: product.value.riskLevel || '—' },
    { label: '收益类型', value: product.value.yieldType || '—' },
    { label: '认购币种', value: product.value.currency || '人民币' },
    { label: '发行地区', value: product.value.region || '全国' },
    { label: '申购截止', value: product.value.subscriptionEnd ? dayjs(product.value.subscriptionEnd).format('YYYY-MM-DD') : '—' },
    { label: '起息日', value: product.value.interestStart ? dayjs(product.value.interestStart).format('YYYY-MM-DD') : 'T+1' },
    { label: '产品到期日', value: product.value.maturityDate ? dayjs(product.value.maturityDate).format('YYYY-MM-DD') : maturityText.value },
    { label: '是否可赎回', value: product.value.redeemable || '否' },
    { label: '银行可提前终止', value: product.value.earlyTermination || '—' }
  ]
})

function adjustAmount(direction: 1 | -1) {
  if (!product.value) return
  const step = Number(product.value.stepAmount)
  const min = Number(product.value.minAmount)
  const max = product.value.maxAmount == null ? Number.POSITIVE_INFINITY : Number(product.value.maxAmount)
  const next = Math.min(max, Math.max(min, Math.round((amountNumber.value + direction * step) * 100) / 100))
  amount.value = next
}

function setQuick(kind: 'min' | 'plus1' | 'plus5' | 'max') {
  if (!product.value) return
  const min = Number(product.value.minAmount)
  const max = product.value.maxAmount == null ? Number.POSITIVE_INFINITY : Number(product.value.maxAmount)
  if (kind === 'min') amount.value = min
  if (kind === 'plus1') amount.value = Math.min(max, amountNumber.value + 10000)
  if (kind === 'plus5') amount.value = Math.min(max, amountNumber.value + 50000)
  if (kind === 'max') amount.value = Number.isFinite(max) ? max : amountNumber.value
}

async function load() {
  loading.value = true
  failed.value = false
  product.value = null
  related.value = []
  try {
    const id = route.params.id as string
    const detail = await productApi.detail(id)
    product.value = detail
    amount.value = Number(detail.minAmount)
    try {
      related.value = await productApi.related(id, 3)
    } catch {
      related.value = []
    }
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}

function requestLogin() {
  ElMessageBox.confirm('登录后才能购买理财产品，是否前往登录？', '需要登录', {
    confirmButtonText: '去登录',
    cancelButtonText: '先看看',
    type: 'info'
  })
    .then(() => {
      router.push({ name: 'login', query: { redirect: route.fullPath } })
    })
    .catch(() => undefined)
}

function openPurchase() {
  if (!auth.isLoggedIn) {
    requestLogin()
    return
  }
  if (!buyable.value) {
    ElMessage.warning('该产品当前不可购买')
    return
  }
  if (amountIssue.value) {
    ElMessage.warning(amountIssue.value)
    return
  }
  purchaseOpen.value = true
}

async function confirmPurchase() {
  if (!product.value || creating.value) return
  creating.value = true
  try {
    const order = await orderApi.create({ productId: product.value.id, amount: amountNumber.value })
    currentOrder.value = order
    purchaseOpen.value = false
    const payInfo = await orderApi.pay(order.orderNo)
    payment.value = payInfo
    payOpen.value = true
    ElMessage.success('订单创建成功，请完成支付')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '下单失败，请稍后再试')
  } finally {
    creating.value = false
  }
}

async function retryPayment() {
  if (!currentOrder.value) return
  payOpen.value = false
  await nextTick()
  try {
    const payInfo = await orderApi.pay(currentOrder.value.orderNo)
    payment.value = payInfo
    payOpen.value = true
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '重新发起支付失败')
  }
}

function handlePaid(paid: PaymentView) {
  payment.value = paid
}

function handlePayDone() {
  payOpen.value = false
  router.push('/account')
}

watch(
  () => route.params.id,
  () => load()
)

onMounted(load)
</script>

<template>
  <div class="detail-page">
    <div class="container">
      <nav class="breadcrumb" aria-label="面包屑">
        <router-link to="/">首页</router-link>
        <span>/</span>
        <router-link to="/products">理财产品</router-link>
        <span>/</span>
        <span>{{ product?.name || '产品详情' }}</span>
      </nav>

      <div v-if="loading" class="detail-loading">
        <div class="skeleton detail-loading__main" />
        <div class="skeleton detail-loading__side" />
      </div>

      <div v-else-if="failed || !product" class="detail-error">
        <h2>没有找到这款产品</h2>
        <p>产品可能已下架，或链接有误。</p>
        <router-link to="/products" class="btn btn--primary">返回产品列表</router-link>
      </div>

      <template v-else>
        <div class="detail-grid">
          <div class="detail-main">
            <div class="product-hero">
              <div class="product-hero__head">
                <BankMark :bank="product.bank" size="lg" />
                <div class="product-hero__id">
                  <div class="product-hero__tags">
                    <span class="tag" :class="buyable ? '' : 'tag--muted'">{{ statusLabel }}</span>
                    <span v-if="product.featured" class="tag tag--gold">平台精选</span>
                    <span class="tag tag--muted">{{ product.riskLevel }}</span>
                  </div>
                  <h1>{{ product.name }}</h1>
                  <p>{{ product.bank }} · {{ product.code }}</p>
                </div>
              </div>

              <div class="product-hero__rate-row">
                <div class="product-hero__rate">
                  <span class="rate product-hero__rate-value">{{ rateText }}<small>%</small></span>
                  <span>业绩比较基准（年化）</span>
                </div>
                <div class="product-hero__meta">
                  <div><span>产品期限</span><strong>{{ product.termLabel || `${product.termDays}天` }}</strong></div>
                  <div><span>起投金额</span><strong>{{ minAmountText }} 元</strong></div>
                  <div><span>关注人数</span><strong>{{ product.attentionCount?.toLocaleString('zh-CN') || 0 }}</strong></div>
                </div>
              </div>

              <p class="product-hero__description">
                {{ product.description || '本产品精选优质底层资产，兼顾流动性与收益表现。产品信息以发行机构正式公告为准。' }}
              </p>
            </div>

            <section class="detail-section">
              <h2 class="detail-section__title">产品要素</h2>
              <div class="facts-grid">
                <div v-for="fact in facts" :key="fact.label" class="fact">
                  <span>{{ fact.label }}</span>
                  <strong>{{ fact.value }}</strong>
                </div>
              </div>
            </section>

            <section class="detail-section">
              <h2 class="detail-section__title">产品说明</h2>
              <div class="prose">
                <p>
                  {{ product.name }} 由 {{ product.bank }} 发行，产品期限 {{ product.termLabel || `${product.termDays} 天` }}，
                  业绩比较基准 {{ rateText }}%（年化）。起投金额 {{ minAmountText }} 元，
                  以 {{ stepAmountText }} 元递增。
                </p>
                <p>
                  本产品主要投资于高等级信用债、利率债及现金管理类资产，通过分散配置控制组合波动。
                  产品收益随市场变化而浮动，业绩比较基准不构成收益承诺。
                </p>
                <p>
                  购买前请确认您的风险承受能力与产品风险等级相匹配。产品起息日为
                  {{ product.interestStart ? dayjs(product.interestStart).format('YYYY年MM月DD日') : '购买成功后的下一个工作日' }}，
                  预计到期日为 {{ maturityText }}。
                </p>
              </div>
            </section>

            <section class="detail-section risk-note">
              <h2 class="detail-section__title">风险提示</h2>
              <p>
                理财产品非存款，产品有风险，投资须谨慎。本页面展示的收益率均为业绩比较基准或预期年化收益率，
                不代表实际收益，也不构成任何投资建议。请在购买前仔细阅读产品说明书与风险揭示书，
                并根据自身风险承受能力独立做出决策。
              </p>
            </section>
          </div>

          <aside class="purchase-card">
            <div class="purchase-card__head">
              <span class="purchase-card__eyebrow">收益计算器</span>
              <span class="purchase-card__rate">{{ rateText }}<small>%</small></span>
              <p>按最低年化估算，实际收益以到期清算为准</p>
            </div>

            <div class="purchase-card__field">
              <label for="amount">购买金额</label>
              <div class="amount-input">
                <button type="button" aria-label="减少金额" @click="adjustAmount(-1)">−</button>
                <input
                  id="amount"
                  v-model.number="amount"
                  type="number"
                  inputmode="decimal"
                  :min="product.minAmount"
                  :max="product.maxAmount || undefined"
                  :step="product.stepAmount"
                />
                <span class="amount-input__unit">元</span>
                <button type="button" aria-label="增加金额" @click="adjustAmount(1)">+</button>
              </div>
              <div class="quick-amounts">
                <button type="button" @click="setQuick('min')">起投</button>
                <button type="button" @click="setQuick('plus1')">+1 万</button>
                <button type="button" @click="setQuick('plus5')">+5 万</button>
                <button v-if="product.maxAmount" type="button" @click="setQuick('max')">上限</button>
              </div>
              <p v-if="amountIssue" class="field-error">{{ amountIssue }}</p>
            </div>

            <div class="estimate">
              <div class="estimate__row">
                <span>预计收益</span>
                <strong>¥ {{ interestText }}</strong>
              </div>
              <div class="estimate__row">
                <span>预计到期</span>
                <b>{{ maturityText }}</b>
              </div>
              <div class="estimate__row">
                <span>计息天数</span>
                <b>{{ product.termDays }} 天</b>
              </div>
            </div>

            <button
              class="btn btn--primary btn--block purchase-card__cta"
              type="button"
              :disabled="!buyable || Boolean(amountIssue)"
              @click="openPurchase"
            >
              {{ buyable ? '立即购买' : statusLabel }}
            </button>
            <p class="purchase-card__tip">
              点击购买即表示您已阅读并同意产品说明与风险提示。
            </p>

            <div class="purchase-card__trust">
              <span>信息透明</span>
              <span>在线支付</span>
              <span>订单可查</span>
            </div>
          </aside>
        </div>

        <section v-if="related.length" class="related">
          <div class="section-head">
            <div>
              <p class="eyebrow">YOU MAY ALSO LIKE</p>
              <h2 class="section-title">同类产品推荐</h2>
            </div>
            <router-link to="/products" class="link-arrow">
              查看更多
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M5 12h14M13 6l6 6-6 6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </router-link>
          </div>
          <div class="related-grid">
            <ProductCard v-for="item in related" :key="item.id" :product="item" />
          </div>
        </section>
      </template>
    </div>

    <el-dialog v-model="purchaseOpen" title="确认购买信息" width="420px" align-center append-to-body>
      <div v-if="product" class="confirm-box">
        <div class="confirm-box__product">
          <BankMark :bank="product.bank" size="sm" />
          <div>
            <strong>{{ product.name }}</strong>
            <span>{{ product.bank }} · {{ product.termLabel }}</span>
          </div>
        </div>
        <div class="confirm-box__rows">
          <div><span>购买金额</span><b>¥ {{ amountNumber.toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</b></div>
          <div><span>业绩比较基准</span><b>{{ rateText }}%</b></div>
          <div><span>预计收益</span><b>¥ {{ interestText }}</b></div>
          <div><span>预计到期</span><b>{{ maturityText }}</b></div>
        </div>
        <p class="confirm-box__note">确认后将生成待支付订单，支付单有效期为 15 分钟。</p>
      </div>
      <template #footer>
        <button class="btn btn--ghost btn--sm" type="button" @click="purchaseOpen = false">再想想</button>
        <button class="btn btn--primary btn--sm" type="button" :disabled="creating" @click="confirmPurchase">
          {{ creating ? '正在创建订单…' : '确认并支付' }}
        </button>
      </template>
    </el-dialog>

    <PayDialog
      v-model:open="payOpen"
      :payment="payment"
      @paid="handlePaid"
      @retry="retryPayment"
      @done="handlePayDone"
    />
  </div>
</template>

<style scoped>
.detail-page {
  padding: 28px 0 24px;
}

.breadcrumb {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 4px 0 26px;
  color: var(--ink-faint);
  font-size: 12px;
}

.breadcrumb a:hover {
  color: var(--emerald);
}

.detail-loading {
  display: grid;
  grid-template-columns: 1fr 380px;
  gap: 28px;
}

.detail-loading__main {
  height: 560px;
  border-radius: var(--radius-lg);
}

.detail-loading__side {
  height: 480px;
  border-radius: var(--radius-lg);
}

.detail-error {
  padding: 96px 24px;
  text-align: center;
}

.detail-error h2 {
  font-family: var(--font-display);
  font-size: 30px;
  font-weight: 500;
}

.detail-error p {
  margin: 10px 0 24px;
  color: var(--ink-soft);
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 380px;
  align-items: start;
  gap: 28px;
}

.product-hero {
  padding: 34px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: #fff;
  box-shadow: var(--shadow-md);
}

.product-hero__head {
  display: flex;
  align-items: flex-start;
  gap: 18px;
}

.product-hero__id h1 {
  margin-top: 12px;
  font-size: clamp(28px, 3vw, 38px);
  font-weight: 500;
  letter-spacing: -0.02em;
}

.product-hero__id > p {
  margin-top: 6px;
  color: var(--ink-faint);
  font-size: 12px;
}

.product-hero__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.product-hero__rate-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-top: 32px;
  padding-top: 26px;
  border-top: 1px dashed var(--line);
}

.product-hero__rate {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.product-hero__rate-value {
  color: var(--red);
  font-family: var(--font-mono);
  font-size: clamp(52px, 6vw, 72px);
  line-height: 1;
  font-weight: 500;
}

.product-hero__rate-value small {
  margin-left: 3px;
  font-size: 26px;
}

.product-hero__rate > span:last-child {
  color: var(--ink-faint);
  font-size: 12px;
}

.product-hero__meta {
  display: grid;
  grid-template-columns: repeat(3, auto);
  gap: 28px;
}

.product-hero__meta > div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.product-hero__meta span {
  color: var(--ink-faint);
  font-size: 11px;
}

.product-hero__meta strong {
  font-size: 15px;
  font-weight: 600;
  white-space: nowrap;
}

.product-hero__description {
  margin-top: 28px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
  color: var(--ink-soft);
  font-size: 14px;
  line-height: 1.9;
}

.detail-section {
  margin-top: 28px;
  padding: 30px 34px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--paper);
}

.detail-section__title {
  font-size: 22px;
  font-weight: 600;
}

.facts-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0;
  margin-top: 22px;
  border-top: 1px solid var(--line);
  border-left: 1px solid var(--line);
}

.fact {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 16px 18px;
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.fact span {
  color: var(--ink-faint);
  font-size: 11px;
}

.fact strong {
  font-size: 13px;
  font-weight: 600;
}

.prose {
  display: grid;
  gap: 12px;
  margin-top: 16px;
  color: var(--ink-soft);
  font-size: 14px;
  line-height: 1.95;
}

.risk-note {
  background: #fff8f8;
  border-color: #ffe0e2;
}

.risk-note p {
  margin-top: 12px;
  color: #9f4a4e;
  font-size: 13px;
  line-height: 1.9;
}

/* Purchase card */
.purchase-card {
  position: sticky;
  top: 102px;
  padding: 28px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--paper);
  box-shadow: var(--shadow-md);
}

.purchase-card__head {
  padding-bottom: 20px;
  border-bottom: 1px dashed var(--line);
}

.purchase-card__eyebrow {
  color: var(--ink-faint);
  font-size: 11px;
  letter-spacing: 0.08em;
}

.purchase-card__rate {
  display: block;
  margin-top: 4px;
  color: var(--red);
  font-family: var(--font-mono);
  font-size: 44px;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
}

.purchase-card__rate small {
  margin-left: 2px;
  font-size: 18px;
}

.purchase-card__head p {
  margin-top: 4px;
  color: var(--ink-faint);
  font-size: 11px;
}

.purchase-card__field {
  margin-top: 20px;
}

.purchase-card__field > label {
  display: block;
  margin-bottom: 8px;
  color: var(--ink-soft);
  font-size: 12px;
  font-weight: 600;
}

.amount-input {
  display: flex;
  align-items: center;
  height: 50px;
  padding: 0 6px;
  border: 1px solid var(--line-strong);
  border-radius: 3px;
  background: #f7f9fc;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.amount-input:focus-within {
  border-color: var(--emerald);
  box-shadow: 0 0 0 3px rgba(47, 136, 255, 0.12);
}

.amount-input button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border: 0;
  border-radius: 2px;
  background: #fff;
  color: var(--ink-soft);
  font-size: 18px;
  cursor: pointer;
}

.amount-input button:hover {
  color: var(--emerald);
  background: var(--emerald-soft);
}

.amount-input input {
  flex: 1;
  min-width: 0;
  padding: 0 10px;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--ink);
  font-size: 22px;
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
  text-align: center;
}

.amount-input input::-webkit-outer-spin-button,
.amount-input input::-webkit-inner-spin-button {
  margin: 0;
  -webkit-appearance: none;
}

.amount-input__unit {
  color: var(--ink-faint);
  font-size: 12px;
}

.quick-amounts {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.quick-amounts button {
  padding: 5px 12px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: transparent;
  color: var(--ink-soft);
  font-size: 11px;
  cursor: pointer;
}

.quick-amounts button:hover {
  border-color: var(--emerald);
  color: var(--emerald);
}

.field-error {
  margin-top: 8px;
  color: var(--rose);
  font-size: 11px;
}

.estimate {
  display: grid;
  gap: 10px;
  margin-top: 20px;
  padding: 18px;
  border-radius: 4px;
  background: #f7f9fc;
}

.estimate__row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 12px;
  font-size: 12px;
}

.estimate__row span {
  color: var(--ink-faint);
}

.estimate__row strong {
  color: var(--red);
  font-family: var(--font-mono);
  font-size: 24px;
  font-weight: 500;
  font-variant-numeric: tabular-nums;
}

.estimate__row b {
  font-size: 12px;
  font-weight: 600;
}

.purchase-card__cta {
  margin-top: 20px;
}

.purchase-card__tip {
  margin-top: 10px;
  color: var(--ink-faint);
  font-size: 11px;
  line-height: 1.7;
  text-align: center;
}

.purchase-card__trust {
  display: flex;
  justify-content: space-around;
  gap: 8px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed var(--line);
  color: var(--ink-faint);
  font-size: 10px;
}

.purchase-card__trust span {
  position: relative;
  padding-left: 10px;
}

.purchase-card__trust span::before {
  position: absolute;
  top: 50%;
  left: 0;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--gold);
  content: '';
  transform: translateY(-50%);
}

/* Related */
.related {
  margin-top: 64px;
}

.related-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 22px;
}

/* Confirm */
.confirm-box__product {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px dashed var(--line);
}

.confirm-box__product div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.confirm-box__product strong {
  font-size: 14px;
}

.confirm-box__product span {
  color: var(--ink-faint);
  font-size: 11px;
}

.confirm-box__rows {
  display: grid;
  gap: 9px;
  padding: 16px 0;
}

.confirm-box__rows > div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
}

.confirm-box__rows span {
  color: var(--ink-faint);
}

.confirm-box__rows b {
  font-weight: 600;
}

.confirm-box__note {
  padding: 12px;
  border-radius: 3px;
  background: var(--red-soft);
  color: #a94448;
  font-size: 11px;
  line-height: 1.7;
}

@media (max-width: 1040px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }

  .purchase-card {
    position: static;
  }

  .detail-loading {
    grid-template-columns: 1fr;
  }

  .detail-loading__side {
    display: none;
  }

  .related-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 720px) {
  .product-hero,
  .detail-section {
    padding: 24px;
  }

  .product-hero__rate-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .product-hero__meta {
    width: 100%;
    justify-content: space-between;
    gap: 12px;
  }

  .facts-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .related-grid {
    grid-template-columns: 1fr;
  }
}
</style>
