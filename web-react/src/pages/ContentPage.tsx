import { useMemo, useState } from 'react'
import {
  App,
  AutoComplete,
  Button,
  Drawer,
  Form,
  Input,
  InputNumber,
  Popconfirm,
  Space,
  Switch,
  Table,
  Tabs,
  Tag
} from 'antd'
import type { TableProps } from 'antd'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import PageHeader from '@/components/PageHeader'
import { contentAdminApi } from '@/api/contents'
import type { Banner, BannerPayload, HelpArticle, HelpPayload } from '@/types'

export default function ContentPage() {
  const [tab, setTab] = useState<'banners' | 'help'>('banners')

  const [bannerDrawerOpen, setBannerDrawerOpen] = useState(false)
  const [editingBanner, setEditingBanner] = useState<Banner | null>(null)
  const [bannerForm] = Form.useForm<BannerPayload>()

  const [helpDrawerOpen, setHelpDrawerOpen] = useState(false)
  const [editingHelp, setEditingHelp] = useState<HelpArticle | null>(null)
  const [helpForm] = Form.useForm<HelpPayload>()

  const { message } = App.useApp()
  const queryClient = useQueryClient()

  const bannerQuery = useQuery({
    queryKey: ['admin-banners'],
    queryFn: contentAdminApi.banners
  })

  const helpQuery = useQuery({
    queryKey: ['admin-help'],
    queryFn: contentAdminApi.help
  })

  const categoryOptions = useMemo(() => {
    const categories = Array.from(new Set((helpQuery.data || []).map((item) => item.category)))
    return categories.map((value) => ({ value }))
  }, [helpQuery.data])

  const bannerSaveMutation = useMutation({
    mutationFn: (payload: BannerPayload) =>
      editingBanner
        ? contentAdminApi.updateBanner(editingBanner.id, payload)
        : contentAdminApi.createBanner(payload),
    onSuccess: () => {
      message.success(editingBanner ? '轮播图已更新' : '轮播图已创建')
      setBannerDrawerOpen(false)
      setEditingBanner(null)
      bannerForm.resetFields()
      queryClient.invalidateQueries({ queryKey: ['admin-banners'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const bannerToggleMutation = useMutation({
    mutationFn: ({ record, enabled }: { record: Banner; enabled: boolean }) =>
      contentAdminApi.updateBanner(record.id, toBannerPayload(record, enabled)),
    onSuccess: () => {
      message.success('轮播图状态已更新')
      queryClient.invalidateQueries({ queryKey: ['admin-banners'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const bannerDeleteMutation = useMutation({
    mutationFn: (id: number) => contentAdminApi.removeBanner(id),
    onSuccess: () => {
      message.success('轮播图已删除')
      queryClient.invalidateQueries({ queryKey: ['admin-banners'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const helpSaveMutation = useMutation({
    mutationFn: (payload: HelpPayload) =>
      editingHelp ? contentAdminApi.updateHelp(editingHelp.id, payload) : contentAdminApi.createHelp(payload),
    onSuccess: () => {
      message.success(editingHelp ? '帮助内容已更新' : '帮助内容已创建')
      setHelpDrawerOpen(false)
      setEditingHelp(null)
      helpForm.resetFields()
      queryClient.invalidateQueries({ queryKey: ['admin-help'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const helpToggleMutation = useMutation({
    mutationFn: ({ record, enabled }: { record: HelpArticle; enabled: boolean }) =>
      contentAdminApi.updateHelp(record.id, toHelpPayload(record, enabled)),
    onSuccess: () => {
      message.success('帮助内容状态已更新')
      queryClient.invalidateQueries({ queryKey: ['admin-help'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const helpDeleteMutation = useMutation({
    mutationFn: (id: number) => contentAdminApi.removeHelp(id),
    onSuccess: () => {
      message.success('帮助内容已删除')
      queryClient.invalidateQueries({ queryKey: ['admin-help'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  function toBannerPayload(record: Banner, enabled: boolean): BannerPayload {
    return {
      title: record.title,
      subtitle: record.subtitle || undefined,
      imageUrl: record.imageUrl || undefined,
      linkUrl: record.linkUrl || undefined,
      tag: record.tag || undefined,
      sortOrder: record.sortOrder,
      enabled
    }
  }

  function toHelpPayload(record: HelpArticle, enabled: boolean): HelpPayload {
    return {
      category: record.category,
      question: record.question,
      answer: record.answer,
      sortOrder: record.sortOrder,
      enabled
    }
  }

  function openBannerCreate() {
    setEditingBanner(null)
    bannerForm.resetFields()
    bannerForm.setFieldsValue({ sortOrder: 0, enabled: true })
    setBannerDrawerOpen(true)
  }

  function openBannerEdit(record: Banner) {
    setEditingBanner(record)
    bannerForm.setFieldsValue({
      title: record.title,
      subtitle: record.subtitle || undefined,
      imageUrl: record.imageUrl || undefined,
      linkUrl: record.linkUrl || undefined,
      tag: record.tag || undefined,
      sortOrder: record.sortOrder,
      enabled: record.enabled
    })
    setBannerDrawerOpen(true)
  }

  function openHelpCreate() {
    setEditingHelp(null)
    helpForm.resetFields()
    helpForm.setFieldsValue({ sortOrder: 0, enabled: true })
    setHelpDrawerOpen(true)
  }

  function openHelpEdit(record: HelpArticle) {
    setEditingHelp(record)
    helpForm.setFieldsValue({
      category: record.category,
      question: record.question,
      answer: record.answer,
      sortOrder: record.sortOrder,
      enabled: record.enabled
    })
    setHelpDrawerOpen(true)
  }

  const bannerColumns: TableProps<Banner>['columns'] = [
    {
      title: '预览',
      dataIndex: 'imageUrl',
      width: 100,
      render: (value: string | null, record) =>
        value ? (
          <img
            src={value}
            alt={record.title}
            style={{ width: 96, height: 54, objectFit: 'cover', borderRadius: 8, background: '#0b3d32' }}
          />
        ) : (
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              width: 96,
              height: 54,
              borderRadius: 8,
              background: 'linear-gradient(135deg,#0b3d32,#176a55)',
              color: '#f3e7d1',
              fontSize: 10
            }}
          >
            {record.tag || 'BANNER'}
          </div>
        )
    },
    {
      title: '标题',
      dataIndex: 'title',
      width: 240,
      render: (value: string, record) => (
        <div>
          <div style={{ fontWeight: 500 }}>{value}</div>
          <span className="muted-text">{record.subtitle || '—'}</span>
        </div>
      )
    },
    {
      title: '标签',
      dataIndex: 'tag',
      width: 90,
      render: (value: string | null) => (value ? <Tag color="gold">{value}</Tag> : <span className="muted-text">—</span>)
    },
    {
      title: '跳转链接',
      dataIndex: 'linkUrl',
      width: 160,
      render: (value: string | null) => <span className="mono-text">{value || '—'}</span>
    },
    {
      title: '排序',
      dataIndex: 'sortOrder',
      width: 60
    },
    {
      title: '启用',
      dataIndex: 'enabled',
      width: 75,
      render: (value: boolean, record) => (
        <Switch
          size="small"
          checked={value}
          loading={bannerToggleMutation.isPending}
          onChange={(checked) => bannerToggleMutation.mutate({ record, enabled: checked })}
        />
      )
    },
    {
      title: '操作',
      key: 'actions',
      width: 110,
      render: (_value, record) => (
        <Space size={4}>
          <Button type="link" size="small" onClick={() => openBannerEdit(record)}>
            编辑
          </Button>
          <Popconfirm
            title="删除该轮播图？"
            okText="删除"
            cancelText="取消"
            okButtonProps={{ danger: true }}
            onConfirm={() => bannerDeleteMutation.mutate(record.id)}
          >
            <Button type="link" size="small" danger>
              删除
            </Button>
          </Popconfirm>
        </Space>
      )
    }
  ]

  const helpColumns: TableProps<HelpArticle>['columns'] = [
    {
      title: '分类',
      dataIndex: 'category',
      width: 120,
      render: (value: string) => <Tag color="green">{value}</Tag>
    },
    {
      title: '问题',
      dataIndex: 'question',
      width: 360,
      render: (value: string) => <span style={{ fontWeight: 500 }}>{value}</span>
    },
    {
      title: '答案摘要',
      dataIndex: 'answer',
      ellipsis: true,
      render: (value: string) => <span className="muted-text">{value}</span>
    },
    {
      title: '排序',
      dataIndex: 'sortOrder',
      width: 60
    },
    {
      title: '启用',
      dataIndex: 'enabled',
      width: 75,
      render: (value: boolean, record) => (
        <Switch
          size="small"
          checked={value}
          loading={helpToggleMutation.isPending}
          onChange={(checked) => helpToggleMutation.mutate({ record, enabled: checked })}
        />
      )
    },
    {
      title: '操作',
      key: 'actions',
      width: 110,
      fixed: 'right',
      render: (_value, record) => (
        <Space size={4}>
          <Button type="link" size="small" onClick={() => openHelpEdit(record)}>
            编辑
          </Button>
          <Popconfirm
            title="删除该帮助内容？"
            okText="删除"
            cancelText="取消"
            okButtonProps={{ danger: true }}
            onConfirm={() => helpDeleteMutation.mutate(record.id)}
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
        title="内容运营"
        description="维护用户端首页轮播图与帮助中心内容。"
        extra={
          <>
            <Button
              icon={<ReloadOutlined />}
              onClick={() => {
                bannerQuery.refetch()
                helpQuery.refetch()
              }}
            >
              刷新
            </Button>
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={tab === 'banners' ? openBannerCreate : openHelpCreate}
            >
              {tab === 'banners' ? '新建轮播图' : '新建帮助'}
            </Button>
          </>
        }
      />

      <div className="panel-card table-card">
        <div className="panel-card__body">
          <Tabs
            activeKey={tab}
            onChange={(key) => setTab(key as 'banners' | 'help')}
            items={[
              {
                key: 'banners',
                label: `首页轮播图（${bannerQuery.data?.length || 0}）`,
                children: (
                  <Table<Banner>
                    rowKey="id"
                    size="middle"
                    loading={bannerQuery.isLoading || bannerQuery.isFetching}
                    columns={bannerColumns}
                    dataSource={bannerQuery.data || []}
                    pagination={false}
                    scroll={{ x: 860 }}
                  />
                )
              },
              {
                key: 'help',
                label: `帮助中心（${helpQuery.data?.length || 0}）`,
                children: (
                  <Table<HelpArticle>
                    rowKey="id"
                    size="middle"
                    loading={helpQuery.isLoading || helpQuery.isFetching}
                    columns={helpColumns}
                    dataSource={helpQuery.data || []}
                    pagination={{ pageSize: 10, showTotal: (total) => `共 ${total} 条` }}
                    scroll={{ x: 900 }}
                  />
                )
              }
            ]}
          />
        </div>
      </div>

      <Drawer
        title={editingBanner ? '编辑轮播图' : '新建轮播图'}
        width={520}
        open={bannerDrawerOpen}
        onClose={() => setBannerDrawerOpen(false)}
        destroyOnHidden
        extra={
          <Space>
            <Button onClick={() => setBannerDrawerOpen(false)}>取消</Button>
            <Button type="primary" loading={bannerSaveMutation.isPending} onClick={() => bannerForm.submit()}>
              保存
            </Button>
          </Space>
        }
      >
        <Form<BannerPayload>
          form={bannerForm}
          layout="vertical"
          requiredMark={false}
          onFinish={(values) => bannerSaveMutation.mutate(values)}
        >
          <Form.Item name="title" label="标题" rules={[{ required: true, message: '请输入标题' }]}>
            <Input maxLength={128} placeholder="如：稳健理财，从一笔小目标开始" />
          </Form.Item>
          <Form.Item name="subtitle" label="副标题">
            <Input maxLength={255} placeholder="补充说明文案" />
          </Form.Item>
          <Form.Item name="tag" label="标签">
            <Input maxLength={32} placeholder="如：稳健优选、限时活动" />
          </Form.Item>
          <Form.Item name="imageUrl" label="图片地址">
            <Input placeholder="/images/banner-1.svg 或 https://..." />
          </Form.Item>
          <Form.Item name="linkUrl" label="跳转链接">
            <Input placeholder="/products 或 /products?sort=rate_desc" />
          </Form.Item>
          <Space size={24} align="start">
            <Form.Item name="sortOrder" label="排序">
              <InputNumber min={0} precision={0} />
            </Form.Item>
            <Form.Item name="enabled" label="启用" valuePropName="checked">
              <Switch checkedChildren="是" unCheckedChildren="否" />
            </Form.Item>
          </Space>
          <p className="muted-text" style={{ lineHeight: 1.8 }}>
            轮播图会按排序值升序展示。图片建议使用 16:9 或相近比例的浅色插画，避免与深绿色背景冲突。
          </p>
        </Form>
      </Drawer>

      <Drawer
        title={editingHelp ? '编辑帮助内容' : '新建帮助内容'}
        width={560}
        open={helpDrawerOpen}
        onClose={() => setHelpDrawerOpen(false)}
        destroyOnHidden
        extra={
          <Space>
            <Button onClick={() => setHelpDrawerOpen(false)}>取消</Button>
            <Button type="primary" loading={helpSaveMutation.isPending} onClick={() => helpForm.submit()}>
              保存
            </Button>
          </Space>
        }
      >
        <Form<HelpPayload>
          form={helpForm}
          layout="vertical"
          requiredMark={false}
          onFinish={(values) => helpSaveMutation.mutate(values)}
        >
          <Form.Item
            name="category"
            label="问题分类"
            rules={[{ required: true, message: '请输入或选择分类' }]}
          >
            <AutoComplete
              options={categoryOptions}
              placeholder="如：常见问题、购买指南"
              filterOption={(inputValue, option) =>
                String(option?.value || '').toLowerCase().includes(inputValue.toLowerCase())
              }
            />
          </Form.Item>
          <Form.Item name="question" label="问题" rules={[{ required: true, message: '请输入问题' }]}>
            <Input maxLength={255} placeholder="用户会看到的问题标题" />
          </Form.Item>
          <Form.Item name="answer" label="答案" rules={[{ required: true, message: '请输入答案' }]}>
            <Input.TextArea rows={7} placeholder="清晰、简洁地回答问题" />
          </Form.Item>
          <Space size={24} align="start">
            <Form.Item name="sortOrder" label="排序">
              <InputNumber min={0} precision={0} />
            </Form.Item>
            <Form.Item name="enabled" label="启用" valuePropName="checked">
              <Switch checkedChildren="是" unCheckedChildren="否" />
            </Form.Item>
          </Space>
        </Form>
      </Drawer>
    </>
  )
}
