import { api } from './http'
import type { PageResult, PaymentView, RechargeView } from '@/types'

export const walletApi = {
  createRecharge: (amount: number) =>
    api<PaymentView>({ url: '/api/wallet/recharges', method: 'post', data: { amount } }),

  listRecharges: (page = 1, size = 10) =>
    api<PageResult<RechargeView>>({ url: '/api/wallet/recharges', params: { page, size } })
}
