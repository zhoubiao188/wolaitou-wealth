import dayjs from 'dayjs'
import type {
  OrderStatus,
  Product,
  ProductStatus,
  WithdrawalChannel,
  WithdrawalStatus
} from '@/types'

export function formatMoney(value: number | string | null | undefined, fraction = 2) {
  return Number(value || 0).toLocaleString('zh-CN', {
    minimumFractionDigits: fraction,
    maximumFractionDigits: fraction
  })
}

export function formatCompactMoney(value: number | string | null | undefined) {
  const amount = Number(value || 0)
  if (amount >= 100_000_000) return `${(amount / 100_000_000).toFixed(2)} 亿`
  if (amount >= 10_000) return `${(amount / 10_000).toFixed(2)} 万`
  return formatMoney(amount, 0)
}

export function formatDate(value?: string | null, pattern = 'YYYY-MM-DD HH:mm') {
  if (!value) return '—'
  return dayjs(value).format(pattern)
}

export function rateText(product: Pick<Product, 'annualRateMin' | 'annualRateMax'>) {
  const min = Number(product.annualRateMin || 0)
  const max = product.annualRateMax == null ? min : Number(product.annualRateMax)
  return min === max ? `${min.toFixed(2)}%` : `${min.toFixed(2)}%–${max.toFixed(2)}%`
}

export const ORDER_STATUS_LABEL: Record<OrderStatus, string> = {
  PENDING_PAYMENT: '待支付',
  PAID: '已支付',
  EARNING: '收益中',
  COMPLETED: '已完成',
  CANCELLED: '已取消'
}

export const ORDER_STATUS_COLOR: Record<OrderStatus, string> = {
  PENDING_PAYMENT: 'gold',
  PAID: 'blue',
  EARNING: 'green',
  COMPLETED: 'default',
  CANCELLED: 'red'
}

export const PRODUCT_STATUS_LABEL: Record<ProductStatus, string> = {
  ON_SALE: '在售',
  PRESALE: '预售',
  SOLD_OUT: '售罄',
  OFF_SHELF: '下架'
}

export const PRODUCT_STATUS_COLOR: Record<ProductStatus, string> = {
  ON_SALE: 'green',
  PRESALE: 'gold',
  SOLD_OUT: 'default',
  OFF_SHELF: 'red'
}

export const WITHDRAWAL_STATUS_LABEL: Record<WithdrawalStatus, string> = {
  PENDING_REVIEW: '待审核',
  APPROVED: '待打款',
  PROCESSING: '打款中',
  WAIT_USER_CONFIRM: '待微信确认',
  SUCCESS: '已到账',
  FAILED: '打款失败',
  REJECTED: '已驳回',
  CANCELLED: '已取消'
}

export const WITHDRAWAL_STATUS_COLOR: Record<WithdrawalStatus, string> = {
  PENDING_REVIEW: 'gold',
  APPROVED: 'blue',
  PROCESSING: 'processing',
  WAIT_USER_CONFIRM: 'orange',
  SUCCESS: 'green',
  FAILED: 'red',
  REJECTED: 'red',
  CANCELLED: 'default'
}

export const WITHDRAWAL_CHANNEL_LABEL: Record<WithdrawalChannel, string> = {
  ALIPAY: '支付宝',
  WECHAT: '微信零钱'
}
