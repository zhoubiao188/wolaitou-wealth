<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import PayDialog from '@/components/PayDialog.vue'
import BankMark from '@/components/BankMark.vue'
import { orderApi } from '@/api/orders'
import { walletApi } from '@/api/wallet'
import { userApi } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import type {
  OrderStatus,
  OrderSummary,
  OrderView,
  PaymentView,
  RechargeChannel,
  RechargeView,
  UserProfile,
  WithdrawalChannel,
  WithdrawalStatus,
  WithdrawalView
} from '@/types'

const auth = useAuthStore()
const route = useRoute()

const orderStatuses: OrderStatus[] = ['PENDING_PAYMENT', 'PAID', 'EARNING', 'COMPLETED', 'CANCELLED']
const initialStatus = typeof route.query.status === 'string' ? route.query.status : ''
const activeTab = ref<'orders' | 'recharge' | 'withdraw' | 'profile' | 'security'>(
  route.query.tab === 'profile'
    ? 'profile'
    : route.query.tab === 'security'
      ? 'security'
      : route.query.tab === 'recharge'
        ? 'recharge'
        : route.query.tab === 'withdraw'
          ? 'withdraw'
          : 'orders'
)
const profile = ref<UserProfile | null>(null)
const summary = ref<OrderSummary | null>(null)
const orders = ref<OrderView[]>([])
const ordersTotal = ref(0)
const ordersPage = ref(1)
const ordersSize = 6
const statusFilter = ref<OrderStatus | ''>(
  orderStatuses.includes(initialStatus as OrderStatus) ? (initialStatus as OrderStatus) : ''
)
const ordersLoading = ref(true)
const profileLoading = ref(true)
const savingProfile = ref(false)
const savingPassword = ref(false)

const profileForm = ref({ email: '', phone: '', avatar: '' })
const passwordForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

const payOpen = ref(false)
const payment = ref<PaymentView | null>(null)
const payingOrder = ref<OrderView | null>(null)

const recharges = ref<RechargeView[]>([])
const rechargeTotal = ref(0)
const rechargePage = ref(1)
const rechargeSize = 6
const rechargeLoading = ref(false)
const rechargeStatusMeta: Record<string, { label: string; className: string }> = {
  PENDING: { label: '待支付', className: 'status--pending' },
  SUCCESS: { label: '已到账', className: 'status--earning' },
  CANCELLED: { label: '已取消', className: 'status--cancelled' }
}

const rechargeOpen = ref(false)
const rechargeAmount = ref(1000)
const rechargeChannel = ref<RechargeChannel>('ALIPAY')
const rechargeSubmitting = ref(false)
const lastRechargeAmount = ref(1000)
const lastRechargeChannel = ref<RechargeChannel>('ALIPAY')
const quickAmounts = [100, 500, 1000, 5000]

const withdrawals = ref<WithdrawalView[]>([])
const withdrawalTotal = ref(0)
const withdrawalPage = ref(1)
const withdrawalSize = 6
const withdrawalLoading = ref(false)
const withdrawalStatusMeta: Record<WithdrawalStatus, { label: string; className: string }> = {
  PENDING_REVIEW: { label: '审核中', className: 'status--pending' },
  APPROVED: { label: '待打款', className: 'status--paid' },
  PROCESSING: { label: '打款中', className: 'status--paid' },
  WAIT_USER_CONFIRM: { label: '待微信确认', className: 'status--pending' },
  SUCCESS: { label: '已到账', className: 'status--earning' },
  FAILED: { label: '打款失败', className: 'status--cancelled' },
  REJECTED: { label: '已驳回', className: 'status--cancelled' },
  CANCELLED: { label: '已取消', className: 'status--cancelled' }
}

const withdrawOpen = ref(false)
const withdrawAmount = ref(100)
const withdrawChannel = ref<WithdrawalChannel>('ALIPAY')
const withdrawAccount = ref('')
const withdrawRealName = ref('')
const withdrawSubmitting = ref(false)

const statusOptions: Array<{ label: string; value: OrderStatus | '' }> = [
  { label: '全部订单', value: '' },
  { label: '待支付', value: 'PENDING_PAYMENT' },
  { label: '已支付', value: 'PAID' },
  { label: '收益中', value: 'EARNING' },
  { label: '已完成', value: 'COMPLETED' },
  { label: '已取消', value: 'CANCELLED' }
]

const statusMeta: Record<OrderStatus, { label: string; className: string }> = {
  PENDING_PAYMENT: { label: '待支付', className: 'status--pending' },
  PAID: { label: '已支付', className: 'status--paid' },
  EARNING: { label: '收益中', className: 'status--earning' },
  COMPLETED: { label: '已完成', className: 'status--completed' },
  CANCELLED: { label: '已取消', className: 'status--cancelled' }
}

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 6) return '夜深了'
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const initial = computed(() => auth.displayName.slice(0, 1).toUpperCase())
const roleLabel = computed(() => (profile.value?.roles.includes('ROLE_ADMIN') ? '平台管理员' : '普通会员'))
const memberSince = computed(() =>
  profile.value?.createdAt ? dayjs(profile.value.createdAt).format('YYYY年MM月') : '—'
)

const investedText = computed(() =>
  Number(summary.value?.totalInvested || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
)
const balanceText = computed(() =>
  Number(profile.value?.balance || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
)
const frozenText = computed(() =>
  Number(profile.value?.frozenBalance || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
)
const interestText = computed(() =>
  Number(summary.value?.expectedInterest || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
)

function money(value: number | string | null | undefined) {
  return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function dateText(value?: string | null) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '—'
}

async function loadProfile() {
  profileLoading.value = true
  try {
    const result = await auth.refreshProfile()
    profile.value = result
    if (result) {
      profileForm.value = {
        email: result.email || '',
        phone: result.phone || '',
        avatar: result.avatar || ''
      }
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '个人信息加载失败')
  } finally {
    profileLoading.value = false
  }
}

async function loadSummary() {
  try {
    summary.value = await orderApi.summary()
  } catch {
    summary.value = null
  }
}

async function loadRecharges() {
  rechargeLoading.value = true
  try {
    const result = await walletApi.listRecharges(rechargePage.value, rechargeSize)
    recharges.value = result.items
    rechargeTotal.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '充值记录加载失败')
    recharges.value = []
    rechargeTotal.value = 0
  } finally {
    rechargeLoading.value = false
  }
}

async function loadWithdrawals() {
  withdrawalLoading.value = true
  try {
    const result = await walletApi.listWithdrawals(withdrawalPage.value, withdrawalSize)
    withdrawals.value = result.items
    withdrawalTotal.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '提现记录加载失败')
    withdrawals.value = []
    withdrawalTotal.value = 0
  } finally {
    withdrawalLoading.value = false
  }
}

function channelLabel(channel: RechargeChannel | WithdrawalChannel | string) {
  return channel === 'WECHAT' ? '微信' : '支付宝'
}

async function loadOrders() {
  ordersLoading.value = true
  try {
    const result = await orderApi.list({
      status: statusFilter.value,
      page: ordersPage.value,
      size: ordersSize
    })
    orders.value = result.items
    ordersTotal.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '订单加载失败')
    orders.value = []
    ordersTotal.value = 0
  } finally {
    ordersLoading.value = false
  }
}

function chooseStatus(status: OrderStatus | '') {
  if (statusFilter.value === status) return
  statusFilter.value = status
  ordersPage.value = 1
  loadOrders()
}

function changePage(next: number) {
  ordersPage.value = next
  loadOrders()
}

function changeRechargePage(next: number) {
  rechargePage.value = next
  loadRecharges()
}

function changeWithdrawalPage(next: number) {
  withdrawalPage.value = next
  loadWithdrawals()
}

async function saveProfile() {
  if (savingProfile.value) return
  if (profileForm.value.phone && !/^1[3-9]\d{9}$/.test(profileForm.value.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  savingProfile.value = true
  try {
    const updated = await userApi.updateProfile({
      email: profileForm.value.email.trim(),
      phone: profileForm.value.phone.trim(),
      avatar: profileForm.value.avatar.trim()
    })
    profile.value = updated
    auth.user = {
      id: updated.id,
      username: updated.username,
      email: updated.email,
      phone: updated.phone,
      avatar: updated.avatar,
      roles: updated.roles
    }
    localStorage.setItem('wlt_current_user', JSON.stringify(auth.user))
    ElMessage.success('个人信息已更新')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败')
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  if (savingPassword.value) return
  const form = passwordForm.value
  if (!form.oldPassword) {
    ElMessage.warning('请输入原密码')
    return
  }
  if (form.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (form.newPassword !== form.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  savingPassword.value = true
  try {
    await userApi.changePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
    ElMessage.success('登录密码已更新')
    passwordForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '密码修改失败')
  } finally {
    savingPassword.value = false
  }
}

async function payOrder(order: OrderView) {
  try {
    payingOrder.value = order
    const payInfo = await orderApi.pay(order.orderNo)
    payment.value = payInfo
    payOpen.value = true
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '发起支付失败')
  }
}

async function cancelOrder(order: OrderView) {
  try {
    await ElMessageBox.confirm(`确认取消订单 ${order.orderNo} 吗？`, '取消订单', {
      confirmButtonText: '确认取消',
      cancelButtonText: '再想想',
      type: 'warning'
    })
    await orderApi.cancel(order.orderNo)
    ElMessage.success('订单已取消')
    loadOrders()
    loadSummary()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error instanceof Error ? error.message : '取消失败')
    }
  }
}

async function handlePaid() {
  rechargeOpen.value = false
  withdrawOpen.value = false
  await Promise.all([loadOrders(), loadSummary(), loadProfile(), loadRecharges()])
}

function handlePayDone() {
  payOpen.value = false
  rechargeOpen.value = false
  withdrawOpen.value = false
  loadOrders()
  loadSummary()
  loadProfile()
  loadRecharges()
}

function openRecharge() {
  rechargeAmount.value = 1000
  rechargeChannel.value = 'ALIPAY'
  rechargeOpen.value = true
}

async function submitRecharge() {
  if (rechargeSubmitting.value) return
  const amount = Number(rechargeAmount.value)
  if (!Number.isFinite(amount) || amount < 1 || amount > 50000) {
    ElMessage.warning('单次充值金额需在 1 - 50,000 元之间')
    return
  }
  rechargeSubmitting.value = true
  try {
    lastRechargeAmount.value = amount
    lastRechargeChannel.value = rechargeChannel.value
    const payInfo = await walletApi.createRecharge(amount, rechargeChannel.value)
    payingOrder.value = null
    payment.value = payInfo
    rechargeOpen.value = false
    payOpen.value = true
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '发起充值失败')
  } finally {
    rechargeSubmitting.value = false
  }
}

function openWithdraw() {
  const available = Number(profile.value?.balance || 0)
  withdrawAmount.value = Math.min(100, available) || 1
  withdrawChannel.value = 'ALIPAY'
  withdrawAccount.value = ''
  withdrawRealName.value = ''
  withdrawOpen.value = true
}

function setWithdrawAmount(value: number | 'all') {
  const available = Number(profile.value?.balance || 0)
  withdrawAmount.value = value === 'all' ? available : Math.min(value, available)
}

async function submitWithdrawal() {
  if (withdrawSubmitting.value) return
  const amount = Number(withdrawAmount.value)
  if (!Number.isFinite(amount) || amount < 1 || amount > 50000) {
    ElMessage.warning('单次提现金额需在 1 - 50,000 元之间')
    return
  }
  if (amount > Number(profile.value?.balance || 0)) {
    ElMessage.warning('提现金额不能超过可用余额')
    return
  }
  if (withdrawChannel.value === 'ALIPAY' && !withdrawAccount.value.trim()) {
    ElMessage.warning('请填写支付宝账号')
    return
  }
  if (withdrawChannel.value === 'WECHAT') {
    if (!profile.value?.wechatBound) {
      ElMessage.warning('当前账户未绑定微信，请先使用微信登录')
      return
    }
    if (amount >= 2000 && !withdrawRealName.value.trim()) {
      ElMessage.warning('微信提现 2,000 元及以上需填写真实姓名')
      return
    }
  }
  withdrawSubmitting.value = true
  try {
    await walletApi.createWithdrawal({
      amount,
      channel: withdrawChannel.value,
      account: withdrawChannel.value === 'ALIPAY' ? withdrawAccount.value.trim() : undefined,
      realName: withdrawRealName.value.trim() || undefined
    })
    withdrawOpen.value = false
    ElMessage.success('提现申请已提交，等待管理员审核')
    await Promise.all([loadProfile(), loadWithdrawals()])
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '提交提现申请失败')
  } finally {
    withdrawSubmitting.value = false
  }
}

async function cancelWithdrawal(item: WithdrawalView) {
  try {
    await ElMessageBox.confirm(
      `确认取消提现 ${item.withdrawalNo} 吗？取消后冻结金额将退回可用余额。`,
      '取消提现',
      { confirmButtonText: '确认取消', cancelButtonText: '再想想', type: 'warning' }
    )
    await walletApi.cancelWithdrawal(item.withdrawalNo)
    ElMessage.success('提现已取消，资金已退回')
    await Promise.all([loadProfile(), loadWithdrawals()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error instanceof Error ? error.message : '取消提现失败')
    }
  }
}

async function syncWithdrawal(item: WithdrawalView) {
  try {
    await walletApi.syncWithdrawal(item.withdrawalNo)
    await Promise.all([loadProfile(), loadWithdrawals()])
    ElMessage.success('提现状态已刷新')
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '刷新提现状态失败')
  }
}

async function retryPayment() {
  if (payingOrder.value) {
    await payOrder(payingOrder.value)
    return
  }
  if (payment.value?.bizType === 'RECHARGE') {
    payOpen.value = false
    await nextTick()
    try {
      const payInfo = await walletApi.createRecharge(lastRechargeAmount.value, lastRechargeChannel.value)
      payment.value = payInfo
      payOpen.value = true
    } catch (error) {
      ElMessage.error(error instanceof Error ? error.message : '重新发起充值失败')
    }
  }
}

watch(activeTab, (tab) => {
  if (tab === 'orders') loadOrders()
  if (tab === 'recharge') loadRecharges()
  if (tab === 'withdraw') loadWithdrawals()
})

watch(
  () => route.query.status,
  (value) => {
    const next = typeof value === 'string' && orderStatuses.includes(value as OrderStatus)
      ? (value as OrderStatus)
      : ''
    if (next !== statusFilter.value) {
      activeTab.value = 'orders'
      statusFilter.value = next
      ordersPage.value = 1
      loadOrders()
    }
  }
)

onMounted(() => {
  loadProfile()
  loadSummary()
  if (activeTab.value === 'recharge') {
    loadRecharges()
  } else if (activeTab.value === 'withdraw') {
    loadWithdrawals()
  } else {
    loadOrders()
  }
})
</script>

<template>
  <div class="account-page">
    <div class="container">
      <div class="account-head">
        <div>
          <p class="eyebrow">MY ACCOUNT</p>
          <h1 class="account-head__title display">{{ greeting }}，{{ auth.displayName }}</h1>
          <p class="account-head__sub">这里是你的资产概览、订单与账户设置。</p>
        </div>
        <router-link to="/products" class="btn btn--primary btn--sm">继续理财</router-link>
      </div>

      <section class="asset-grid">
        <div class="asset-card asset-card--primary">
          <span class="asset-card__label">总资产（元）</span>
          <strong class="asset-card__value">{{ investedText }}</strong>
          <div class="asset-card__foot">
            <span>预计累计收益</span>
            <b>¥ {{ interestText }}</b>
          </div>
          <span class="asset-card__ring" />
        </div>
        <div class="asset-card">
          <span class="asset-card__label">持有中订单</span>
          <strong class="asset-card__value asset-card__value--ink">{{ summary?.activeOrders || 0 }}</strong>
          <span class="asset-card__hint">已支付与收益中的产品</span>
        </div>
        <div class="asset-card">
          <span class="asset-card__label">待支付订单</span>
          <strong class="asset-card__value asset-card__value--ink">{{ summary?.pendingOrders || 0 }}</strong>
          <span class="asset-card__hint">请在 15 分钟内完成支付</span>
        </div>
        <div class="asset-card wallet-card">
          <span class="asset-card__label">账户余额（元）</span>
          <strong class="asset-card__value asset-card__value--ink">{{ balanceText }}</strong>
          <div class="wallet-card__foot">
            <span class="asset-card__hint">
              可用余额
              <template v-if="Number(profile?.frozenBalance || 0) > 0"> · 冻结中 ¥{{ frozenText }}</template>
            </span>
            <div class="wallet-card__actions">
              <button class="wallet-card__btn" type="button" @click="openRecharge">充值</button>
              <button class="wallet-card__btn wallet-card__btn--ghost" type="button" @click="openWithdraw">提现</button>
            </div>
          </div>
        </div>
      </section>

      <div class="account-layout">
        <aside class="account-side">
          <div class="profile-mini">
            <span class="profile-mini__avatar">
              <img v-if="profile?.avatar" :src="profile.avatar" alt="" />
              <template v-else>{{ initial }}</template>
            </span>
            <strong>{{ profile?.username || auth.displayName }}</strong>
            <span class="tag tag--muted">{{ roleLabel }}</span>
            <p>加入于 {{ memberSince }}</p>
          </div>

          <nav class="account-nav" aria-label="账户导航">
            <button type="button" :class="{ 'is-active': activeTab === 'orders' }" @click="activeTab = 'orders'">
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
                <rect x="4" y="3" width="16" height="18" rx="3" />
                <path d="M8 8h8M8 12h8M8 16h5" stroke-linecap="round" />
              </svg>
              我的订单
            </button>
            <button type="button" :class="{ 'is-active': activeTab === 'recharge' }" @click="activeTab = 'recharge'">
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
                <rect x="3" y="6" width="18" height="13" rx="3" />
                <path d="M3 10h18M16 14h2" stroke-linecap="round" />
              </svg>
              充值记录
            </button>
            <button type="button" :class="{ 'is-active': activeTab === 'withdraw' }" @click="activeTab = 'withdraw'">
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
                <path d="M12 19V5M6 11l6-6 6 6" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
              提现记录
            </button>
            <button type="button" :class="{ 'is-active': activeTab === 'profile' }" @click="activeTab = 'profile'">
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
                <circle cx="12" cy="8" r="4" />
                <path d="M4 21a8 8 0 0 1 16 0" stroke-linecap="round" />
              </svg>
              个人资料
            </button>
            <button type="button" :class="{ 'is-active': activeTab === 'security' }" @click="activeTab = 'security'">
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7">
                <rect x="4" y="10" width="16" height="11" rx="3" />
                <path d="M8 10V7a4 4 0 0 1 8 0v3" stroke-linecap="round" />
              </svg>
              安全设置
            </button>
          </nav>

          <div class="side-help">
            <p>需要帮助？</p>
            <router-link to="/help">前往帮助中心 →</router-link>
          </div>
        </aside>

        <section class="account-content">
          <template v-if="activeTab === 'orders'">
            <div class="content-head">
              <div>
                <h2>我的订单</h2>
                <p>共 {{ ordersTotal }} 笔订单，支付成功后可在到期日查看清算结果。</p>
              </div>
              <button class="refresh-btn" type="button" :disabled="ordersLoading" @click="loadOrders">刷新</button>
            </div>

            <div class="status-chips">
              <button
                v-for="option in statusOptions"
                :key="option.value"
                type="button"
                class="chip"
                :class="{ 'is-active': statusFilter === option.value }"
                @click="chooseStatus(option.value)"
              >
                {{ option.label }}
              </button>
            </div>

            <div v-if="ordersLoading" class="order-list">
              <div v-for="index in 3" :key="index" class="order-skeleton skeleton" />
            </div>

            <div v-else-if="orders.length" class="order-list">
              <article v-for="order in orders" :key="order.id" class="order-card">
                <div class="order-card__head">
                  <div class="order-card__product">
                    <BankMark :bank="order.bank" size="sm" />
                    <div>
                      <strong>{{ order.productName }}</strong>
                      <span>{{ order.bank }} · {{ order.termDays }} 天</span>
                    </div>
                  </div>
                  <span class="status" :class="statusMeta[order.status].className">
                    {{ statusMeta[order.status].label }}
                  </span>
                </div>

                <div class="order-card__numbers">
                  <div>
                    <span>购买金额</span>
                    <strong>¥ {{ money(order.amount) }}</strong>
                  </div>
                  <div>
                    <span>业绩比较基准</span>
                    <strong>{{ Number(order.annualRate).toFixed(2) }}%</strong>
                  </div>
                  <div>
                    <span>预计收益</span>
                    <strong>¥ {{ money(order.expectedInterest) }}</strong>
                  </div>
                </div>

                <div class="order-card__meta">
                  <span>订单号 <b>{{ order.orderNo }}</b></span>
                  <span>下单时间 <b>{{ dateText(order.createdAt) }}</b></span>
                  <span v-if="order.interestStartAt">起息日 <b>{{ dayjs(order.interestStartAt).format('YYYY-MM-DD') }}</b></span>
                  <span v-if="order.maturityAt">到期日 <b>{{ dayjs(order.maturityAt).format('YYYY-MM-DD') }}</b></span>
                </div>

                <div class="order-card__actions">
                  <template v-if="order.status === 'PENDING_PAYMENT'">
                    <button class="btn btn--primary btn--sm" type="button" @click="payOrder(order)">去支付</button>
                    <button class="btn btn--ghost btn--sm" type="button" @click="cancelOrder(order)">取消订单</button>
                  </template>
                  <router-link
                    :to="{ name: 'product-detail', params: { id: order.productId } }"
                    class="btn btn--ghost btn--sm"
                  >
                    查看产品
                  </router-link>
                </div>
              </article>
            </div>

            <div v-else class="empty-state">
              <div class="empty-state__icon">
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <rect x="4" y="3" width="16" height="18" rx="3" />
                  <path d="M8 9h8M8 13h5" stroke-linecap="round" />
                </svg>
              </div>
              <h3>{{ statusFilter ? '该状态下暂无订单' : '还没有理财订单' }}</h3>
              <p>从一款合适的产品开始，让积蓄慢慢生长。</p>
              <router-link to="/products" class="btn btn--primary btn--sm">去挑选产品</router-link>
            </div>

            <div v-if="ordersTotal > ordersSize" class="pagination">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="ordersTotal"
                :page-size="ordersSize"
                :current-page="ordersPage"
                @current-change="changePage"
              />
            </div>
          </template>

          <template v-else-if="activeTab === 'recharge'">
            <div class="content-head">
              <div>
                <h2>充值记录</h2>
                <p>支持支付宝/微信扫码充值，支付成功后余额实时到账。</p>
              </div>
              <button class="refresh-btn" type="button" :disabled="rechargeLoading" @click="loadRecharges">刷新</button>
            </div>

            <div v-if="rechargeLoading" class="order-list">
              <div v-for="index in 3" :key="index" class="order-skeleton skeleton" />
            </div>

            <div v-else-if="recharges.length" class="recharge-list">
              <div v-for="item in recharges" :key="item.rechargeNo" class="recharge-item">
                <div class="recharge-item__main">
                  <strong>¥ {{ money(item.amount) }}</strong>
                  <span>{{ item.rechargeNo }} · {{ channelLabel(item.channel) }}</span>
                </div>
                <div class="recharge-item__meta">
                  <span class="status" :class="rechargeStatusMeta[item.status]?.className || 'status--completed'">
                    {{ rechargeStatusMeta[item.status]?.label || item.status }}
                  </span>
                  <time>{{ dateText(item.createdAt) }}</time>
                </div>
              </div>
            </div>

            <div v-else class="empty-state">
              <div class="empty-state__icon">
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <rect x="3" y="6" width="18" height="13" rx="3" />
                  <path d="M3 10h18M16 14h2" stroke-linecap="round" />
                </svg>
              </div>
              <h3>还没有充值记录</h3>
              <p>支持支付宝/微信扫码充值，余额可用于后续理财。</p>
              <button class="btn btn--primary btn--sm" type="button" @click="openRecharge">立即充值</button>
            </div>

            <div v-if="rechargeTotal > rechargeSize" class="pagination">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="rechargeTotal"
                :page-size="rechargeSize"
                :current-page="rechargePage"
                @current-change="changeRechargePage"
              />
            </div>
          </template>

          <template v-else-if="activeTab === 'withdraw'">
            <div class="content-head">
              <div>
                <h2>提现记录</h2>
                <p>提现申请需管理员审核，审核通过后自动打款；驳回或失败会退回余额。</p>
              </div>
              <div class="content-head__actions">
                <button class="refresh-btn" type="button" :disabled="withdrawalLoading" @click="loadWithdrawals">刷新</button>
                <button class="btn btn--primary btn--sm" type="button" @click="openWithdraw">申请提现</button>
              </div>
            </div>

            <div v-if="withdrawalLoading" class="order-list">
              <div v-for="index in 3" :key="index" class="order-skeleton skeleton" />
            </div>

            <div v-else-if="withdrawals.length" class="withdrawal-list">
              <article v-for="item in withdrawals" :key="item.withdrawalNo" class="withdrawal-item">
                <div class="withdrawal-item__head">
                  <div class="withdrawal-item__title">
                    <strong>¥ {{ money(item.amount) }}</strong>
                    <span>
                      {{ item.withdrawalNo }} · {{ channelLabel(item.channel) }}
                      <template v-if="item.mock"> · 模拟打款</template>
                    </span>
                  </div>
                  <span class="status" :class="withdrawalStatusMeta[item.status].className">
                    {{ withdrawalStatusMeta[item.status].label }}
                  </span>
                </div>
                <div class="withdrawal-item__meta">
                  <span>申请时间 {{ dateText(item.createdAt) }}</span>
                  <span v-if="item.reviewedAt">审核时间 {{ dateText(item.reviewedAt) }}</span>
                  <span v-if="item.accountMasked">到账账号 {{ item.accountMasked }}</span>
                </div>
                <p v-if="item.status === 'WAIT_USER_CONFIRM'" class="withdrawal-tip">
                  请打开微信完成收款确认，确认后回到本页刷新状态。
                </p>
                <p v-if="item.reviewRemark" class="withdrawal-reason">审核备注：{{ item.reviewRemark }}</p>
                <p v-if="item.failReason" class="withdrawal-reason">失败原因：{{ item.failReason }}</p>
                <div
                  v-if="item.status === 'PENDING_REVIEW' || item.status === 'PROCESSING' || item.status === 'WAIT_USER_CONFIRM'"
                  class="withdrawal-item__actions"
                >
                  <button
                    v-if="item.status === 'PENDING_REVIEW'"
                    class="btn btn--ghost btn--sm"
                    type="button"
                    @click="cancelWithdrawal(item)"
                  >
                    取消提现
                  </button>
                  <button
                    v-if="item.status === 'PROCESSING' || item.status === 'WAIT_USER_CONFIRM'"
                    class="btn btn--ghost btn--sm"
                    type="button"
                    @click="syncWithdrawal(item)"
                  >
                    刷新状态
                  </button>
                </div>
              </article>
            </div>

            <div v-else class="empty-state">
              <div class="empty-state__icon">
                <svg width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
                  <path d="M12 19V5M6 11l6-6 6 6" stroke-linecap="round" stroke-linejoin="round" />
                </svg>
              </div>
              <h3>还没有提现记录</h3>
              <p>审核通过后自动打款，支持支付宝与微信零钱。</p>
              <button class="btn btn--primary btn--sm" type="button" @click="openWithdraw">申请提现</button>
            </div>

            <div v-if="withdrawalTotal > withdrawalSize" class="pagination">
              <el-pagination
                background
                layout="prev, pager, next"
                :total="withdrawalTotal"
                :page-size="withdrawalSize"
                :current-page="withdrawalPage"
                @current-change="changeWithdrawalPage"
              />
            </div>
          </template>

          <template v-else-if="activeTab === 'profile'">
            <div class="content-head">
              <div>
                <h2>个人资料</h2>
                <p>完善联系方式，便于接收产品与账户通知。</p>
              </div>
            </div>

            <div class="profile-panel">
              <div class="profile-avatar">
                <span class="profile-avatar__circle">
                  <img v-if="profile?.avatar" :src="profile.avatar" alt="" />
                  <template v-else>{{ initial }}</template>
                </span>
                <div>
                  <strong>{{ profile?.username }}</strong>
                  <p>头像地址可填写图片 URL，留空则显示用户名首字。</p>
                </div>
              </div>

              <el-form label-position="top" class="profile-form" @submit.prevent>
                <el-form-item label="用户名">
                  <el-input :model-value="profile?.username" disabled />
                </el-form-item>
                <el-form-item label="邮箱">
                  <el-input v-model="profileForm.email" placeholder="用于接收账户通知" />
                </el-form-item>
                <el-form-item label="手机号">
                  <el-input v-model="profileForm.phone" maxlength="11" placeholder="11 位手机号" />
                </el-form-item>
                <el-form-item label="头像地址">
                  <el-input v-model="profileForm.avatar" placeholder="https://..." />
                </el-form-item>
              </el-form>

              <div class="panel-actions">
                <button class="btn btn--primary btn--sm" type="button" :disabled="savingProfile || profileLoading" @click="saveProfile">
                  {{ savingProfile ? '保存中…' : '保存资料' }}
                </button>
              </div>
            </div>
          </template>

          <template v-else>
            <div class="content-head">
              <div>
                <h2>安全设置</h2>
                <p>定期更换密码，保护账户与资产安全。</p>
              </div>
            </div>

            <div class="security-panel">
              <h3>修改登录密码</h3>
              <el-form label-position="top" class="security-form" @submit.prevent>
                <el-form-item label="原密码">
                  <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
                </el-form-item>
                <el-form-item label="新密码">
                  <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="至少 6 位" />
                </el-form-item>
                <el-form-item label="确认新密码">
                  <el-input v-model="passwordForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
                </el-form-item>
              </el-form>
              <button class="btn btn--primary btn--sm" type="button" :disabled="savingPassword" @click="savePassword">
                {{ savingPassword ? '提交中…' : '更新密码' }}
              </button>
            </div>

            <div class="security-notes">
              <div class="security-note">
                <strong>登录会话</strong>
                <p>当前使用 JWT 令牌认证，有效期 24 小时。令牌过期后需重新登录。</p>
              </div>
              <div class="security-note">
                <strong>密码存储</strong>
                <p>密码使用 BCrypt 单向加密存储，平台不会保存或展示明文密码。</p>
              </div>
              <div class="security-note">
                <strong>异常提醒</strong>
                <p>如发现账户异常，请立即修改密码并联系客服 400-800-2026。</p>
              </div>
            </div>
          </template>
        </section>
      </div>
    </div>

    <el-dialog v-model="rechargeOpen" title="账户充值" width="420px" align-center append-to-body>
      <div class="recharge-box">
        <p class="recharge-box__label">充值金额</p>
        <div class="recharge-box__amount">
          <span>¥</span>
          <el-input-number v-model="rechargeAmount" :min="1" :max="50000" :precision="2" :step="100" controls-position="right" />
        </div>
        <div class="recharge-box__quick">
          <button v-for="amount in quickAmounts" :key="amount" type="button" @click="rechargeAmount = amount">
            {{ amount }} 元
          </button>
        </div>
        <p class="recharge-box__label">支付方式</p>
        <el-radio-group v-model="rechargeChannel" class="recharge-box__channels">
          <el-radio-button value="ALIPAY">支付宝</el-radio-button>
          <el-radio-button value="WECHAT">微信支付</el-radio-button>
        </el-radio-group>
        <p class="recharge-box__tip">
          支持支付宝/微信扫码充值，支付成功后余额实时到账。未配置真实商户参数时自动使用模拟支付，单次限额 1 - 50,000 元。
        </p>
      </div>
      <template #footer>
        <button class="btn btn--ghost btn--sm" type="button" @click="rechargeOpen = false">取消</button>
        <button class="btn btn--primary btn--sm" type="button" :disabled="rechargeSubmitting" @click="submitRecharge">
          {{ rechargeSubmitting ? '正在创建支付单…' : '去充值' }}
        </button>
      </template>
    </el-dialog>

    <el-dialog v-model="withdrawOpen" title="申请提现" width="460px" align-center append-to-body>
      <div class="recharge-box">
        <p class="recharge-box__label">提现金额</p>
        <div class="recharge-box__amount">
          <span>¥</span>
          <el-input-number
            v-model="withdrawAmount"
            :min="1"
            :max="Math.max(1, Number(profile?.balance || 0))"
            :precision="2"
            :step="100"
            controls-position="right"
          />
        </div>
        <div class="recharge-box__quick">
          <button type="button" @click="setWithdrawAmount(100)">100 元</button>
          <button type="button" @click="setWithdrawAmount(500)">500 元</button>
          <button type="button" @click="setWithdrawAmount(1000)">1,000 元</button>
          <button type="button" @click="setWithdrawAmount('all')">全部提现</button>
        </div>
        <p class="withdraw-box__available">可用余额 ¥{{ balanceText }}<template v-if="Number(profile?.frozenBalance || 0) > 0"> · 冻结中 ¥{{ frozenText }}</template></p>

        <p class="recharge-box__label">提现方式</p>
        <el-radio-group v-model="withdrawChannel" class="recharge-box__channels">
          <el-radio-button value="ALIPAY">支付宝</el-radio-button>
          <el-radio-button value="WECHAT">微信零钱</el-radio-button>
        </el-radio-group>

        <template v-if="withdrawChannel === 'ALIPAY'">
          <el-form label-position="top" class="withdraw-form" @submit.prevent>
            <el-form-item label="支付宝账号">
              <el-input v-model="withdrawAccount" placeholder="手机号或邮箱" />
            </el-form-item>
            <el-form-item label="真实姓名（选填）">
              <el-input v-model="withdrawRealName" placeholder="用于大额转账校验" />
            </el-form-item>
          </el-form>
        </template>
        <template v-else>
          <p class="withdraw-box__notice" :class="{ 'is-warning': !profile?.wechatBound }">
            {{
              profile?.wechatBound
                ? '将提现到当前绑定的微信零钱。审核通过后需在微信内确认收款。'
                : '当前账户未绑定微信，请先使用微信登录后再申请微信提现。'
            }}
          </p>
          <el-form v-if="withdrawAmount >= 2000" label-position="top" class="withdraw-form" @submit.prevent>
            <el-form-item label="真实姓名">
              <el-input v-model="withdrawRealName" placeholder="微信实名姓名" />
            </el-form-item>
          </el-form>
        </template>

        <p class="recharge-box__tip">
          提交后资金将冻结；审核通过后自动打款，驳回或失败会退回可用余额。
        </p>
      </div>
      <template #footer>
        <button class="btn btn--ghost btn--sm" type="button" @click="withdrawOpen = false">取消</button>
        <button
          class="btn btn--primary btn--sm"
          type="button"
          :disabled="withdrawSubmitting || (withdrawChannel === 'WECHAT' && !profile?.wechatBound)"
          @click="submitWithdrawal"
        >
          {{ withdrawSubmitting ? '正在提交…' : '提交提现申请' }}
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
.account-page {
  padding: 24px 0 0;
}

.account-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
}

.account-head__title {
  margin-top: 12px;
  font-size: clamp(28px, 3.4vw, 38px);
  font-weight: 600;
}

.account-head__sub {
  margin-top: 8px;
  color: var(--ink-soft);
  font-size: 14px;
}

.asset-grid {
  display: grid;
  grid-template-columns: 1.4fr repeat(3, 1fr);
  gap: 12px;
  margin-top: 20px;
}

.asset-card {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 150px;
  padding: 24px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  background: var(--paper);
  box-shadow: var(--shadow-sm);
}

.asset-card--primary {
  border-color: transparent;
  background: linear-gradient(110deg, #2f88ff 0%, #57aaff 100%);
  color: #ffffff;
}

.asset-card__label {
  color: var(--ink-faint);
  font-size: 11px;
}

.asset-card--primary .asset-card__label {
  color: rgba(255, 255, 255, 0.72);
}

.asset-card--primary .asset-card__value {
  color: #ffffff;
}

.asset-card__value {
  margin-top: auto;
  padding-top: 18px;
  color: var(--ink);
  font-family: var(--font-mono);
  font-size: clamp(30px, 3.4vw, 40px);
  font-weight: 700;
  line-height: 1;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.02em;
}

.asset-card__value--ink {
  color: var(--ink);
}

.asset-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.15);
  font-size: 11px;
}

.asset-card__foot span {
  color: rgba(255, 255, 255, 0.72);
}

.asset-card__foot b {
  color: #ffffff;
  font-family: var(--font-mono);
  font-weight: 500;
}

.asset-card__hint {
  margin-top: auto;
  padding-top: 18px;
  color: var(--ink-faint);
  font-size: 11px;
  line-height: 1.6;
}

.asset-card__ring {
  position: absolute;
  top: -60px;
  right: -40px;
  width: 180px;
  height: 180px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  border-radius: 50%;
}

.account-layout {
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr);
  align-items: start;
  gap: 16px;
  margin-top: 16px;
}

.account-side {
  position: sticky;
  top: 84px;
  display: grid;
  gap: 12px;
}

.profile-mini {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 28px 20px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #f7f8fa;
  text-align: center;
}

.profile-mini__avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 62px;
  height: 62px;
  overflow: hidden;
  border-radius: 50%;
  background: var(--brand);
  color: #fff;
  font-size: 24px;
}

.profile-mini__avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-mini strong {
  font-size: 16px;
}

.profile-mini p {
  color: var(--ink-faint);
  font-size: 10px;
}

.account-nav {
  display: grid;
  gap: 4px;
  padding: 8px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fff;
}

.account-nav button {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 12px;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: var(--ink-soft);
  font-size: 13px;
  text-align: left;
  cursor: pointer;
  transition: color 0.2s ease, background-color 0.2s ease;
}

.account-nav button:hover {
  color: var(--brand);
  background: #f7fbff;
}

.account-nav button.is-active {
  background: var(--brand-soft);
  color: var(--brand);
  font-weight: 600;
  box-shadow: inset 3px 0 0 var(--brand);
}

.side-help {
  padding: 18px;
  border: 1px dashed var(--line-strong);
  border-radius: var(--radius-md);
  font-size: 12px;
}

.side-help p {
  color: var(--ink-faint);
}

.side-help a {
  display: inline-block;
  margin-top: 6px;
  color: var(--emerald);
  font-weight: 600;
}

.account-content {
  min-height: 420px;
  padding: 30px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fff;
  box-shadow: none;
}

.content-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--line);
}

.content-head h2 {
  font-size: 22px;
  font-weight: 600;
}

.content-head p {
  margin-top: 5px;
  color: var(--ink-faint);
  font-size: 12px;
}

.refresh-btn {
  padding: 6px 12px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: transparent;
  color: var(--ink-soft);
  font-size: 11px;
  cursor: pointer;
}

.refresh-btn:hover {
  color: var(--emerald);
  border-color: var(--emerald);
}

.status-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 20px 0;
}

.chip {
  padding: 4px 12px;
  border: 1px solid transparent;
  border-radius: 2px;
  background: transparent;
  color: var(--ink-soft);
  font-size: 12px;
  cursor: pointer;
}

.chip:hover {
  background: var(--paper-alt);
}

.chip.is-active {
  border-color: #cfe4ff;
  background: var(--brand-soft);
  color: var(--brand);
  font-weight: 500;
}

.order-list {
  display: grid;
  gap: 14px;
}

.order-skeleton {
  height: 210px;
}

.order-card {
  padding: 22px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fbfcfd;
  transition: border-color 0.2s ease, background-color 0.2s ease;
}

.order-card:hover {
  border-color: rgba(47, 136, 255, 0.24);
  background: #fff;
}

.order-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.order-card__product {
  display: flex;
  align-items: center;
  gap: 11px;
}

.order-card__product div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.order-card__product strong {
  font-size: 14px;
}

.order-card__product span {
  color: var(--ink-faint);
  font-size: 11px;
}

.status {
  padding: 2px 8px;
  border-radius: 2px;
  font-size: 12px;
  font-weight: 400;
}

.status--pending {
  background: #fff7e8;
  color: #f59a23;
}

.status--paid {
  background: var(--brand-soft);
  color: var(--brand);
}

.status--earning {
  background: #e8f8f1;
  color: var(--green);
}

.status--completed {
  background: #f5f6f8;
  color: var(--ink-soft);
}

.status--cancelled {
  background: var(--red-soft);
  color: var(--red);
}

.order-card__numbers {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 18px;
  padding: 14px 16px;
  border-radius: 2px;
  background: #fff;
  border: 1px solid #f0f2f5;
}

.order-card__numbers > div {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.order-card__numbers span {
  color: var(--ink-faint);
  font-size: 10px;
}

.order-card__numbers strong {
  font-family: var(--font-mono);
  font-size: 20px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.order-card__numbers > div:nth-child(3) strong {
  color: var(--red);
}

.order-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 22px;
  margin-top: 14px;
  color: var(--ink-faint);
  font-size: 10px;
}

.order-card__meta b {
  color: var(--ink-soft);
  font-family: var(--font-mono);
  font-weight: 500;
}

.order-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}

.empty-state {
  padding: 56px 20px;
  text-align: center;
}

.empty-state__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: var(--brand-soft);
  color: var(--brand);
}

.empty-state h3 {
  margin-top: 16px;
  font-size: 18px;
  font-weight: 600;
}

.empty-state p {
  margin: 6px 0 18px;
  color: var(--ink-soft);
  font-size: 12px;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 28px;
}

.profile-panel,
.security-panel {
  margin-top: 24px;
}

.profile-avatar {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
  border-radius: 2px;
  background: #f4f8ff;
}

.profile-avatar__circle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 58px;
  height: 58px;
  overflow: hidden;
  border-radius: 50%;
  background: var(--brand);
  color: #fff;
  font-size: 22px;
}

.profile-avatar__circle img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.profile-avatar strong {
  font-size: 15px;
}

.profile-avatar p {
  margin-top: 3px;
  color: var(--ink-faint);
  font-size: 11px;
}

.profile-form {
  max-width: 520px;
  margin-top: 24px;
}

.panel-actions {
  margin-top: 8px;
}

.security-panel h3 {
  margin-bottom: 18px;
  font-size: 18px;
  font-weight: 600;
}

.security-form {
  max-width: 460px;
}

.security-notes {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 28px;
}

.security-note {
  padding: 18px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #f7f9fc;
}

.security-note strong {
  font-size: 12px;
}

.security-note p {
  margin-top: 6px;
  color: var(--ink-faint);
  font-size: 11px;
  line-height: 1.7;
}

.wallet-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: auto;
  padding-top: 16px;
}

.wallet-card__foot .asset-card__hint {
  margin-top: 0;
  padding-top: 0;
}

.wallet-card__btn {
  flex: none;
  height: 28px;
  padding: 0 12px;
  border: 1px solid var(--brand);
  border-radius: 2px;
  background: #fff;
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
}

.wallet-card__btn:hover {
  background: var(--brand-soft);
}

.recharge-box__label {
  color: var(--ink-soft);
  font-size: 12px;
  font-weight: 600;
}

.recharge-box__amount {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
  padding: 14px 16px;
  border: 1px solid #d9e7fa;
  border-radius: 2px;
  background: #f7fbff;
}

.recharge-box__amount > span {
  color: var(--ink-soft);
  font-size: 20px;
}

.recharge-box__amount :deep(.el-input-number) {
  width: 100%;
}

.recharge-box__amount :deep(.el-input__wrapper) {
  background: #fff;
  box-shadow: 0 0 0 1px #d9e7fa inset;
}

.recharge-box__quick {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.recharge-box__quick button {
  padding: 4px 12px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fff;
  color: var(--ink-soft);
  font-size: 12px;
  cursor: pointer;
}

.recharge-box__quick button:hover {
  border-color: var(--brand);
  color: var(--brand);
}

.recharge-box__tip {
  margin-top: 16px;
  color: var(--ink-faint);
  font-size: 11px;
  line-height: 1.7;
}

.recharge-list {
  display: grid;
  gap: 10px;
  margin-top: 20px;
}

.recharge-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 18px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fbfcfd;
}

.recharge-item__main {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.recharge-item__main strong {
  color: var(--ink);
  font-family: var(--font-mono);
  font-size: 20px;
  font-weight: 600;
}

.recharge-item__main span {
  color: var(--ink-faint);
  font-family: var(--font-mono);
  font-size: 11px;
}

.recharge-item__meta {
  display: flex;
  align-items: center;
  gap: 14px;
}

.recharge-item__meta time {
  color: var(--ink-faint);
  font-size: 11px;
}

@media (max-width: 1040px) {
  .asset-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .account-layout {
    grid-template-columns: 1fr;
  }

  .account-side {
    position: static;
  }

  .profile-mini {
    flex-direction: row;
    justify-content: flex-start;
    text-align: left;
  }

  .account-nav {
    grid-template-columns: repeat(3, 1fr);
  }

  .side-help {
    display: none;
  }

  .security-notes {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 680px) {
  .account-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .asset-grid {
    grid-template-columns: 1fr;
  }

  .account-content {
    padding: 20px;
  }

  .order-card__numbers {
    grid-template-columns: 1fr 1fr;
  }

  .account-nav {
    grid-template-columns: 1fr;
  }
}

.wallet-card__actions {
  display: flex;
  gap: 8px;
}

.wallet-card__btn--ghost {
  border-color: var(--line);
  color: var(--ink-soft);
}

.wallet-card__btn--ghost:hover {
  background: #f5f7fa;
}

.content-head__actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.recharge-box__channels {
  margin-top: 10px;
}

.withdraw-box__available {
  margin-top: 8px;
  color: var(--ink-faint);
  font-size: 11px;
}

.withdraw-box__notice {
  margin-top: 14px;
  padding: 12px 14px;
  border: 1px solid #d9e7fa;
  border-radius: 2px;
  background: #f7fbff;
  color: var(--ink-soft);
  font-size: 12px;
  line-height: 1.7;
}

.withdraw-box__notice.is-warning {
  border-color: #f3d9c4;
  background: #fff8f0;
  color: #9a5b18;
}

.withdraw-form {
  margin-top: 14px;
}

.withdrawal-list {
  display: grid;
  gap: 12px;
}

.withdrawal-item {
  padding: 18px 20px;
  border: 1px solid var(--line);
  border-radius: 2px;
  background: #fff;
}

.withdrawal-item__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.withdrawal-item__title {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.withdrawal-item__title strong {
  font-family: var(--font-mono);
  font-size: 22px;
}

.withdrawal-item__title span {
  color: var(--ink-faint);
  font-size: 11px;
}

.withdrawal-item__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 12px;
  color: var(--ink-faint);
  font-size: 11px;
}

.withdrawal-tip,
.withdrawal-reason {
  margin-top: 10px;
  padding: 10px 12px;
  border-radius: 2px;
  background: #f7f9fc;
  color: var(--ink-soft);
  font-size: 12px;
  line-height: 1.7;
}

.withdrawal-tip {
  border-left: 2px solid var(--gold);
}

.withdrawal-reason {
  border-left: 2px solid var(--rose);
}

.withdrawal-item__actions {
  display: flex;
  gap: 8px;
  margin-top: 12px;
}
</style>
