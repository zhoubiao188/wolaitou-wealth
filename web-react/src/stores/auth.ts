import { create } from 'zustand'
import { authApi } from '@/api/auth'
import { TOKEN_KEY, USER_KEY } from '@/api/http'
import type { AdminUser } from '@/types'

function readStoredUser(): AdminUser | null {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? (JSON.parse(raw) as AdminUser) : null
  } catch {
    return null
  }
}

interface AdminAuthState {
  token: string
  user: AdminUser | null
  login: (username: string, password: string) => Promise<void>
  logout: () => void
}

export const useAdminAuth = create<AdminAuthState>((set) => ({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: readStoredUser(),

  login: async (username, password) => {
    const response = await authApi.login({ username, password })
    if (!response.user.roles?.includes('ROLE_ADMIN')) {
      throw new Error('该账户没有管理后台访问权限')
    }
    localStorage.setItem(TOKEN_KEY, response.token)
    localStorage.setItem(USER_KEY, JSON.stringify(response.user))
    set({ token: response.token, user: response.user })
  },

  logout: () => {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    set({ token: '', user: null })
  }
}))
