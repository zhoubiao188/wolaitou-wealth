<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const mobileOpen = ref(false)

const navItems = [
  { label: '首页', to: '/', match: () => route.path === '/' },
  { label: '买入理财', to: '/products', match: () => route.path.startsWith('/products') },
  {
    label: '待支付订单',
    to: '/account?tab=orders&status=PENDING_PAYMENT',
    match: () => route.path === '/account' && route.query.status === 'PENDING_PAYMENT'
  },
  { label: '帮助中心', to: '/help', match: () => route.path.startsWith('/help') },
  {
    label: '我的账户',
    to: '/account',
    match: () => route.path === '/account' && route.query.status !== 'PENDING_PAYMENT'
  }
]

const currentNav = computed(() => navItems.find((item) => item.match()))

watch(
  () => route.fullPath,
  () => {
    mobileOpen.value = false
  }
)

function logout() {
  auth.logout()
  ElMessage.success('已安全退出')
  router.push('/')
}
</script>

<template>
  <header class="site-header">
    <div class="container site-header__inner">
      <router-link to="/" class="brand" aria-label="我来投理财首页">
        <svg class="brand__logo" viewBox="0 0 40 40" aria-hidden="true">
          <defs>
            <linearGradient id="brandGradient" x1="0" y1="0" x2="1" y2="1">
              <stop stop-color="#66b8ff" />
              <stop offset="1" stop-color="#2f88ff" />
            </linearGradient>
          </defs>
          <circle cx="20" cy="20" r="19" fill="url(#brandGradient)" />
          <path
            d="M20 8c4.4 5.9 8 10.2 8 14.4A8 8 0 1 1 12 22.4C12 18.2 15.6 13.9 20 8z"
            fill="#ffffff"
          />
          <path
            d="M16.4 22.4c0 2.1 1.6 3.7 3.7 4"
            fill="none"
            stroke="#cfe7ff"
            stroke-width="1.6"
            stroke-linecap="round"
          />
        </svg>
        <span class="brand__name">我来投理财</span>
      </router-link>

      <nav class="site-nav" aria-label="主导航">
        <router-link
          v-for="item in navItems"
          :key="item.label"
          :to="item.to"
          class="site-nav__link"
          :class="{ 'is-active': item === currentNav }"
        >
          {{ item.label }}
        </router-link>
      </nav>

      <div class="site-header__actions">
        <template v-if="auth.isLoggedIn">
          <router-link to="/account" class="user-name">{{ auth.displayName }}</router-link>
          <button class="btn btn--ghost btn--sm" type="button" @click="logout">注销</button>
        </template>
        <router-link v-else to="/login" class="btn btn--primary btn--sm login-btn">登录</router-link>

        <button
          class="menu-btn"
          type="button"
          :aria-expanded="mobileOpen"
          aria-label="打开导航"
          @click="mobileOpen = !mobileOpen"
        >
          <svg v-if="!mobileOpen" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M4 7h16M4 12h16M4 17h16" stroke-linecap="round" />
          </svg>
          <svg v-else width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M6 6l12 12M18 6L6 18" stroke-linecap="round" />
          </svg>
        </button>
      </div>
    </div>

    <transition name="mobile-panel">
      <div v-if="mobileOpen" class="mobile-panel">
        <div class="container">
          <router-link
            v-for="item in navItems"
            :key="item.label"
            :to="item.to"
            class="mobile-panel__link"
            :class="{ 'is-active': item === currentNav }"
          >
            {{ item.label }}
          </router-link>
          <div class="mobile-panel__actions">
            <template v-if="auth.isLoggedIn">
              <button class="btn btn--ghost btn--block" type="button" @click="logout">注销登录</button>
            </template>
            <router-link v-else to="/login" class="btn btn--primary btn--block">登录 / 注册</router-link>
          </div>
        </div>
      </div>
    </transition>
  </header>
</template>

<style scoped>
.site-header {
  position: sticky;
  top: 0;
  z-index: 60;
  background: #fff;
  box-shadow: 0 1px 0 var(--line);
}

.site-header__inner {
  display: flex;
  align-items: center;
  gap: 40px;
  height: 64px;
}

.brand {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  flex: none;
}

.brand__logo {
  width: 34px;
  height: 34px;
}

.brand__name {
  color: var(--ink);
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.02em;
}

.site-nav {
  display: flex;
  align-items: center;
  gap: 36px;
  margin-left: 24px;
}

.site-nav__link {
  position: relative;
  padding: 20px 0;
  color: var(--ink);
  font-size: 15px;
  line-height: 24px;
  transition: color 0.2s ease;
}

.site-nav__link:hover,
.site-nav__link.is-active {
  color: var(--brand);
}

.site-nav__link.is-active::after {
  position: absolute;
  right: 0;
  bottom: 10px;
  left: 0;
  height: 2px;
  border-radius: 1px;
  background: var(--brand);
  content: '';
}

.site-header__actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-left: auto;
}

.user-name {
  max-width: 100px;
  overflow: hidden;
  color: var(--ink-soft);
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.login-btn {
  min-width: 76px;
}

.menu-btn {
  display: none;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border: 1px solid var(--line);
  border-radius: 3px;
  background: #fff;
  color: var(--ink-soft);
  cursor: pointer;
}

.mobile-panel {
  display: none;
  padding: 4px 0 20px;
  border-top: 1px solid var(--line);
  background: #fff;
}

.mobile-panel__link {
  display: block;
  padding: 14px 2px;
  border-bottom: 1px solid var(--line);
  color: var(--ink);
  font-size: 14px;
}

.mobile-panel__link.is-active {
  color: var(--brand);
}

.mobile-panel__actions {
  margin-top: 18px;
}

.mobile-panel-enter-active,
.mobile-panel-leave-active {
  transition: opacity 0.2s ease;
}

.mobile-panel-enter-from,
.mobile-panel-leave-to {
  opacity: 0;
}

@media (max-width: 900px) {
  .site-header__inner {
    gap: 16px;
    height: 58px;
  }

  .site-nav,
  .user-name,
  .site-header__actions > .btn:first-child {
    display: none;
  }

  .site-header__actions .btn {
    display: none;
  }

  .login-btn {
    display: inline-flex !important;
  }

  .menu-btn {
    display: inline-flex;
  }

  .mobile-panel {
    display: block;
  }

  .brand__name {
    font-size: 18px;
  }

  .brand__logo {
    width: 30px;
    height: 30px;
  }
}
</style>
