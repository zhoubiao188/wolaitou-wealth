import { api } from './http'
import type { AdminWithdrawalView, PageResult, WithdrawalQuery } from '@/types'

export const withdrawalAdminApi = {
  list: (params: WithdrawalQuery) =>
    api<PageResult<AdminWithdrawalView>>({ url: '/api/admin/withdrawals', params }),

  detail: (withdrawalNo: string) =>
    api<AdminWithdrawalView>({ url: `/api/admin/withdrawals/${withdrawalNo}` }),

  approve: (withdrawalNo: string, remark?: string) =>
    api<AdminWithdrawalView>({
      url: `/api/admin/withdrawals/${withdrawalNo}/approve`,
      method: 'post',
      data: { remark }
    }),

  reject: (withdrawalNo: string, remark: string) =>
    api<AdminWithdrawalView>({
      url: `/api/admin/withdrawals/${withdrawalNo}/reject`,
      method: 'post',
      data: { remark }
    }),

  sync: (withdrawalNo: string) =>
    api<AdminWithdrawalView>({
      url: `/api/admin/withdrawals/${withdrawalNo}/sync`,
      method: 'post'
    })
}
