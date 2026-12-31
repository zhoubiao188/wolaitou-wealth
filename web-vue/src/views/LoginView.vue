<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElDialog, ElInput, ElMessage } from 'element-plus'
import { authApi } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'
import type { AuthProviders } from '@/types'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

type AuthMode = 'login' | 'sms' | 'register'

const mode = ref<AuthMode>(
  route.query.mode === 'register' ? 'register' : route.query.mode === 'sms' ? 'sms' : 'login'
)
const submitting = ref(false)

const loginForm = ref({ username: '', password: '' })
const smsLoginForm = ref({ phone: '', code: '' })
const registerForm = ref({ phone: '', code: '', password: '', confirmPassword: '' })

const sendingCode = ref(false)
const countdown = ref(0)
const codeHint = ref('')
let countdownTimer: number | undefined

const smsSending = ref(false)
const smsCountdown = ref(0)
const smsCodeHint = ref('')
let smsTimer: number | undefined

const providers = ref<AuthProviders | null>(null)
const wechatLoading = ref(false)
const ticketProcessing = ref(false)

const resetOpen = ref(false)
const resetForm = ref({ phone: '', code: '', newPassword: '', confirmPassword: '' })
const resetSending = ref(false)
const resetCountdown = ref(0)
const resetSubmitting = ref(false)
let resetTimer: number | undefined

const title = computed(() => {
  if (mode.value === 'sms') return '验证码登录'
  if (mode.value === 'register') return '注册我来投理财'
  return '登录我来投理财'
})

const subtitle = computed(() => {
  if (mode.value === 'sms') return '使用注册手机号和短信验证码快速登录'
  if (mode.value === 'register') return '使用手机号验证码注册，自动创建账户'
  return '登录后查看资产、订单与收益信息'
})

function redirectAfterAuth() {
  const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/account'
  router.replace(redirect)
}

async function handleLogin() {
  if (submitting.value) return
  if (!loginForm.value.username.trim()) {
    ElMessage.warning('请输入用户名或手机号')
    return
  }
  if (!loginForm.value.password) {
    ElMessage.warning('请输入密码')
    return
  }
  submitting.value = true
  try {
    await auth.login({ username: loginForm.value.username.trim(), password: loginForm.value.password })
    ElMessage.success('登录成功')
    redirectAfterAuth()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '登录失败')
  } finally {
    submitting.value = false
  }
}

async function handleSmsLogin() {
  if (submitting.value) return
  if (!/^1[3-9]\d{9}$/.test(smsLoginForm.value.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  if (!/^\d{6}$/.test(smsLoginForm.value.code)) {
    ElMessage.warning('请输入 6 位短信验证码')
    return
  }
  submitting.value = true
  try {
    const response = await authApi.loginBySms({
      phone: smsLoginForm.value.phone,
      code: smsLoginForm.value.code
    })
    auth.setSession(response)
    ElMessage.success('登录成功')
    redirectAfterAuth()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '登录失败')
  } finally {
    submitting.value = false
  }
}

async function sendLoginSmsCode() {
  if (smsSending.value || smsCountdown.value > 0) return
  if (!/^1[3-9]\d{9}$/.test(smsLoginForm.value.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  smsSending.value = true
  try {
    const result = await authApi.smsCode(smsLoginForm.value.phone)
    smsCodeHint.value = result.debugCode ? `演示验证码：${result.debugCode}` : '验证码已发送，请注意查收'
    ElMessage.success(smsCodeHint.value)
    smsCountdown.value = 60
    smsTimer = window.setInterval(() => {
      smsCountdown.value -= 1
      if (smsCountdown.value <= 0 && smsTimer !== undefined) {
        window.clearInterval(smsTimer)
        smsTimer = undefined
      }
    }, 1000)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '验证码发送失败')
  } finally {
    smsSending.value = false
  }
}

async function sendCode() {
  if (sendingCode.value || countdown.value > 0) return
  if (!/^1[3-9]\d{9}$/.test(registerForm.value.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  sendingCode.value = true
  try {
    const result = await authApi.smsCode(registerForm.value.phone)
    codeHint.value = result.debugCode ? `演示验证码：${result.debugCode}` : '验证码已发送，请注意查收'
    ElMessage.success(codeHint.value)
    countdown.value = 60
    countdownTimer = window.setInterval(() => {
      countdown.value -= 1
      if (countdown.value <= 0 && countdownTimer !== undefined) {
        window.clearInterval(countdownTimer)
        countdownTimer = undefined
      }
    }, 1000)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '验证码发送失败')
  } finally {
    sendingCode.value = false
  }
}

async function handleRegister() {
  if (submitting.value) return
  const form = registerForm.value
  if (!/^1[3-9]\d{9}$/.test(form.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  if (!/^\d{6}$/.test(form.code)) {
    ElMessage.warning('请输入 6 位短信验证码')
    return
  }
  if (form.password.length < 6) {
    ElMessage.warning('密码至少 6 位')
    return
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  submitting.value = true
  try {
    const response = await authApi.registerByPhone({
      phone: form.phone,
      code: form.code,
      password: form.password
    })
    auth.setSession(response)
    ElMessage.success('注册成功，欢迎加入我来投理财')
    redirectAfterAuth()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '注册失败')
  } finally {
    submitting.value = false
  }
}

async function handleWechatLogin() {
  if (wechatLoading.value || ticketProcessing.value) return
  wechatLoading.value = true
  try {
    const response = await authApi.wechatAuthorizeUrl()
    window.location.href = response.url
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '微信登录暂不可用')
    wechatLoading.value = false
  }
}

function fillDemo(kind: 'demo' | 'admin') {
  mode.value = 'login'
  loginForm.value =
    kind === 'demo'
      ? { username: 'demo', password: 'user123' }
      : { username: 'admin', password: 'admin123' }
}

async function sendResetCode() {
  if (resetSending.value || resetCountdown.value > 0) return
  if (!/^1[3-9]\d{9}$/.test(resetForm.value.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  resetSending.value = true
  try {
    const result = await authApi.smsCode(resetForm.value.phone)
    if (result.debugCode) ElMessage.success(`演示验证码：${result.debugCode}`)
    else ElMessage.success('验证码已发送')
    resetCountdown.value = 60
    resetTimer = window.setInterval(() => {
      resetCountdown.value -= 1
      if (resetCountdown.value <= 0 && resetTimer !== undefined) {
        window.clearInterval(resetTimer)
        resetTimer = undefined
      }
    }, 1000)
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '验证码发送失败')
  } finally {
    resetSending.value = false
  }
}

async function handleReset() {
  const form = resetForm.value
  if (!/^1[3-9]\d{9}$/.test(form.phone)) {
    ElMessage.warning('请输入正确的手机号')
    return
  }
  if (!/^\d{6}$/.test(form.code)) {
    ElMessage.warning('请输入 6 位验证码')
    return
  }
  if (form.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (form.newPassword !== form.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  resetSubmitting.value = true
  try {
    await authApi.resetPassword({ phone: form.phone, code: form.code, newPassword: form.newPassword })
    ElMessage.success('密码已重置，请使用新密码登录')
    resetOpen.value = false
    loginForm.value.username = form.phone
    mode.value = 'login'
    resetForm.value = { phone: '', code: '', newPassword: '', confirmPassword: '' }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '密码重置失败')
  } finally {
    resetSubmitting.value = false
  }
}

onMounted(async () => {
  const wechatError = route.query.wechatError
  if (typeof wechatError === 'string' && wechatError) {
    ElMessage.error(wechatError)
    router.replace({ name: 'login' })
  }
  const ticket = route.query.wechatTicket
  if (typeof ticket === 'string' && ticket) {
    ticketProcessing.value = true
    try {
      const response = await authApi.wechatExchange(ticket)
      auth.setSession(response)
      ElMessage.success('微信登录成功')
      router.replace('/account')
      return
    } catch (error) {
      ElMessage.error(error instanceof Error ? error.message : '微信登录失败')
      router.replace({ name: 'login' })
    } finally {
      ticketProcessing.value = false
    }
  }
  try {
    providers.value = await authApi.providers()
  } catch {
    providers.value = null
  }
})

onBeforeUnmount(() => {
  if (countdownTimer !== undefined) window.clearInterval(countdownTimer)
  if (smsTimer !== undefined) window.clearInterval(smsTimer)
  if (resetTimer !== undefined) window.clearInterval(resetTimer)
})
</script>

<template>
  <div class="auth-page">
    <router-link to="/" class="auth-back">
      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M15 6l-6 6 6 6" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
      返回首页
    </router-link>

    <div class="auth-container">
      <div class="auth-copy">
        <div class="auth-brand">
          <svg viewBox="0 0 40 40" aria-hidden="true">
            <defs>
              <linearGradient id="authBrandGradient" x1="0" y1="0" x2="1" y2="1">
                <stop stop-color="#8cc9ff" />
                <stop offset="1" stop-color="#2f88ff" />
              </linearGradient>
            </defs>
            <circle cx="20" cy="20" r="19" fill="url(#authBrandGradient)" />
            <path d="M20 8c4.4 5.9 8 10.2 8 14.4A8 8 0 1 1 12 22.4C12 18.2 15.6 13.9 20 8z" fill="#fff" />
          </svg>
          <span>我来投理财</span>
        </div>

        <h1 class="auth-title">做有<span>温度</span>的金融服务</h1>
        <p class="auth-desc">
          精选银行理财产品，透明呈现期限、收益与风险。
          从第一笔 1,000 元开始，建立属于自己的资产节奏。
        </p>
        <div class="auth-points">
          <span>精选产品</span>
          <span>信息透明</span>
          <span>全程可追踪</span>
        </div>
      </div>

      <section class="auth-card">
        <div class="auth-card__brand">
          <svg viewBox="0 0 40 40" aria-hidden="true">
            <defs>
              <linearGradient id="cardBrandGradient" x1="0" y1="0" x2="1" y2="1">
                <stop stop-color="#66b8ff" />
                <stop offset="1" stop-color="#2f88ff" />
              </linearGradient>
            </defs>
            <circle cx="20" cy="20" r="19" fill="url(#cardBrandGradient)" />
            <path d="M20 8c4.4 5.9 8 10.2 8 14.4A8 8 0 1 1 12 22.4C12 18.2 15.6 13.9 20 8z" fill="#fff" />
          </svg>
          <span>我来投理财</span>
        </div>

        <div class="auth-card__head">
          <div class="auth-tabs" role="tablist">
            <button
              type="button"
              role="tab"
              :aria-selected="mode === 'login'"
              :class="{ 'is-active': mode === 'login' }"
              @click="mode = 'login'"
            >
              密码登录
            </button>
            <button
              type="button"
              role="tab"
              :aria-selected="mode === 'sms'"
              :class="{ 'is-active': mode === 'sms' }"
              @click="mode = 'sms'"
            >
              验证码登录
            </button>
            <button
              type="button"
              role="tab"
              :aria-selected="mode === 'register'"
              :class="{ 'is-active': mode === 'register' }"
              @click="mode = 'register'"
            >
              注册
            </button>
          </div>
          <h2>{{ title }}</h2>
          <p>{{ subtitle }}</p>
        </div>

        <form v-if="mode === 'login'" class="auth-form" @submit.prevent="handleLogin">
          <label class="field">
            <span>用户名 / 手机号</span>
            <el-input v-model="loginForm.username" size="large" placeholder="请输入用户名或手机号" autocomplete="username" />
          </label>
          <label class="field">
            <span>密码</span>
            <el-input
              v-model="loginForm.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入登录密码"
              autocomplete="current-password"
            />
          </label>

          <div class="field-row">
            <span class="auth-hint">登录即表示同意《用户协议》与《隐私政策》</span>
            <button type="button" class="text-link" @click="resetOpen = true">忘记密码？</button>
          </div>

          <button class="btn btn--red btn--block auth-submit" type="submit" :disabled="submitting">
            {{ submitting ? '正在登录…' : '登录' }}
          </button>

          <div class="demo-box">
            <span>演示账户</span>
            <button type="button" @click="fillDemo('demo')">demo / user123</button>
            <button type="button" @click="fillDemo('admin')">admin / admin123</button>
          </div>
        </form>

        <form v-else-if="mode === 'sms'" class="auth-form" @submit.prevent="handleSmsLogin">
          <label class="field">
            <span>注册手机号</span>
            <el-input v-model="smsLoginForm.phone" size="large" maxlength="11" placeholder="请输入注册手机号" autocomplete="tel" />
          </label>
          <label class="field">
            <span>短信验证码</span>
            <div class="code-row">
              <el-input v-model="smsLoginForm.code" size="large" maxlength="6" placeholder="6 位验证码" />
              <button class="code-btn" type="button" :disabled="smsSending || smsCountdown > 0" @click="sendLoginSmsCode">
                {{ smsCountdown > 0 ? `${smsCountdown}s 后重发` : smsSending ? '发送中…' : '获取验证码' }}
              </button>
            </div>
            <small v-if="smsCodeHint" class="field-hint">{{ smsCodeHint }}</small>
          </label>

          <button class="btn btn--red btn--block auth-submit" type="submit" :disabled="submitting">
            {{ submitting ? '正在登录…' : '验证码登录' }}
          </button>
          <button class="register-link" type="button" @click="mode = 'register'">未注册手机号？立即注册</button>
        </form>

        <form v-else class="auth-form" @submit.prevent="handleRegister">
          <label class="field">
            <span>手机号</span>
            <el-input v-model="registerForm.phone" size="large" maxlength="11" placeholder="用于接收验证码与登录" autocomplete="tel" />
          </label>
          <label class="field">
            <span>短信验证码</span>
            <div class="code-row">
              <el-input v-model="registerForm.code" size="large" maxlength="6" placeholder="6 位验证码" />
              <button class="code-btn" type="button" :disabled="sendingCode || countdown > 0" @click="sendCode">
                {{ countdown > 0 ? `${countdown}s 后重发` : sendingCode ? '发送中…' : '获取验证码' }}
              </button>
            </div>
            <small v-if="codeHint" class="field-hint">{{ codeHint }}</small>
          </label>
          <label class="field">
            <span>设置密码</span>
            <el-input
              v-model="registerForm.password"
              size="large"
              type="password"
              show-password
              placeholder="至少 6 位"
              autocomplete="new-password"
            />
          </label>
          <label class="field">
            <span>确认密码</span>
            <el-input
              v-model="registerForm.confirmPassword"
              size="large"
              type="password"
              show-password
              placeholder="再次输入密码"
              autocomplete="new-password"
            />
          </label>

          <button class="btn btn--red btn--block auth-submit" type="submit" :disabled="submitting">
            {{ submitting ? '正在注册…' : '注册并登录' }}
          </button>
          <button class="register-link" type="button" @click="mode = 'login'">已有账号？返回登录</button>
        </form>

        <template v-if="providers?.wechatLogin">
          <div class="auth-divider"><span>其他登录方式</span></div>
          <button class="wechat-btn" type="button" :disabled="wechatLoading || ticketProcessing" @click="handleWechatLogin">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="M9.2 4C5.8 4 3 6.3 3 9.1c0 1.6.9 3 2.2 3.9l-.5 1.7 1.9-1c.4.1.9.2 1.4.2h.4c.1-3 2.8-5.4 6.1-5.4.2 0 .3 0 .5.01C14.5 5.9 12.1 4 9.2 4zm-2.1 3.1c-.4 0-.7-.3-.7-.7 0-.4.3-.7.7-.7.4 0 .7.3.7.7 0 .4-.3.7-.7.7zm4.4 0c-.4 0-.7-.3-.7-.7 0-.4.3-.7.7-.7.4 0 .7.3.7.7 0 .4-.3.7-.7.7z" />
              <path d="M21 13.7c0-2.4-2.3-4.3-5-4.3s-5 1.9-5 4.3 2.3 4.3 5 4.3c.5 0 1-.1 1.4-.2l1.6.8-.4-1.4c1.4-.8 2.4-2 2.4-3.5zm-6.7-1.1c-.3 0-.6-.2-.6-.6 0-.3.2-.6.6-.6.3 0 .6.2.6.6 0 .3-.2.6-.6.6zm3.5 0c-.3 0-.6-.2-.6-.6 0-.3.2-.6.6-.6.3 0 .6.2.6.6 0 .3-.2.6-.6.6z" />
            </svg>
            {{ wechatLoading || ticketProcessing ? '正在跳转微信…' : '微信扫码登录' }}
          </button>
        </template>

        <p class="auth-foot">
          本平台为技术演示项目，产品与支付为模拟或沙箱数据，不构成投资建议。
          <span v-if="providers?.smsProvider === 'MOCK'"> 当前短信为演示验证码。</span>
        </p>
      </section>
    </div>

    <el-dialog v-model="resetOpen" title="重置登录密码" width="400px" align-center append-to-body>
      <div class="reset-form">
        <label class="field">
          <span>注册手机号</span>
          <el-input v-model="resetForm.phone" size="large" placeholder="请输入注册手机号" />
        </label>
        <label class="field">
          <span>短信验证码</span>
          <div class="code-row">
            <el-input v-model="resetForm.code" size="large" maxlength="6" placeholder="6 位验证码" />
            <button class="code-btn" type="button" :disabled="resetSending || resetCountdown > 0" @click="sendResetCode">
              {{ resetCountdown > 0 ? `${resetCountdown}s 后重发` : '获取验证码' }}
            </button>
          </div>
        </label>
        <label class="field">
          <span>新密码</span>
          <el-input v-model="resetForm.newPassword" size="large" type="password" show-password placeholder="至少 6 位" />
        </label>
        <label class="field">
          <span>确认新密码</span>
          <el-input v-model="resetForm.confirmPassword" size="large" type="password" show-password placeholder="再次输入新密码" />
        </label>
      </div>
      <template #footer>
        <button class="btn btn--ghost btn--sm" type="button" @click="resetOpen = false">取消</button>
        <button class="btn btn--red btn--sm" type="button" :disabled="resetSubmitting" @click="handleReset">
          {{ resetSubmitting ? '提交中…' : '确认重置' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.auth-page {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  min-height: 100vh;
  padding: 48px 32px;
  background:
    linear-gradient(100deg, rgba(7, 38, 82, 0.92) 0%, rgba(15, 72, 146, 0.72) 45%, rgba(20, 82, 158, 0.32) 100%),
    url('/images/auth-card.jpg') center / cover no-repeat;
}

.auth-back {
  position: absolute;
  top: 26px;
  left: 32px;
  z-index: 5;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: rgba(255, 255, 255, 0.82);
  font-size: 13px;
}

.auth-back:hover {
  color: #fff;
}

.auth-container {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 420px;
  align-items: center;
  gap: 72px;
  width: min(1100px, 100%);
}

.auth-copy {
  color: #fff;
}

.auth-brand {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.02em;
}

.auth-brand svg {
  width: 36px;
  height: 36px;
}

.auth-title {
  margin-top: 78px;
  color: #fff;
  font-size: clamp(40px, 4.4vw, 54px);
  font-weight: 500;
  line-height: 1.3;
  letter-spacing: 0.01em;
  text-shadow: 0 2px 16px rgba(0, 24, 56, 0.18);
}

.auth-title span {
  color: #ff6d72;
  padding: 0 2px;
}

.auth-desc {
  max-width: 440px;
  margin-top: 22px;
  color: rgba(255, 255, 255, 0.78);
  font-size: 14px;
  line-height: 1.95;
}

.auth-points {
  display: flex;
  gap: 26px;
  margin-top: 52px;
  color: rgba(255, 255, 255, 0.72);
  font-size: 12px;
}

.auth-points span {
  position: relative;
  padding-left: 13px;
}

.auth-points span::before {
  position: absolute;
  top: 50%;
  left: 0;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.75);
  content: '';
  transform: translateY(-50%);
}

.auth-card {
  padding: 28px 34px 22px;
  border-radius: 2px;
  background: #fff;
  box-shadow: 0 20px 50px rgba(0, 26, 61, 0.24);
}

.auth-card__brand {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 16px;
  color: var(--ink);
  font-size: 17px;
  font-weight: 600;
}

.auth-card__brand svg {
  width: 28px;
  height: 28px;
}

.auth-card__head {
  border-bottom: 1px solid var(--line);
}

.auth-tabs {
  display: flex;
  gap: 22px;
}

.auth-tabs button {
  position: relative;
  padding: 0 0 12px;
  border: 0;
  background: transparent;
  color: var(--ink-soft);
  font-size: 14px;
  cursor: pointer;
}

.auth-tabs button.is-active {
  color: var(--ink);
  font-weight: 600;
}

.auth-tabs button.is-active::after {
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100%;
  height: 2px;
  background: var(--brand);
  content: '';
}

.auth-card__head h2 {
  margin-top: 18px;
  font-size: 22px;
  font-weight: 600;
}

.auth-card__head > p {
  margin-top: 5px;
  padding-bottom: 16px;
  color: var(--ink-faint);
  font-size: 12px;
}

.auth-form {
  display: grid;
  gap: 13px;
  margin-top: 16px;
}

.field {
  display: grid;
  gap: 6px;
}

.field > span {
  color: var(--ink-soft);
  font-size: 12px;
}

.auth-form :deep(.el-input__wrapper) {
  min-height: 42px;
  border-radius: 2px;
  background: #f4f8ff;
  box-shadow: 0 0 0 1px #d9e7fa inset;
}

.auth-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px var(--brand) inset;
}

.field-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.auth-hint {
  color: var(--ink-faint);
  font-size: 10px;
}

.text-link {
  padding: 0;
  border: 0;
  background: none;
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
}

.text-link:hover {
  text-decoration: underline;
}

.auth-submit {
  height: 44px;
  margin-top: 2px;
  font-size: 15px;
}

.demo-box {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding: 10px 12px;
  border: 1px solid #d9e7fa;
  background: #f7fbff;
  color: var(--ink-faint);
  font-size: 11px;
}

.demo-box button {
  padding: 2px 6px;
  border: 1px solid #d9e7fa;
  border-radius: 2px;
  background: #fff;
  color: var(--brand-deep);
  font-family: var(--font-mono);
  font-size: 10px;
  cursor: pointer;
}

.demo-box button:hover {
  border-color: var(--brand);
}

.register-link {
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--brand);
  font-size: 12px;
  text-align: center;
  cursor: pointer;
}

.code-row {
  display: flex;
  gap: 8px;
}

.code-row :deep(.el-input__wrapper) {
  min-height: 42px;
}

.code-btn {
  flex: none;
  min-width: 108px;
  border: 1px solid #d9e7fa;
  border-radius: 2px;
  background: #f4f8ff;
  color: var(--brand);
  font-size: 12px;
  cursor: pointer;
}

.code-btn:disabled {
  color: var(--ink-faint);
  cursor: not-allowed;
}

.field-hint {
  color: var(--red);
  font-size: 11px;
}

.auth-divider {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 18px 0 12px;
  color: var(--ink-faint);
  font-size: 11px;
}

.auth-divider::before,
.auth-divider::after {
  flex: 1;
  height: 1px;
  background: var(--line);
  content: '';
}

.wechat-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  width: 100%;
  height: 40px;
  border: 1px solid #07c160;
  border-radius: 2px;
  background: #fff;
  color: #07a954;
  font-size: 13px;
  cursor: pointer;
  transition: background-color 0.2s ease;
}

.wechat-btn:hover {
  background: #f0fff7;
}

.wechat-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.auth-foot {
  margin-top: 16px;
  color: var(--ink-faint);
  font-size: 10px;
  line-height: 1.7;
  text-align: center;
}

.reset-form {
  display: grid;
  gap: 14px;
}

@media (max-width: 900px) {
  .auth-page {
    padding: 56px 20px 28px;
    background:
      linear-gradient(120deg, rgba(7, 38, 82, 0.9), rgba(15, 72, 146, 0.66)),
      url('/images/auth-card.jpg') center / cover no-repeat;
  }

  .auth-container {
    grid-template-columns: 1fr;
    width: min(440px, 100%);
    gap: 0;
  }

  .auth-copy {
    display: none;
  }

  .auth-card {
    padding: 24px 22px 20px;
  }

  .auth-back {
    top: 18px;
    left: 18px;
  }

  .auth-tabs {
    gap: 16px;
  }

  .auth-tabs button {
    font-size: 13px;
  }
}
</style>
