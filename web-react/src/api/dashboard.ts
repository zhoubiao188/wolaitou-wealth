import { api } from './http'
import type { DashboardOverview } from '@/types'

export const dashboardApi = {
  overview: () => api<DashboardOverview>({ url: '/api/admin/dashboard' })
}
