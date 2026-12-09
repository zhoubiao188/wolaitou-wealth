import { Tag } from 'antd'
import type { OrderStatus, ProductStatus, WithdrawalStatus } from '@/types'
import {
  ORDER_STATUS_COLOR,
  ORDER_STATUS_LABEL,
  PRODUCT_STATUS_COLOR,
  PRODUCT_STATUS_LABEL,
  WITHDRAWAL_STATUS_COLOR,
  WITHDRAWAL_STATUS_LABEL
} from '@/utils/format'

export function OrderStatusTag({ status }: { status: OrderStatus }) {
  return <Tag color={ORDER_STATUS_COLOR[status]}>{ORDER_STATUS_LABEL[status]}</Tag>
}

export function ProductStatusTag({ status }: { status: ProductStatus }) {
  return <Tag color={PRODUCT_STATUS_COLOR[status]}>{PRODUCT_STATUS_LABEL[status]}</Tag>
}

export function UserStatusTag({ status }: { status: number }) {
  return status === 0 ? <Tag color="green">正常</Tag> : <Tag color="red">已冻结</Tag>
}

export function WithdrawalStatusTag({ status }: { status: WithdrawalStatus }) {
  return <Tag color={WITHDRAWAL_STATUS_COLOR[status]}>{WITHDRAWAL_STATUS_LABEL[status]}</Tag>
}
