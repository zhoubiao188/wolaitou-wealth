import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi, userApi, type LoginPayload, type RegisterPayload } from '@/api/auth'
import { TOKEN_KEY, USER_KEY } from '@/api/http'
import type { AuthResponse, AuthUser, UserProfile } from '@/types'

function readStoredUser(): AuthUser | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as AuthUser) : null
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref<AuthUser | null>(readStoredUser())

  const isLoggedIn = computed(() => Boolean(token.value))
  const isAdmin = computed(() => user.value?.roles?.includes('ROLE_ADMIN') ?? false)
  const displayName = computed(() => user.value?.username || '访客')

  function persist() {
    if (token.value) {
      localStorage.setItem(TOKEN_KEY, token.value)
    } else {
      localStorage.removeItem(TOKEN_KEY)
    }
    if (user.value) {
      localStorage.setItem(USER_KEY, JSON.stringify(user.value))
    } else {
      localStorage.removeItem(USER_KEY)
    }
  }

  function setSession(response: AuthResponse) {
    token.value = response.token
    user.value = response.user
    persist()
  }

  async function login(payload: LoginPayload) {
    const response = await authApi.login(payload)
    setSession(response)
    return response
  }

  async function register(payload: RegisterPayload) {
    const response = await authApi.register(payload)
    setSession(response)
    return response
  }

  function setProfile(profile: UserProfile) {
    user.value = {
      id: profile.id,
      username: profile.username,
      email: profile.email,
      phone: profile.phone,
      avatar: profile.avatar,
      roles: profile.roles
    }
    persist()
  }

  async function refreshProfile() {
    if (!token.value) return null
    const profile = await userApi.me()
    setProfile(profile)
    return profile
  }

  function logout() {
    token.value = ''
    user.value = null
    persist()
  }

  return {
    token,
    user,
    isLoggedIn,
    isAdmin,
    displayName,
    login,
    register,
    refreshProfile,
    setProfile,
    logout,
    setSession
  }
})
