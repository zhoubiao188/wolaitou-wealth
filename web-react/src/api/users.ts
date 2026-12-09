import { api } from './http'
import type { PageResult, UserProfile } from '@/types'

export interface UserQuery {
  keyword?: string
  status?: number
  page: number
  size: number
}

export const userAdminApi = {
  list: (params: UserQuery) => api<PageResult<UserProfile>>({ url: '/api/admin/users', params }),

  detail: (id: number) => api<UserProfile>({ url: `/api/admin/users/${id}` }),

  updateStatus: (id: number, status: number) =>
    api<UserProfile>({ url: `/api/admin/users/${id}/status`, method: 'put', data: { status } }),

  updateRole: (id: number, role: string) =>
    api<UserProfile>({ url: `/api/admin/users/${id}/role`, method: 'put', data: { role } })
}
