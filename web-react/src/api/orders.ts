import { api } from './http'
import type { OrderStatus, OrderView, PageResult } from '@/types'

export interface OrderQuery {
  keyword?: string
  status?: OrderStatus | ''
  page: number
  size: number
}

export const orderAdminApi = {
  list: (params: OrderQuery) => api<PageResult<OrderView>>({ url: '/api/admin/orders', params }),

  detail: (orderNo: string) => api<OrderView>({ url: `/api/admin/orders/${orderNo}` }),

  remove: (id: number) => api<void>({ url: `/api/admin/orders/${id}`, method: 'delete' })
}
