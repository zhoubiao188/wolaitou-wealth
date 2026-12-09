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

export interface AdminUser {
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
  user: AdminUser
}

export interface UserProfile {
  id: number
  username: string
  email?: string | null
  phone?: string | null
  avatar?: string | null
  status: number
  roles: string[]
  createdAt?: string
  lastLoginAt?: string | null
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

export interface ProductPayload {
  code?: string
  name: string
  imageUrl?: string
  bank: string
  annualRateMin: number
  annualRateMax?: number | null
  yieldType?: string
  termDays: number
  termLabel?: string
  minAmount: number
  stepAmount: number
  maxAmount?: number | null
  riskLevel?: string
  currency?: string
  region?: string
  redeemable?: string
  earlyTermination?: string
  purchaseObject?: string
  subscriptionStart?: string | null
  subscriptionEnd?: string | null
  interestStart?: string | null
  maturityDate?: string | null
  featured?: boolean
  status?: string
  description?: string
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

export interface BannerPayload {
  title: string
  subtitle?: string
  imageUrl?: string
  linkUrl?: string
  tag?: string
  sortOrder?: number
  enabled?: boolean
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

export interface HelpPayload {
  category: string
  question: string
  answer: string
  sortOrder?: number
  enabled?: boolean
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

export interface AdminWithdrawalView {
  id: number
  withdrawalNo: string
  userId: number
  username?: string | null
  amount: number
  channel: WithdrawalChannel
  account?: string | null
  realName?: string | null
  mode: 'MOCK' | 'REAL'
  status: WithdrawalStatus
  reviewerName?: string | null
  reviewRemark?: string | null
  reviewedAt?: string | null
  transferNo?: string | null
  transferBillNo?: string | null
  packageInfo?: string | null
  failReason?: string | null
  transferRequestedAt?: string | null
  retryCount?: number | null
  createdAt: string
  updatedAt?: string
}

export interface WithdrawalQuery {
  keyword?: string
  status?: string
  channel?: string
  page?: number
  size?: number
}

export interface DashboardOverview {
  totalUsers: number
  activeUsers: number
  newUsersToday: number
  totalProducts: number
  onSaleProducts: number
  totalOrders: number
  paidOrders: number
  totalInvestment: number
  todayOrders: number
  todayInvestment: number
  orderStatusDistribution: Array<{ status: OrderStatus; count: number }>
  dailyTrend: Array<{ date: string; orders: number; investment: number }>
  recentOrders: Array<{
    id: number
    orderNo: string
    username: string
    productName: string
    amount: number
    status: OrderStatus
    createdAt: string
  }>
  topProducts: Array<{
    id: number
    name: string
    bank: string
    annualRateMin: number
    annualRateMax?: number | null
    termDays: number
    status: ProductStatus
    attentionCount: number
    salesCount: number
  }>
}
