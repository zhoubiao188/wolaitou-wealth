import { useState } from 'react'
import {
  App,
  Button,
  Drawer,
  Input,
  Modal,
  Select,
  Space,
  Table,
  Tag,
  Typography
} from 'antd'
import type { TableProps } from 'antd'
import { ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import PageHeader from '@/components/PageHeader'
import { WithdrawalStatusTag } from '@/components/StatusTag'
import { withdrawalAdminApi } from '@/api/withdrawals'
import {
  WITHDRAWAL_CHANNEL_LABEL,
  WITHDRAWAL_STATUS_LABEL,
  formatDate,
  formatMoney
} from '@/utils/format'
import type {
  AdminWithdrawalView,
  WithdrawalChannel,
  WithdrawalStatus
} from '@/types'

const STATUS_OPTIONS = (Object.keys(WITHDRAWAL_STATUS_LABEL) as WithdrawalStatus[]).map((status) => ({
  value: status,
  label: WITHDRAWAL_STATUS_LABEL[status]
}))

const CHANNEL_OPTIONS = [
  { value: 'ALIPAY', label: '支付宝' },
  { value: 'WECHAT', label: '微信零钱' }
]

type ReviewAction = 'approve' | 'reject'

export default function WithdrawalsPage() {
  const [keywordInput, setKeywordInput] = useState('')
  const [searchTerm, setSearchTerm] = useState('')
  const [status, setStatus] = useState<WithdrawalStatus | ''>('PENDING_REVIEW')
  const [channel, setChannel] = useState<WithdrawalChannel | ''>('')
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(10)
  const [selected, setSelected] = useState<AdminWithdrawalView | null>(null)
  const [drawerOpen, setDrawerOpen] = useState(false)
  const [reviewAction, setReviewAction] = useState<ReviewAction | null>(null)
  const [reviewRemark, setReviewRemark] = useState('')

  const { message } = App.useApp()
  const queryClient = useQueryClient()

  const query = useQuery({
    queryKey: ['admin-withdrawals', { searchTerm, status, channel, page, size }],
    queryFn: () =>
      withdrawalAdminApi.list({
        keyword: searchTerm || undefined,
        status: status || undefined,
        channel: channel || undefined,
        page,
        size
      })
  })

  const reviewMutation = useMutation({
    mutationFn: ({
      action,
      record,
      remark
    }: {
      action: ReviewAction
      record: AdminWithdrawalView
      remark: string
    }) =>
      action === 'approve'
        ? withdrawalAdminApi.approve(record.withdrawalNo, remark || undefined)
        : withdrawalAdminApi.reject(record.withdrawalNo, remark),
    onSuccess: (_data, variables) => {
      message.success(
        variables.action === 'approve' ? '已通过审核，等待自动打款' : '已驳回，冻结资金已退回'
      )
      setReviewAction(null)
      setReviewRemark('')
      queryClient.invalidateQueries({ queryKey: ['admin-withdrawals'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const syncMutation = useMutation({
    mutationFn: (withdrawalNo: string) => withdrawalAdminApi.sync(withdrawalNo),
    onSuccess: () => {
      message.success('提现状态已同步')
      queryClient.invalidateQueries({ queryKey: ['admin-withdrawals'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  function openDetail(record: AdminWithdrawalView) {
    setSelected(record)
    setDrawerOpen(true)
  }

  function openReview(record: AdminWithdrawalView, action: ReviewAction) {
    setSelected(record)
    setReviewAction(action)
    setReviewRemark('')
  }

  function submitReview() {
    if (!selected || !reviewAction) return
    if (reviewAction === 'reject' && !reviewRemark.trim()) {
      message.warning('请填写驳回原因')
      return
    }
    reviewMutation.mutate({
      action: reviewAction,
      record: selected,
      remark: reviewRemark.trim()
    })
  }

  const columns: TableProps<AdminWithdrawalView>['columns'] = [
    {
      title: '提现单号',
      dataIndex: 'withdrawalNo',
      width: 165,
      render: (value: string) => (
        <Typography.Text className="mono-text" copyable={{ text: value }}>
          {value}
        </Typography.Text>
      )
    },
    {
      title: '用户',
      dataIndex: 'username',
      width: 110,
      render: (value: string | null, record) => (
        <div>
          <div style={{ fontWeight: 500 }}>{value || '—'}</div>
          <span className="muted-text">ID {record.userId}</span>
        </div>
      )
    },
    {
      title: '金额',
      dataIndex: 'amount',
      width: 110,
      align: 'right',
      render: (value: number) => <span className="money-text">¥{formatMoney(value)}</span>
    },
    {
      title: '渠道',
      dataIndex: 'channel',
      width: 100,
      render: (value: WithdrawalChannel) => <Tag>{WITHDRAWAL_CHANNEL_LABEL[value]}</Tag>
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 110,
      render: (value: WithdrawalStatus) => <WithdrawalStatusTag status={value} />
    },
    {
      title: '模式',
      dataIndex: 'mode',
      width: 80,
      render: (value: string) => (
        <Tag color={value === 'MOCK' ? 'default' : 'blue'}>{value === 'MOCK' ? '模拟' : '真实'}</Tag>
      )
    },
    {
      title: '申请时间',
      dataIndex: 'createdAt',
      width: 130,
      render: (value: string) => <span className="muted-text">{formatDate(value)}</span>
    },
    {
      title: '审核人',
      dataIndex: 'reviewerName',
      width: 90,
      render: (value: string | null) => value || <span className="muted-text">—</span>
    },
    {
      title: '操作',
      key: 'actions',
      width: 180,
      fixed: 'right',
      render: (_value, record) => (
        <Space size={4}>
          <Button type="link" size="small" onClick={() => openDetail(record)}>
            详情
          </Button>
          {record.status === 'PENDING_REVIEW' ? (
            <>
              <Button type="link" size="small" onClick={() => openReview(record, 'approve')}>
                通过
              </Button>
              <Button type="link" size="small" danger onClick={() => openReview(record, 'reject')}>
                驳回
              </Button>
            </>
          ) : null}
          {record.status === 'PROCESSING' || record.status === 'WAIT_USER_CONFIRM' ? (
            <Button
              type="link"
              size="small"
              loading={syncMutation.isPending}
              onClick={() => syncMutation.mutate(record.withdrawalNo)}
            >
              同步
            </Button>
          ) : null}
        </Space>
      )
    }
  ]

  return (
    <>
      <PageHeader
        title="提现审核"
        description="审核用户提现申请；通过后自动打款，驳回后冻结资金退回。"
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
                placeholder="搜索提现单号、用户名或账号"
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
                style={{ width: 140 }}
                value={status || undefined}
                options={STATUS_OPTIONS}
                onChange={(value) => {
                  setStatus((value as WithdrawalStatus) || '')
                  setPage(1)
                }}
              />
              <Select
                allowClear
                placeholder="全部渠道"
                style={{ width: 120 }}
                value={channel || undefined}
                options={CHANNEL_OPTIONS}
                onChange={(value) => {
                  setChannel((value as WithdrawalChannel) || '')
                  setPage(1)
                }}
              />
            </div>
            <div className="table-toolbar__right">
              <span className="muted-text">共 {query.data?.total || 0} 笔提现</span>
            </div>
          </div>

          <Table<AdminWithdrawalView>
            rowKey="id"
            size="middle"
            loading={query.isLoading || query.isFetching}
            columns={columns}
            dataSource={query.data?.items || []}
            scroll={{ x: 1100 }}
            pagination={{
              current: page,
              pageSize: size,
              total: query.data?.total || 0,
              showSizeChanger: true,
              showTotal: (total) => `共 ${total} 笔提现`,
              onChange: (nextPage, nextSize) => {
                setPage(nextPage)
                setSize(nextSize)
              }
            }}
          />
        </div>
      </div>

      <Drawer
        title="提现详情"
        width={480}
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        destroyOnHidden
        extra={
          selected?.status === 'PENDING_REVIEW' ? (
            <Space>
              <Button size="small" onClick={() => openReview(selected, 'approve')}>
                通过
              </Button>
              <Button size="small" danger onClick={() => openReview(selected, 'reject')}>
                驳回
              </Button>
            </Space>
          ) : null
        }
      >
        {selected ? (
          <div>
            <div style={{ marginBottom: 20 }}>
              <div className="muted-text">提现单号</div>
              <div style={{ fontSize: 18, fontWeight: 600, marginTop: 4 }}>
                {selected.withdrawalNo}
              </div>
              <div style={{ marginTop: 10 }}>
                <WithdrawalStatusTag status={selected.status} />
                <Tag style={{ marginLeft: 6 }}>{WITHDRAWAL_CHANNEL_LABEL[selected.channel]}</Tag>
                <Tag color={selected.mode === 'MOCK' ? 'default' : 'blue'} style={{ marginLeft: 0 }}>
                  {selected.mode === 'MOCK' ? '模拟打款' : '真实打款'}
                </Tag>
              </div>
            </div>

            <div className="detail-row">
              <span>提现金额</span>
              <strong>¥{formatMoney(selected.amount)}</strong>
            </div>
            <div className="detail-row">
              <span>申请用户</span>
              <strong>{selected.username || '—'}（ID {selected.userId}）</strong>
            </div>
            <div className="detail-row">
              <span>收款账号</span>
              <strong>{selected.account || '微信零钱（openid 绑定）'}</strong>
            </div>
            <div className="detail-row">
              <span>真实姓名</span>
              <strong>{selected.realName || '—'}</strong>
            </div>
            <div className="detail-row">
              <span>申请时间</span>
              <strong>{formatDate(selected.createdAt)}</strong>
            </div>
            <div className="detail-row">
              <span>审核人</span>
              <strong>{selected.reviewerName || '—'}</strong>
            </div>
            <div className="detail-row">
              <span>审核时间</span>
              <strong>{formatDate(selected.reviewedAt)}</strong>
            </div>
            <div className="detail-row">
              <span>审核备注</span>
              <strong>{selected.reviewRemark || '—'}</strong>
            </div>
            <div className="detail-row">
              <span>渠道流水号</span>
              <strong className="mono-text">{selected.transferNo || '—'}</strong>
            </div>
            <div className="detail-row">
              <span>微信转账单号</span>
              <strong className="mono-text">{selected.transferBillNo || '—'}</strong>
            </div>
            <div className="detail-row">
              <span>失败原因</span>
              <strong style={{ color: selected.failReason ? '#c0392b' : undefined }}>
                {selected.failReason || '—'}
              </strong>
            </div>

            {selected.status === 'WAIT_USER_CONFIRM' ? (
              <p className="muted-text" style={{ marginTop: 20, lineHeight: 1.8 }}>
                微信商家转账已受理，等待用户在微信客户端确认收款。用户确认后系统会自动更新为已到账；
                超过 24 小时未确认，微信会关闭转账单并原路退回。
              </p>
            ) : null}
          </div>
        ) : null}
      </Drawer>

      <Modal
        title={reviewAction === 'approve' ? '审核通过提现' : '驳回提现'}
        open={reviewAction !== null}
        onCancel={() => setReviewAction(null)}
        onOk={submitReview}
        okText={reviewAction === 'approve' ? '确认通过' : '确认驳回'}
        cancelText="取消"
        okButtonProps={{ danger: reviewAction === 'reject' }}
        confirmLoading={reviewMutation.isPending}
        destroyOnHidden
      >
        {selected ? (
          <div>
            <div className="detail-row">
              <span>提现单号</span>
              <strong className="mono-text">{selected.withdrawalNo}</strong>
            </div>
            <div className="detail-row">
              <span>提现金额</span>
              <strong>¥{formatMoney(selected.amount)}</strong>
            </div>
            <div className="detail-row">
              <span>用户</span>
              <strong>{selected.username || '—'}（ID {selected.userId}）</strong>
            </div>
            <div style={{ marginTop: 16 }}>
              <div className="muted-text" style={{ marginBottom: 8 }}>
                {reviewAction === 'reject' ? '驳回原因（必填）' : '审核备注（选填）'}
              </div>
              <Input.TextArea
                rows={3}
                maxLength={255}
                showCount
                value={reviewRemark}
                onChange={(event) => setReviewRemark(event.target.value)}
                placeholder={
                  reviewAction === 'reject'
                    ? '请说明驳回原因，用户会在提现记录中看到'
                    : '可填写审核备注'
                }
              />
            </div>
            <p className="muted-text" style={{ marginTop: 14, lineHeight: 1.7 }}>
              {reviewAction === 'approve'
                ? '通过后系统会自动发起打款；微信零钱提现需用户在微信内确认收款。'
                : '驳回后冻结资金会立即退回用户可用余额。'}
            </p>
          </div>
        ) : null}
      </Modal>
    </>
  )
}
