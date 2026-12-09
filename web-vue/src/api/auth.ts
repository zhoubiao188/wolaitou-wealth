import { api } from './http'
import type { AuthProviders, AuthResponse, PageResult, UserProfile, WechatAuthorizeResponse } from '@/types'

export interface LoginPayload {
  username: string
  password: string
}

export interface RegisterPayload {
  username: string
  password: string
  phone: string
  code: string
  email?: string
}

export interface SmsCodeResponse {
  expiresIn: number
  debugCode?: string
}

export const authApi = {
  login: (payload: LoginPayload) =>
    api<AuthResponse>({ url: '/api/auth/login', method: 'post', data: payload }),

  loginBySms: (payload: { phone: string; code: string }) =>
    api<AuthResponse>({ url: '/api/auth/login/sms', method: 'post', data: payload }),

  registerByPhone: (payload: { phone: string; code: string; password: string }) =>
    api<AuthResponse>({ url: '/api/auth/register/phone', method: 'post', data: payload }),

  providers: () => api<AuthProviders>({ url: '/api/auth/providers' }),

  wechatAuthorizeUrl: () =>
    api<WechatAuthorizeResponse>({ url: '/api/auth/wechat/authorize-url' }),

  wechatExchange: (ticket: string) =>
    api<AuthResponse>({ url: '/api/auth/wechat/exchange', method: 'post', data: { ticket } }),

  register: (payload: RegisterPayload) =>
    api<AuthResponse>({ url: '/api/auth/register', method: 'post', data: payload }),

  smsCode: (phone: string) =>
    api<SmsCodeResponse>({ url: '/api/auth/sms-code', method: 'post', data: { phone } }),

  resetPassword: (payload: { phone: string; code: string; newPassword: string }) =>
    api<void>({ url: '/api/auth/password/reset', method: 'post', data: payload })
}

export const userApi = {
  me: () => api<UserProfile>({ url: '/api/users/me' }),

  updateProfile: (payload: { email?: string; phone?: string; avatar?: string }) =>
    api<UserProfile>({ url: '/api/users/me', method: 'put', data: payload }),

  changePassword: (payload: { oldPassword: string; newPassword: string }) =>
    api<void>({ url: '/api/users/me/password', method: 'put', data: payload })
}

export type { PageResult }
