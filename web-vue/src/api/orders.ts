import { api } from './http'
import type { OrderStatus, OrderSummary, OrderView, PageResult, PaymentView } from '@/types'

export const orderApi = {
  create: (payload: { productId: number; amount: number }) =>
    api<OrderView>({ url: '/api/orders', method: 'post', data: payload }),

  list: (params: { status?: OrderStatus | ''; page?: number; size?: number }) =>
    api<PageResult<OrderView>>({ url: '/api/orders', params }),

  summary: () => api<OrderSummary>({ url: '/api/orders/summary' }),

  detail: (orderNo: string) => api<OrderView>({ url: `/api/orders/${orderNo}` }),

  cancel: (orderNo: string) =>
    api<OrderView>({ url: `/api/orders/${orderNo}/cancel`, method: 'post' }),

  pay: (orderNo: string) =>
    api<PaymentView>({ url: `/api/orders/${orderNo}/pay`, method: 'post' }),

  payment: (paymentNo: string) =>
    api<PaymentView>({ url: `/api/payments/${paymentNo}` }),

  syncPayment: (paymentNo: string) =>
    api<PaymentView>({ url: `/api/payments/${paymentNo}/sync`, method: 'post' }),

  mockConfirm: (paymentNo: string) =>
    api<PaymentView>({ url: `/api/payments/${paymentNo}/mock-confirm`, method: 'post' })
}
