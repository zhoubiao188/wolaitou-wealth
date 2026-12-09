import { api } from './http'
import type { AuthResponse } from '@/types'

export const authApi = {
  login: (payload: { username: string; password: string }) =>
    api<AuthResponse>({ url: '/api/auth/login', method: 'post', data: payload })
}
