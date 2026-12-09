import axios, { type AxiosError, type AxiosRequestConfig } from 'axios'
import type { ApiResponse } from '@/types'

export const TOKEN_KEY = 'wlt_admin_token'
export const USER_KEY = 'wlt_admin_user'

export class ApiError extends Error {
  status?: number

  constructor(message: string, status?: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

const client = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL?.trim() || '',
  timeout: 15000
})

client.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

client.interceptors.response.use(
  (response) => response,
  (error: AxiosError<{ message?: string }>) => {
    const status = error.response?.status
    const isAuthRequest = error.config?.url?.includes('/api/auth/') ?? false
    const message =
      error.response?.data?.message ||
      (status === 401
        ? '登录状态已失效，请重新登录'
        : status === 403
          ? '没有访问该资源的权限'
          : status === 503
            ? '服务暂时不可用，请稍后重试'
            : '网络异常，请检查服务是否已启动')

    if (status === 401 && !isAuthRequest) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      if (!window.location.pathname.startsWith('/login')) {
        const redirect = encodeURIComponent(window.location.pathname + window.location.search)
        window.location.href = `/login?redirect=${redirect}`
      }
    }
    return Promise.reject(new ApiError(message, status))
  }
)

export async function api<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await client.request<ApiResponse<T>>(config)
  const body = response.data
  if (!body || body.code !== 0) {
    throw new ApiError(body?.message || '请求失败', body?.code)
  }
  return body.data
}
