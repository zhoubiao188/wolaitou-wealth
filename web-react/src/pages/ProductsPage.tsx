import { useState } from 'react'
import {
  App,
  Button,
  Col,
  DatePicker,
  Drawer,
  Form,
  Input,
  InputNumber,
  Popconfirm,
  Row,
  Select,
  Space,
  Switch,
  Table,
  Tag
} from 'antd'
import type { TableProps } from 'antd'
import { PlusOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import dayjs, { type Dayjs } from 'dayjs'
import PageHeader from '@/components/PageHeader'
import { ProductStatusTag } from '@/components/StatusTag'
import { productAdminApi } from '@/api/products'
import { formatMoney, rateText } from '@/utils/format'
import type { Product, ProductPayload, ProductStatus } from '@/types'

const STATUS_OPTIONS = [
  { value: 'ON_SALE', label: '在售' },
  { value: 'PRESALE', label: '预售' },
  { value: 'SOLD_OUT', label: '售罄' },
  { value: 'OFF_SHELF', label: '下架' }
]

const RISK_OPTIONS = ['R1 谨慎型', 'R2 稳健型', 'R3 平衡型', 'R4 成长型', 'R5 进取型'].map((value) => ({
  value,
  label: value
}))

const YIELD_OPTIONS = ['固定收益', '非保本浮动收益', '保本浮动收益', '净值型'].map((value) => ({
  value,
  label: value
}))

interface ProductFormValues {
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
  subscriptionStart?: Dayjs | null
  subscriptionEnd?: Dayjs | null
  interestStart?: Dayjs | null
  maturityDate?: Dayjs | null
  featured?: boolean
  status?: string
  description?: string
}

export default function ProductsPage() {
  const [keywordInput, setKeywordInput] = useState('')
  const [searchTerm, setSearchTerm] = useState('')
  const [status, setStatus] = useState<ProductStatus | ''>('')
  const [bank, setBank] = useState('')
  const [bankInput, setBankInput] = useState('')
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(10)

  const [drawerOpen, setDrawerOpen] = useState(false)
  const [editing, setEditing] = useState<Product | null>(null)
  const [form] = Form.useForm<ProductFormValues>()

  const { message } = App.useApp()
  const queryClient = useQueryClient()

  const query = useQuery({
    queryKey: ['admin-products', { searchTerm, status, bank, page, size }],
    queryFn: () =>
      productAdminApi.list({
        keyword: searchTerm || undefined,
        status: status || undefined,
        bank: bank || undefined,
        page,
        size
      })
  })

  const saveMutation = useMutation({
    mutationFn: async (values: ProductFormValues) => {
      const payload: ProductPayload = {
        code: values.code?.trim() || undefined,
        name: values.name.trim(),
        imageUrl: values.imageUrl?.trim() || undefined,
        bank: values.bank.trim(),
        annualRateMin: Number(values.annualRateMin),
        annualRateMax: values.annualRateMax == null ? null : Number(values.annualRateMax),
        yieldType: values.yieldType,
        termDays: Number(values.termDays),
        termLabel: values.termLabel?.trim() || undefined,
        minAmount: Number(values.minAmount),
        stepAmount: Number(values.stepAmount),
        maxAmount: values.maxAmount == null ? null : Number(values.maxAmount),
        riskLevel: values.riskLevel,
        currency: values.currency,
        region: values.region?.trim() || undefined,
        redeemable: values.redeemable,
        earlyTermination: values.earlyTermination,
        purchaseObject: values.purchaseObject,
        subscriptionStart: values.subscriptionStart ? values.subscriptionStart.format('YYYY-MM-DD') : null,
        subscriptionEnd: values.subscriptionEnd ? values.subscriptionEnd.format('YYYY-MM-DD') : null,
        interestStart: values.interestStart ? values.interestStart.format('YYYY-MM-DD') : null,
        maturityDate: values.maturityDate ? values.maturityDate.format('YYYY-MM-DD') : null,
        featured: Boolean(values.featured),
        status: values.status || 'ON_SALE',
        description: values.description?.trim() || undefined
      }
      return editing ? productAdminApi.update(editing.id, payload) : productAdminApi.create(payload)
    },
    onSuccess: () => {
      message.success(editing ? '产品已更新' : '产品已创建')
      setDrawerOpen(false)
      setEditing(null)
      form.resetFields()
      queryClient.invalidateQueries({ queryKey: ['admin-products'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const statusMutation = useMutation({
    mutationFn: ({ id, next }: { id: number; next: ProductStatus }) =>
      productAdminApi.updateStatus(id, next),
    onSuccess: () => {
      message.success('产品状态已更新')
      queryClient.invalidateQueries({ queryKey: ['admin-products'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => productAdminApi.remove(id),
    onSuccess: () => {
      message.success('产品已删除')
      queryClient.invalidateQueries({ queryKey: ['admin-products'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  function openCreate() {
    setEditing(null)
    form.resetFields()
    form.setFieldsValue({
      status: 'ON_SALE',
      featured: false,
      currency: '人民币',
      riskLevel: 'R2 稳健型',
      yieldType: '固定收益',
      termDays: 90,
      minAmount: 10000,
      stepAmount: 1000,
      region: '全国',
      redeemable: '否',
      earlyTermination: '是',
      purchaseObject: '个人'
    })
    setDrawerOpen(true)
  }

  function openEdit(record: Product) {
    setEditing(record)
    form.setFieldsValue({
      code: record.code,
      name: record.name,
      imageUrl: record.imageUrl || undefined,
      bank: record.bank,
      annualRateMin: Number(record.annualRateMin),
      annualRateMax: record.annualRateMax == null ? null : Number(record.annualRateMax),
      yieldType: record.yieldType || undefined,
      termDays: record.termDays,
      termLabel: record.termLabel || undefined,
      minAmount: Number(record.minAmount),
      stepAmount: Number(record.stepAmount),
      maxAmount: record.maxAmount == null ? null : Number(record.maxAmount),
      riskLevel: record.riskLevel || undefined,
      currency: record.currency || '人民币',
      region: record.region || undefined,
      redeemable: record.redeemable || undefined,
      earlyTermination: record.earlyTermination || undefined,
      purchaseObject: record.purchaseObject || undefined,
      subscriptionStart: record.subscriptionStart ? dayjs(record.subscriptionStart) : null,
      subscriptionEnd: record.subscriptionEnd ? dayjs(record.subscriptionEnd) : null,
      interestStart: record.interestStart ? dayjs(record.interestStart) : null,
      maturityDate: record.maturityDate ? dayjs(record.maturityDate) : null,
      featured: Boolean(record.featured),
      status: record.status,
      description: record.description || undefined
    })
    setDrawerOpen(true)
  }

  const columns: TableProps<Product>['columns'] = [
    {
      title: '产品',
      dataIndex: 'name',
      width: 250,
      render: (_value, record) => (
        <div className="product-cell">
          <span className="product-cell__mark">{record.bank.slice(0, 2)}</span>
          <div className="product-cell__text">
            <strong>{record.name}</strong>
            <span>
              {record.bank} · {record.code}
            </span>
          </div>
        </div>
      )
    },
    {
      title: '业绩比较基准',
      key: 'rate',
      width: 120,
      render: (_value, record) => <span className="rate-cell">{rateText(record)}</span>
    },
    {
      title: '期限',
      dataIndex: 'termDays',
      width: 75,
      render: (value: number, record) => <span>{record.termLabel || `${value} 天`}</span>
    },
    {
      title: '起投金额',
      dataIndex: 'minAmount',
      width: 100,
      align: 'right',
      render: (value: number) => <span className="money-text">¥{formatMoney(value, 0)}</span>
    },
    {
      title: '关注 / 销量',
      key: 'attention',
      width: 95,
      render: (_value, record) => (
        <span className="muted-text">
          {record.attentionCount || 0} / {record.salesCount || 0}
        </span>
      )
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (value: ProductStatus, record) => (
        <Select
          size="small"
          value={value}
          style={{ width: 96 }}
          options={STATUS_OPTIONS}
          onChange={(next) => statusMutation.mutate({ id: record.id, next: next as ProductStatus })}
        />
      )
    },
    {
      title: '精选',
      dataIndex: 'featured',
      width: 55,
      render: (value: boolean) => (value ? <Tag color="gold">精选</Tag> : <span className="muted-text">—</span>)
    },
    {
      title: '操作',
      key: 'actions',
      width: 95,
      fixed: 'right',
      render: (_value, record) => (
        <Space size={4}>
          <Button type="link" size="small" onClick={() => openEdit(record)}>
            编辑
          </Button>
          <Popconfirm
            title="删除该产品？"
            description="删除后用户端将无法再访问该产品。"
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
        title="产品管理"
        description="维护理财产品目录、收益信息与上架状态。"
        extra={
          <>
            <Button icon={<ReloadOutlined />} loading={query.isFetching} onClick={() => query.refetch()}>
              刷新
            </Button>
            <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
              新建产品
            </Button>
          </>
        }
      />

      <div className="panel-card table-card">
        <div className="panel-card__body">
          <div className="table-toolbar">
            <div className="table-toolbar__left">
              <Input
                allowClear
                prefix={<SearchOutlined style={{ color: '#8a978f' }} />}
                placeholder="搜索产品名称、银行或编码"
                value={keywordInput}
                onChange={(event) => setKeywordInput(event.target.value)}
                onPressEnter={() => {
                  setSearchTerm(keywordInput.trim())
                  setPage(1)
                }}
              />
              <Input
                allowClear
                placeholder="发行银行（精确）"
                style={{ width: 150 }}
                value={bankInput}
                onChange={(event) => setBankInput(event.target.value)}
                onPressEnter={() => {
                  setBank(bankInput.trim())
                  setPage(1)
                }}
              />
              <Select
                allowClear
                placeholder="全部状态"
                style={{ width: 120 }}
                value={status || undefined}
                options={STATUS_OPTIONS}
                onChange={(value) => {
                  setStatus((value as ProductStatus) || '')
                  setPage(1)
                }}
              />
              <Button
                onClick={() => {
                  setSearchTerm(keywordInput.trim())
                  setBank(bankInput.trim())
                  setPage(1)
                }}
              >
                筛选
              </Button>
            </div>
            <div className="table-toolbar__right">
              <span className="muted-text">共 {query.data?.total || 0} 款产品</span>
            </div>
          </div>

          <Table<Product>
            rowKey="id"
            size="middle"
            loading={query.isLoading || query.isFetching}
            columns={columns}
            dataSource={query.data?.items || []}
            scroll={{ x: 900 }}
            pagination={{
              current: page,
              pageSize: size,
              total: query.data?.total || 0,
              showSizeChanger: true,
              showTotal: (total) => `共 ${total} 款产品`,
              onChange: (nextPage, nextSize) => {
                setPage(nextPage)
                setSize(nextSize)
              }
            }}
          />
        </div>
      </div>

      <Drawer
        title={editing ? '编辑产品' : '新建产品'}
        width={720}
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        destroyOnHidden
        extra={
          <Space>
            <Button onClick={() => setDrawerOpen(false)}>取消</Button>
            <Button type="primary" loading={saveMutation.isPending} onClick={() => form.submit()}>
              保存产品
            </Button>
          </Space>
        }
      >
        <Form<ProductFormValues>
          form={form}
          layout="vertical"
          className="drawer-form"
          requiredMark={false}
          onFinish={(values) => saveMutation.mutate(values)}
        >
          <div className="drawer-section-title" style={{ paddingTop: 0, borderTop: 0 }}>
            基础信息
          </div>
          <Row gutter={16}>
            <Col span={16}>
              <Form.Item
                name="name"
                label="产品名称"
                rules={[{ required: true, message: '请输入产品名称' }]}
              >
                <Input placeholder="如：稳盈 90 天" maxLength={128} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="code" label="产品编码">
                <Input placeholder="留空自动生成" maxLength={32} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="bank" label="发行银行" rules={[{ required: true, message: '请输入发行银行' }]}>
                <Input placeholder="如：招商银行" maxLength={64} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="riskLevel" label="风险等级">
                <Select options={RISK_OPTIONS} placeholder="选择风险等级" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="yieldType" label="收益类型">
                <Select options={YIELD_OPTIONS} placeholder="选择收益类型" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="currency" label="币种">
                <Select
                  options={[
                    { value: '人民币', label: '人民币' },
                    { value: '美元', label: '美元' },
                    { value: '港币', label: '港币' }
                  ]}
                />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="region" label="发行地区">
                <Input placeholder="如：全国" maxLength={32} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="purchaseObject" label="发行对象">
                <Select
                  options={['个人', '新客', '高净值客户', '机构'].map((value) => ({ value, label: value }))}
                  allowClear
                />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="status" label="上架状态">
                <Select options={STATUS_OPTIONS} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="featured" label="首页精选" valuePropName="checked">
                <Switch checkedChildren="是" unCheckedChildren="否" />
              </Form.Item>
            </Col>
          </Row>

          <div className="drawer-section-title">收益与期限</div>
          <Row gutter={16}>
            <Col span={8}>
              <Form.Item
                name="annualRateMin"
                label="最低年化（%）"
                rules={[{ required: true, message: '请输入最低年化' }]}
              >
                <InputNumber min={0} max={100} precision={2} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="annualRateMax" label="最高年化（%）">
                <InputNumber min={0} max={100} precision={2} style={{ width: '100%' }} placeholder="单一时留空" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="termDays" label="期限（天）" rules={[{ required: true, message: '请输入期限' }]}>
                <InputNumber min={1} max={3650} precision={0} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="termLabel" label="期限文案">
                <Input placeholder="如：90天、3个月" maxLength={32} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="minAmount" label="起投金额（元）" rules={[{ required: true, message: '请输入起投金额' }]}>
                <InputNumber min={0.01} precision={2} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="stepAmount" label="递增金额（元）" rules={[{ required: true, message: '请输入递增金额' }]}>
                <InputNumber min={0.01} precision={2} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="maxAmount" label="单笔上限（元）">
                <InputNumber min={0} precision={2} style={{ width: '100%' }} placeholder="不限制则留空" />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="redeemable" label="客户可赎回">
                <Select options={[{ value: '是', label: '是' }, { value: '否', label: '否' }]} />
              </Form.Item>
            </Col>
            <Col span={8}>
              <Form.Item name="earlyTermination" label="银行可提前终止">
                <Select options={[{ value: '是', label: '是' }, { value: '否', label: '否' }]} />
              </Form.Item>
            </Col>
          </Row>

          <div className="drawer-section-title">关键日期</div>
          <Row gutter={16}>
            <Col span={12}>
              <Form.Item name="subscriptionStart" label="申购开始日">
                <DatePicker style={{ width: '100%' }} format="YYYY-MM-DD" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="subscriptionEnd" label="申购截止日">
                <DatePicker style={{ width: '100%' }} format="YYYY-MM-DD" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="interestStart" label="起息日">
                <DatePicker style={{ width: '100%' }} format="YYYY-MM-DD" />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item name="maturityDate" label="产品到期日">
                <DatePicker style={{ width: '100%' }} format="YYYY-MM-DD" />
              </Form.Item>
            </Col>
          </Row>

          <div className="drawer-section-title">展示信息</div>
          <Form.Item name="imageUrl" label="产品图片地址">
            <Input placeholder="https://... 或 /images/..." />
          </Form.Item>
          <Form.Item name="description" label="产品说明">
            <Input.TextArea rows={4} maxLength={1000} showCount placeholder="向用户介绍产品策略与风险特征" />
          </Form.Item>
        </Form>
      </Drawer>
    </>
  )
}
