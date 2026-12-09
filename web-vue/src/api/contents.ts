import { api } from './http'
import type { Banner, HelpArticle } from '@/types'

export const contentApi = {
  banners: () => api<Banner[]>({ url: '/api/contents/banners' }),

  help: (category?: string) =>
    api<HelpArticle[]>({ url: '/api/contents/help', params: category ? { category } : undefined }),

  helpCategories: () => api<string[]>({ url: '/api/contents/help/categories' })
}
