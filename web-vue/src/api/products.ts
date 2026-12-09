import { api } from './http'
import type { PageResult, Product, ProductQuery } from '@/types'

export const productApi = {
  list: (params: ProductQuery) =>
    api<PageResult<Product>>({ url: '/api/products', params }),

  detail: (id: number | string) =>
    api<Product>({ url: `/api/products/${id}` }),

  featured: (limit = 4) =>
    api<Product[]>({ url: '/api/products/featured', params: { limit } }),

  banks: () => api<string[]>({ url: '/api/products/banks' }),

  related: (id: number | string, limit = 3) =>
    api<Product[]>({ url: `/api/products/${id}/related`, params: { limit } })
}
