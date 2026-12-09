import { api } from './http'
import type {
  PageResult,
  PaymentView,
  RechargeChannel,
  RechargeView,
  WithdrawalRequest,
  WithdrawalView
} from '@/types'

export const walletApi = {
  createRecharge: (amount: number, channel: RechargeChannel = 'ALIPAY') =>
    api<PaymentView>({ url: '/api/wallet/recharges', method: 'post', data: { amount, channel } }),

  listRecharges: (page = 1, size = 10) =>
    api<PageResult<RechargeView>>({ url: '/api/wallet/recharges', params: { page, size } }),

  createWithdrawal: (payload: WithdrawalRequest) =>
    api<WithdrawalView>({ url: '/api/wallet/withdrawals', method: 'post', data: payload }),

  listWithdrawals: (page = 1, size = 10) =>
    api<PageResult<WithdrawalView>>({ url: '/api/wallet/withdrawals', params: { page, size } }),

  getWithdrawal: (withdrawalNo: string) =>
    api<WithdrawalView>({ url: `/api/wallet/withdrawals/${withdrawalNo}` }),

  cancelWithdrawal: (withdrawalNo: string) =>
    api<WithdrawalView>({ url: `/api/wallet/withdrawals/${withdrawalNo}/cancel`, method: 'post' }),

  syncWithdrawal: (withdrawalNo: string) =>
    api<WithdrawalView>({ url: `/api/wallet/withdrawals/${withdrawalNo}/sync`, method: 'post' })
}
