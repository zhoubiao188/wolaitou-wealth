import { useEffect, useState } from 'react'
import {
  App,
  Avatar,
  Button,
  Drawer,
  Input,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag
} from 'antd'
import type { TableProps } from 'antd'
import { ReloadOutlined, SearchOutlined } from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import dayjs from 'dayjs'
import PageHeader from '@/components/PageHeader'
import { UserStatusTag } from '@/components/StatusTag'
import { userAdminApi } from '@/api/users'
import type { UserProfile } from '@/types'

const ROLE_LABEL: Record<string, string> = {
  ROLE_ADMIN: '管理员',
  ROLE_USER: '普通用户'
}

export default function UsersPage() {
  const [searchTerm, setSearchTerm] = useState('')
  const [keywordInput, setKeywordInput] = useState('')
  const [status, setStatus] = useState<number | undefined>(undefined)
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(10)
  const [selected, setSelected] = useState<UserProfile | null>(null)
  const [selectedRole, setSelectedRole] = useState<string>('ROLE_USER')
  const [drawerOpen, setDrawerOpen] = useState(false)

  const { message } = App.useApp()
  const queryClient = useQueryClient()

  const query = useQuery({
    queryKey: ['admin-users', { searchTerm, status, page, size }],
    queryFn: () => userAdminApi.list({ keyword: searchTerm || undefined, status, page, size })
  })

  const statusMutation = useMutation({
    mutationFn: ({ id, next }: { id: number; next: number }) => userAdminApi.updateStatus(id, next),
    onSuccess: () => {
      message.success('用户状态已更新')
      queryClient.invalidateQueries({ queryKey: ['admin-users'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  const roleMutation = useMutation({
    mutationFn: ({ id, role }: { id: number; role: string }) => userAdminApi.updateRole(id, role),
    onSuccess: (updated) => {
      message.success('用户角色已更新')
      setSelected(updated)
      queryClient.invalidateQueries({ queryKey: ['admin-users'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (error: Error) => message.error(error.message)
  })

  useEffect(() => {
    if (selected) {
      setSelectedRole(selected.roles?.[0] || 'ROLE_USER')
    }
  }, [selected])

  function openDetail(record: UserProfile) {
    setSelected(record)
    setDrawerOpen(true)
  }

  const columns: TableProps<UserProfile>['columns'] = [
    {
      title: '用户',
      dataIndex: 'username',
      width: 220,
      render: (_value, record) => (
        <div className="product-cell">
          <Avatar size={34} style={{ background: record.status === 0 ? '#0e5c4a' : '#9a8f7f', fontSize: 13 }}>
            {record.username.slice(0, 1).toUpperCase()}
          </Avatar>
          <div className="product-cell__text">
            <strong>{record.username}</strong>
            <span>{record.email || '未填写邮箱'}</span>
          </div>
        </div>
      )
    },
    {
      title: '手机号',
      dataIndex: 'phone',
      width: 115,
      render: (value: string) => <span className="mono-text">{value || '—'}</span>
    },
    {
      title: '角色',
      dataIndex: 'roles',
      width: 95,
      render: (roles: string[]) => (
        <Space size={4} wrap>
          {roles?.map((role) => (
            <Tag key={role} color={role === 'ROLE_ADMIN' ? 'gold' : 'green'}>
              {ROLE_LABEL[role] || role}
            </Tag>
          ))}
        </Space>
      )
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 85,
      render: (value: number) => <UserStatusTag status={value} />
    },
    {
      title: '注册时间',
      dataIndex: 'createdAt',
      width: 135,
      render: (value: string) => <span className="muted-text">{dayjs(value).format('YYYY-MM-DD HH:mm')}</span>
    },
    {
      title: '最近登录',
      dataIndex: 'lastLoginAt',
      width: 135,
      render: (value: string | null) => (
        <span className="muted-text">{value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '从未登录'}</span>
      )
    },
    {
      title: '操作',
      key: 'actions',
      width: 110,
      fixed: 'right',
      render: (_value, record) => (
        <Space size={4}>
          <Button type="link" size="small" onClick={() => openDetail(record)}>
            详情
          </Button>
          <Popconfirm
            title={record.status === 0 ? '冻结该用户？' : '解冻该用户？'}
            description={
              record.status === 0
                ? '冻结后该用户将无法登录平台。'
                : '解冻后该用户可以恢复登录。'
            }
            okText="确认"
            cancelText="取消"
            disabled={record.username === 'admin'}
            onConfirm={() =>
              statusMutation.mutate({ id: record.id, next: record.status === 0 ? 1 : 0 })
            }
          >
            <Button
              type="link"
              size="small"
              danger={record.status === 0}
              disabled={record.username === 'admin'}
            >
              {record.status === 0 ? '冻结' : '解冻'}
            </Button>
          </Popconfirm>
        </Space>
      )
    }
  ]

  return (
    <>
      <PageHeader
        title="用户管理"
        description="查看平台注册用户，调整账户状态与角色权限。"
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
                placeholder="搜索用户名、邮箱或手机号"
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
                value={status}
                options={[
                  { value: 0, label: '正常' },
                  { value: 1, label: '已冻结' }
                ]}
                onChange={(value) => {
                  setStatus(value)
                  setPage(1)
                }}
              />
            </div>
            <div className="table-toolbar__right">
              <span className="muted-text">共 {query.data?.total || 0} 位用户</span>
            </div>
          </div>

          <Table<UserProfile>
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
              showTotal: (total) => `共 ${total} 位用户`,
              onChange: (nextPage, nextSize) => {
                setPage(nextPage)
                setSize(nextSize)
              }
            }}
          />
        </div>
      </div>

      <Drawer
        title="用户详情"
        width={420}
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        destroyOnHidden
      >
        {selected ? (
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 22 }}>
              <Avatar size={54} style={{ background: '#0e5c4a', fontSize: 20 }}>
                {selected.username.slice(0, 1).toUpperCase()}
              </Avatar>
              <div>
                <div style={{ fontSize: 18, fontWeight: 600 }}>{selected.username}</div>
                <div className="muted-text">用户 ID · {selected.id}</div>
              </div>
            </div>

            <div className="detail-row">
              <span>邮箱</span>
              <strong>{selected.email || '—'}</strong>
            </div>
            <div className="detail-row">
              <span>手机号</span>
              <strong>{selected.phone || '—'}</strong>
            </div>
            <div className="detail-row">
              <span>账户状态</span>
              <strong>
                <UserStatusTag status={selected.status} />
              </strong>
            </div>
            <div className="detail-row">
              <span>注册时间</span>
              <strong>{dayjs(selected.createdAt).format('YYYY-MM-DD HH:mm')}</strong>
            </div>
            <div className="detail-row">
              <span>最近登录</span>
              <strong>{selected.lastLoginAt ? dayjs(selected.lastLoginAt).format('YYYY-MM-DD HH:mm') : '从未登录'}</strong>
            </div>

            <div className="drawer-section-title">角色权限</div>
            <Select
              style={{ width: '100%' }}
              value={selectedRole}
              disabled={selected.username === 'admin'}
              options={[
                { value: 'ROLE_USER', label: '普通用户 · 仅访问用户端' },
                { value: 'ROLE_ADMIN', label: '管理员 · 可访问运营后台' }
              ]}
              onChange={setSelectedRole}
            />
            {selected.username === 'admin' ? (
              <p className="muted-text" style={{ marginTop: 8 }}>
                内置管理员账户的角色不可修改。
              </p>
            ) : null}

            <div className="drawer-actions" style={{ marginTop: 24 }}>
              <Button onClick={() => setDrawerOpen(false)}>关闭</Button>
              <Button
                type="primary"
                disabled={selected.username === 'admin'}
                loading={roleMutation.isPending}
                onClick={() => roleMutation.mutate({ id: selected.id, role: selectedRole })}
              >
                保存角色
              </Button>
            </div>
          </div>
        ) : null}
      </Drawer>
    </>
  )
}
