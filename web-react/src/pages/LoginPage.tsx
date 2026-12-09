import { useEffect, useState } from 'react'
import { App, Alert, Button, Form, Input } from 'antd'
import { ArrowRightOutlined, LockOutlined, UserOutlined } from '@ant-design/icons'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAdminAuth } from '@/stores/auth'

interface LoginValues {
  username: string
  password: string
}

export default function LoginPage() {
  const [form] = Form.useForm<LoginValues>()
  const [loading, setLoading] = useState(false)
  const { message } = App.useApp()
  const token = useAdminAuth((state) => state.token)
  const user = useAdminAuth((state) => state.user)
  const login = useAdminAuth((state) => state.login)
  const navigate = useNavigate()
  const location = useLocation()

  const search = new URLSearchParams(location.search)
  const redirect = search.get('redirect') || '/dashboard'
  const forbidden = search.get('error') === 'forbidden'

  useEffect(() => {
    if (forbidden) {
      message.warning('该账户没有管理后台访问权限，请使用管理员账户登录')
    }
  }, [forbidden, message])

  if (token && user?.roles?.includes('ROLE_ADMIN')) {
    return <Navigate to={redirect} replace />
  }

  async function handleSubmit(values: LoginValues) {
    setLoading(true)
    try {
      await login(values.username.trim(), values.password)
      message.success('欢迎回来，管理员')
      navigate(redirect, { replace: true })
    } catch (error) {
      message.error(error instanceof Error ? error.message : '登录失败，请稍后重试')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="login-page">
      <section className="login-visual">
        <div className="login-visual__brand">
          <svg viewBox="0 0 44 44" aria-hidden="true">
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
          <div>
            <strong>我来投</strong>
            <small>WLT ADMIN CONSOLE</small>
          </div>
        </div>

        <div className="login-visual__copy">
          <p>OPERATIONS · 2026</p>
          <h1>
            让每一份数据，
            <br />
            都指向更好的决策。
          </h1>
          <p>
            用户、产品、订单与内容，一站式运营视图。
            基于 Spring Cloud 微服务架构，实时聚合业务指标。
          </p>
        </div>

        <div className="login-visual__stats">
          <div>
            <strong>8</strong>
            <span>微服务</span>
          </div>
          <div>
            <strong>2025.0</strong>
            <span>Spring Cloud</span>
          </div>
          <div>
            <strong>6</strong>
            <span>运营模块</span>
          </div>
        </div>
        <span className="login-visual__orb" />
      </section>

      <section className="login-form-side">
        <div className="login-card">
          <p className="login-card__eyebrow">ADMIN ACCESS</p>
          <h2>登录运营后台</h2>
          <p>请使用管理员账户登录，普通用户请前往用户端。</p>

          {forbidden ? (
            <Alert
              style={{ marginTop: 18 }}
              type="warning"
              showIcon
              message="当前账户没有后台权限"
              description="请使用 admin 管理员账户登录，或联系平台管理员分配权限。"
            />
          ) : null}

          <Form form={form} className="login-form" layout="vertical" onFinish={handleSubmit} requiredMark={false}>
            <Form.Item
              name="username"
              label="管理员账号"
              rules={[{ required: true, message: '请输入管理员账号' }]}
            >
              <Input size="large" prefix={<UserOutlined style={{ color: '#8a978f' }} />} placeholder="请输入账号" autoComplete="username" />
            </Form.Item>
            <Form.Item
              name="password"
              label="登录密码"
              rules={[{ required: true, message: '请输入登录密码' }]}
            >
              <Input.Password
                size="large"
                prefix={<LockOutlined style={{ color: '#8a978f' }} />}
                placeholder="请输入密码"
                autoComplete="current-password"
              />
            </Form.Item>
            <Form.Item style={{ marginBottom: 0 }}>
              <Button
                type="primary"
                htmlType="submit"
                size="large"
                block
                loading={loading}
                icon={<ArrowRightOutlined />}
                iconPosition="end"
              >
                进入管理后台
              </Button>
            </Form.Item>
          </Form>

          <div className="login-demo">
            <div className="login-demo__title">演示管理员账户</div>
            <button
              type="button"
              onClick={() => form.setFieldsValue({ username: 'admin', password: 'admin123' })}
            >
              admin / admin123
            </button>
            <button
              type="button"
              onClick={() => form.setFieldsValue({ username: 'demo', password: 'user123' })}
            >
              demo / user123（无权限）
            </button>
          </div>

          <p className="login-note">
            本系统为技术演示项目，所有数据均为模拟数据。<br />
            用户端地址：<a href="http://localhost:5173" target="_blank" rel="noreferrer">localhost:5173</a>
          </p>
        </div>
      </section>
    </div>
  )
}
