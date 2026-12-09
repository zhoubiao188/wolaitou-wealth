import { api } from './http'
import type { Banner, BannerPayload, HelpArticle, HelpPayload } from '@/types'

export const contentAdminApi = {
  banners: () => api<Banner[]>({ url: '/api/admin/contents/banners' }),

  createBanner: (payload: BannerPayload) =>
    api<Banner>({ url: '/api/admin/contents/banners', method: 'post', data: payload }),

  updateBanner: (id: number, payload: BannerPayload) =>
    api<Banner>({ url: `/api/admin/contents/banners/${id}`, method: 'put', data: payload }),

  removeBanner: (id: number) =>
    api<void>({ url: `/api/admin/contents/banners/${id}`, method: 'delete' }),

  help: () => api<HelpArticle[]>({ url: '/api/admin/contents/help' }),

  createHelp: (payload: HelpPayload) =>
    api<HelpArticle>({ url: '/api/admin/contents/help', method: 'post', data: payload }),

  updateHelp: (id: number, payload: HelpPayload) =>
    api<HelpArticle>({ url: `/api/admin/contents/help/${id}`, method: 'put', data: payload }),

  removeHelp: (id: number) =>
    api<void>({ url: `/api/admin/contents/help/${id}`, method: 'delete' })
}
