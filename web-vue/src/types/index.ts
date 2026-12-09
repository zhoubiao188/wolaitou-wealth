export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  size: number
}

export type ProductStatus = 'ON_SALE' | 'PRESALE' | 'SOLD_OUT' | 'OFF_SHELF'

export interface Product {
  id: number
  code: string
  name: string
  imageUrl?: string | null
  bank: string
  annualRateMin: number
  annualRateMax?: number | null
  yieldType?: string | null
  termDays: number
  termLabel?: string | null
  minAmount: number
  stepAmount: number
  maxAmount?: number | null
  riskLevel?: string | null
  currency?: string | null
  region?: string | null
  redeemable?: string | null
  earlyTermination?: string | null
  purchaseObject?: string | null
  subscriptionStart?: string | null
  subscriptionEnd?: string | null
  interestStart?: string | null
  maturityDate?: string | null
  attentionCount?: number
  salesCount?: number
  featured?: boolean
  status: ProductStatus
  description?: string | null
  createdAt?: string
}

export interface Banner {
  id: number
  title: string
  subtitle?: string | null
  imageUrl?: string | null
  linkUrl?: string | null
  tag?: string | null
  sortOrder: number
  enabled: boolean
  createdAt?: string
}

export interface HelpArticle {
  id: number
  category: string
  question: string
  answer: string
  sortOrder: number
  enabled: boolean
  createdAt?: string
}

export interface AuthUser {
  id: number
  username: string
  email?: string | null
  phone?: string | null
  avatar?: string | null
  roles: string[]
}

export interface AuthResponse {
  token: string
  tokenType: string
  expiresIn: number
  user: AuthUser
}

export interface UserProfile {
  id: number
  username: string
  email?: string | null
  phone?: string | null
  avatar?: string | null
  balance: number
  frozenBalance: number
  wechatBound: boolean
  status: number
  roles: string[]
  createdAt?: string
  lastLoginAt?: string | null
}

export type OrderStatus = 'PENDING_PAYMENT' | 'PAID' | 'EARNING' | 'COMPLETED' | 'CANCELLED'

export interface OrderView {
  id: number
  orderNo: string
  userId: number
  username: string
  productId: number
  productName: string
  productImage?: string | null
  bank: string
  amount: number
  annualRate: number
  termDays: number
  expectedInterest: number
  status: OrderStatus
  paymentChannel?: string | null
  paidAt?: string | null
  interestStartAt?: string | null
  maturityAt?: string | null
  cancelledAt?: string | null
  createdAt: string
}

export interface OrderSummary {
  totalInvested: number
  expectedInterest: number
  totalOrders: number
  pendingOrders: number
  activeOrders: number
  completedOrders: number
}

export interface PaymentView {
  paymentNo: string
  orderNo: string
  amount: number
  channel: string
  status: 'PENDING' | 'SUCCESS' | 'FAILED' | 'EXPIRED'
  orderStatus: OrderStatus | string
  bizType?: string
  qrPayload: string
  qrCode?: string | null
  provider?: string | null
  sandbox?: boolean
  expiresAt: string
  paidAt?: string | null
}

export interface ProductQuery {
  keyword?: string
  bank?: string
  riskLevel?: string
  termRange?: string
  rateMin?: number
  sort?: string
  page?: number
  size?: number
}


export type RechargeChannel = 'ALIPAY' | 'WECHAT'

export interface RechargeView {
  rechargeNo: string
  amount: number
  channel: RechargeChannel
  status: 'PENDING' | 'SUCCESS' | 'CANCELLED'
  paymentNo?: string | null
  createdAt: string
}

export type WithdrawalStatus =
  | 'PENDING_REVIEW'
  | 'APPROVED'
  | 'PROCESSING'
  | 'WAIT_USER_CONFIRM'
  | 'SUCCESS'
  | 'FAILED'
  | 'REJECTED'
  | 'CANCELLED'

export type WithdrawalChannel = 'ALIPAY' | 'WECHAT'

export interface WithdrawalView {
  withdrawalNo: string
  amount: number
  channel: WithdrawalChannel
  accountMasked?: string | null
  status: WithdrawalStatus
  reviewRemark?: string | null
  failReason?: string | null
  mock: boolean
  createdAt: string
  reviewedAt?: string | null
}

export interface WithdrawalRequest {
  amount: number
  channel: WithdrawalChannel
  account?: string
  realName?: string
}

export interface AuthProviders {
  smsLogin: boolean
  wechatLogin: boolean
  smsProvider: 'MOCK' | 'ALIYUN' | string
}

export interface WechatAuthorizeResponse {
  url: string
  state: string
}
