import { useState } from 'react'
import {
  App,
  Button,
  Drawer,
  Input,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Typography
} from 'antd'
import type { TableProps } from 'antd'
import { ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import dayjs from 'dayjs'
import PageHeader from '@/components/PageHeader'
import { OrderStatusTag } from '@/components/StatusTag'
import { orderAdminApi } from '@/api/orders'
import { formatDate, formatMoney } from '@/utils/format'
import type { OrderStatus, OrderView } from '@/types'

const STATUS_OPTIONS = [
  { value: 'PENDING_PAYMENT', label: '待支付' },
  { value: 'PAID', label: '已支付' },
  { value: 'EARNING', label: '收益中' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'CANCELLED', label: '已取消' }
]

export default function OrdersPage() {
  const [keywordInput, setKeywordInput] = useState('')
  const [searchTerm, setSearchTerm] = useState('')
  const [status, setStatus] = useState<OrderStatus | ''>('')
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(10)
  const [selected, setSelected] = useState<OrderView | null>(null)
  const [drawerOpen, setDrawerOpen] = useState(false)

  const { message } = App.useApp()
  const queryClient = useQueryClient()

  const query = useQuery({
    queryKey: ['admin-orders', { searchTerm, status, page, size }],
    queryFn: () =>
      orderAdminApi.list({
        keyword: searchTerm || undefined,
        status: status || undefined,
        page,
        size
      })
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => orderAdminApi.remove(id),
    onSuccess: () => {
      message.success('订单已删除')
      setDrawerOpen(false)
      queryClient.invalidateQueries({ queryKey: ['admin-orders'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  function openDetail(record: OrderView) {
    setSelected(record)
    setDrawerOpen(true)
  }

  const columns: TableProps<OrderView>['columns'] = [
    {
      title: '订单号',
      dataIndex: 'orderNo',
      width: 150,
      render: (value: string) => (
        <Typography.Text className="mono-text" copyable={{ text: value }}>
          {value}
        </Typography.Text>
      )
    },
    {
      title: '用户',
      dataIndex: 'username',
      width: 75
    },
    {
      title: '产品',
      dataIndex: 'productName',
      width: 170,
      ellipsis: true,
      render: (value: string, record) => (
        <div>
          <div style={{ fontWeight: 500 }}>{value}</div>
          <span className="muted-text">
            {record.bank} · {record.termDays} 天
          </span>
        </div>
      )
    },
    {
      title: '金额',
      dataIndex: 'amount',
      width: 100,
      align: 'right',
      render: (value: number) => <span className="money-text">¥{formatMoney(value)}</span>
    },
    {
      title: '预计收益',
      dataIndex: 'expectedInterest',
      width: 90,
      align: 'right',
      render: (value: number) => <span className="muted-text">¥{formatMoney(value)}</span>
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 80,
      render: (value: OrderStatus) => <OrderStatusTag status={value} />
    },
    {
      title: '下单时间',
      dataIndex: 'createdAt',
      width: 120,
      render: (value: string) => <span className="muted-text">{formatDate(value)}</span>
    },
    {
      title: '操作',
      key: 'actions',
      width: 95,
      fixed: 'right',
      render: (_value, record) => (
        <Space size={4}>
          <Button type="link" size="small" onClick={() => openDetail(record)}>
            详情
          </Button>
          <Popconfirm
            title="删除该订单？"
            description="删除后无法恢复，请谨慎操作。"
            okText="删除"
            cancelText="取消"
            okButtonProps={{ danger: true }}
            onConfirm={() => deleteMutation.mutate(record.id)}
          >
            <Button type="link" size="small" danger>
              删除
            </Button>
          </Popconfirm>
        </Space>
      )
    }
  ]

  return (
    <>
      <PageHeader
        title="订单管理"
        description="查看全部投资订单、支付状态与收益节点。"
        extra={
          <Button icon={<ReloadOutlined />} loading={query.isFetching} onClick={() => query.refetch()}>
            刷新
          </Button>
        }
      />

      <div className="panel-card table-card">
        <div className="panel-card__body">
          <div className="table-toolbar">
            <div className="table-toolbar__left">
              <Input
                allowClear
                prefix={<SearchOutlined style={{ color: '#8a978f' }} />}
                placeholder="搜索订单号、用户名或产品名"
                value={keywordInput}
                onChange={(event) => setKeywordInput(event.target.value)}
                onPressEnter={() => {
                  setSearchTerm(keywordInput.trim())
                  setPage(1)
                }}
              />
              <Button
                onClick={() => {
                  setSearchTerm(keywordInput.trim())
                  setPage(1)
                }}
              >
                搜索
              </Button>
              <Select
                allowClear
                placeholder="全部状态"
                style={{ width: 130 }}
                value={status || undefined}
                options={STATUS_OPTIONS}
                onChange={(value) => {
                  setStatus((value as OrderStatus) || '')
                  setPage(1)
                }}
              />
            </div>
            <div className="table-toolbar__right">
              <span className="muted-text">共 {query.data?.total || 0} 笔订单</span>
            </div>
          </div>

          <Table<OrderView>
            rowKey="id"
            size="middle"
            loading={query.isLoading || query.isFetching}
            columns={columns}
            dataSource={query.data?.items || []}
            scroll={{ x: 890 }}
            pagination={{
              current: page,
              pageSize: size,
              total: query.data?.total || 0,
              showSizeChanger: true,
              showTotal: (total) => `共 ${total} 笔订单`,
              onChange: (nextPage, nextSize) => {
                setPage(nextPage)
                setSize(nextSize)
              }
            }}
          />
        </div>
      </div>

      <Drawer
        title="订单详情"
        width={460}
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        destroyOnHidden
        extra={
          selected ? (
            <Popconfirm
              title="删除该订单？"
              okText="删除"
              cancelText="取消"
              okButtonProps={{ danger: true }}
              onConfirm={() => deleteMutation.mutate(selected.id)}
            >
              <Button danger size="small">
                删除订单
              </Button>
            </Popconfirm>
          ) : null
        }
      >
        {selected ? (
          <div>
            <div style={{ marginBottom: 20 }}>
              <div className="muted-text">订单号</div>
              <div style={{ fontSize: 18, fontWeight: 600, marginTop: 4 }}>{selected.orderNo}</div>
              <div style={{ marginTop: 10 }}>
                <OrderStatusTag status={selected.status} />
                {selected.paymentChannel ? <Tag style={{ marginLeft: 6 }}>{selected.paymentChannel}</Tag> : null}
              </div>
            </div>

            <div className="detail-row">
              <span>下单用户</span>
              <strong>{selected.username}（ID {selected.userId}）</strong>
            </div>
            <div className="detail-row">
              <span>产品名称</span>
              <strong>{selected.productName}</strong>
            </div>
            <div className="detail-row">
              <span>发行银行</span>
              <strong>{selected.bank}</strong>
            </div>
            <div className="detail-row">
              <span>购买金额</span>
              <strong>¥{formatMoney(selected.amount)}</strong>
            </div>
            <div className="detail-row">
              <span>业绩比较基准</span>
              <strong>{Number(selected.annualRate).toFixed(2)}%</strong>
            </div>
            <div className="detail-row">
              <span>产品期限</span>
              <strong>{selected.termDays} 天</strong>
            </div>
            <div className="detail-row">
              <span>预计收益</span>
              <strong>¥{formatMoney(selected.expectedInterest)}</strong>
            </div>
            <div className="detail-row">
              <span>下单时间</span>
              <strong>{formatDate(selected.createdAt)}</strong>
            </div>
            <div className="detail-row">
              <span>支付时间</span>
              <strong>{formatDate(selected.paidAt)}</strong>
            </div>
            <div className="detail-row">
              <span>起息时间</span>
              <strong>{formatDate(selected.interestStartAt)}</strong>
            </div>
            <div className="detail-row">
              <span>到期时间</span>
              <strong>{formatDate(selected.maturityAt)}</strong>
            </div>
            <div className="detail-row">
              <span>取消时间</span>
              <strong>{formatDate(selected.cancelledAt)}</strong>
            </div>

            <p className="muted-text" style={{ marginTop: 20, lineHeight: 1.8 }}>
              订单金额与收益为下单时的产品快照。支付成功后，系统会按起息日与到期日自动推进订单状态。
              当前时间：{dayjs().format('YYYY-MM-DD HH:mm')}
            </p>
          </div>
        ) : null}
      </Drawer>
    </>
  )
}
