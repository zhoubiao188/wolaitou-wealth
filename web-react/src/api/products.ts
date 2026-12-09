import { api } from './http'
import type { PageResult, Product, ProductPayload, ProductStatus } from '@/types'

export interface ProductQuery {
  keyword?: string
  status?: ProductStatus | ''
  bank?: string
  page: number
  size: number
}

export const productAdminApi = {
  list: (params: ProductQuery) => api<PageResult<Product>>({ url: '/api/admin/products', params }),

  detail: (id: number) => api<Product>({ url: `/api/admin/products/${id}` }),

  create: (payload: ProductPayload) =>
    api<Product>({ url: '/api/admin/products', method: 'post', data: payload }),

  update: (id: number, payload: ProductPayload) =>
    api<Product>({ url: `/api/admin/products/${id}`, method: 'put', data: payload }),

  updateStatus: (id: number, status: ProductStatus) =>
    api<Product>({ url: `/api/admin/products/${id}/status`, method: 'patch', data: { status } }),

  remove: (id: number) => api<void>({ url: `/api/admin/products/${id}`, method: 'delete' })
}
