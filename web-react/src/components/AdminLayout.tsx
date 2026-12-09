import { useState } from 'react'
import { App, Avatar, Dropdown, Layout, Menu, Tag } from 'antd'
import type { MenuProps } from 'antd'
import {
  AppstoreOutlined,
  BellOutlined,
  CloudServerOutlined,
  DashboardOutlined,
  DownOutlined,
  ExportOutlined,
  LogoutOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  PictureOutlined,
  ProfileOutlined,
  TeamOutlined,
  UserOutlined,
  WalletOutlined
} from '@ant-design/icons'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import dayjs from 'dayjs'
import { useAdminAuth } from '@/stores/auth'

const { Header, Sider, Content } = Layout

const PAGE_TITLES: Record<string, string> = {
  '/dashboard': '数据概览',
  '/users': '用户管理',
  '/products': '产品管理',
  '/orders': '订单管理',
  '/withdrawals': '提现审核',
  '/content': '内容运营',
  '/system': '系统状态'
}

export default function AdminLayout() {
  const [collapsed, setCollapsed] = useState(false)
  const location = useLocation()
  const navigate = useNavigate()
  const { modal } = App.useApp()
  const user = useAdminAuth((state) => state.user)
  const logout = useAdminAuth((state) => state.logout)

  const selectedKey = `/${location.pathname.split('/')[1] || 'dashboard'}`
  const pageTitle = PAGE_TITLES[selectedKey] || '运营管理'
  const initial = user?.username?.slice(0, 1).toUpperCase() || 'A'

  const menuItems: MenuProps['items'] = [
    { key: '/dashboard', icon: <DashboardOutlined />, label: '数据概览' },
    { key: '/users', icon: <TeamOutlined />, label: '用户管理' },
    { key: '/products', icon: <AppstoreOutlined />, label: '产品管理' },
    { key: '/orders', icon: <ProfileOutlined />, label: '订单管理' },
    { key: '/withdrawals', icon: <WalletOutlined />, label: '提现审核' },
    { key: '/content', icon: <PictureOutlined />, label: '内容运营' },
    { type: 'divider' },
    { key: '/system', icon: <CloudServerOutlined />, label: '系统状态' },
    { key: 'portal', icon: <ExportOutlined />, label: '访问用户端' }
  ]

  const userMenuItems: MenuProps['items'] = [
    {
      key: 'profile',
      icon: <UserOutlined />,
      label: (
        <div style={{ lineHeight: 1.5 }}>
          <div style={{ fontWeight: 600 }}>{user?.username}</div>
          <div style={{ color: '#8a978f', fontSize: 10 }}>平台管理员</div>
        </div>
      ),
      disabled: true
    },
    { type: 'divider' },
    { key: 'portal', icon: <ExportOutlined />, label: '访问用户端' },
    { key: 'logout', icon: <LogoutOutlined />, label: '退出登录', danger: true }
  ]

  function confirmLogout() {
    modal.confirm({
      title: '退出登录',
      content: '确认退出我来投运营管理后台吗？',
      okText: '退出登录',
      cancelText: '取消',
      okButtonProps: { danger: true },
      onOk: () => {
        logout()
        navigate('/login', { replace: true })
      }
    })
  }

  function handleMenuClick({ key }: { key: string }) {
    if (key === 'portal') {
      window.open('http://localhost:5173', '_blank', 'noopener,noreferrer')
      return
    }
    navigate(key)
  }

  function handleUserMenuClick({ key }: { key: string }) {
    if (key === 'logout') {
      confirmLogout()
    }
    if (key === 'portal') {
      window.open('http://localhost:5173', '_blank', 'noopener,noreferrer')
    }
  }

  return (
    <Layout className="admin-shell">
      <Sider
        className="admin-sider"
        width={248}
        collapsedWidth={80}
        collapsible
        collapsed={collapsed}
        trigger={null}
        breakpoint="lg"
        onBreakpoint={(broken) => setCollapsed(broken)}
      >
        <div className="admin-brand">
          <svg className="admin-brand__mark" viewBox="0 0 44 44" aria-hidden="true">
            <rect width="44" height="44" rx="13" fill="#f3e7d1" />
            <path
              d="M11 14.5l5.2 15.2 5.8-11 5.8 11L33 14.5"
              fill="none"
              stroke="#0b3d32"
              strokeWidth="2.4"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
          {!collapsed ? (
            <div className="admin-brand__text">
              <strong>我来投</strong>
              <small>WLT ADMIN CONSOLE</small>
            </div>
          ) : null}
        </div>

        <Menu
          className="admin-menu"
          theme="dark"
          mode="inline"
          selectedKeys={[selectedKey]}
          items={menuItems}
          onClick={handleMenuClick}
        />

        {!collapsed ? (
          <div className="admin-sider-foot">
            <strong>WLT Admin · v2.0.0</strong>
            Spring Boot 3.5 · Spring Cloud 2025
          </div>
        ) : null}
      </Sider>

      <Layout>
        <Header className="admin-header">
          <div className="admin-header__left">
            <button
              type="button"
              className="collapse-btn"
              aria-label={collapsed ? '展开侧边栏' : '收起侧边栏'}
              onClick={() => setCollapsed((value) => !value)}
            >
              {collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
            </button>
            <div className="admin-header__crumb">
              <span>WLT OPERATIONS / {selectedKey.replace('/', '').toUpperCase()}</span>
              <strong>{pageTitle}</strong>
            </div>
          </div>

          <div className="admin-header__right">
            <span className="header-status">服务运行中</span>
            <span className="header-date">{dayjs().format('YYYY年MM月DD日 dddd')}</span>
            <Tag color="gold" style={{ marginInlineEnd: 0 }}>
              演示环境
            </Tag>
            <Dropdown menu={{ items: userMenuItems, onClick: handleUserMenuClick }} trigger={['click']}>
              <div className="header-user">
                <Avatar size={28} style={{ background: '#0e5c4a', fontSize: 12 }}>
                  {initial}
                </Avatar>
                <span className="header-user__name">{user?.username}</span>
                <DownOutlined style={{ fontSize: 9, color: '#8a978f' }} />
              </div>
            </Dropdown>
          </div>
        </Header>

        <Content className="admin-content">
          <div className="page-container">
            <Outlet />
          </div>
        </Content>
      </Layout>
    </Layout>
  )
}
