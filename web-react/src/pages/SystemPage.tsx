import { Button, Tag } from 'antd'
import {
  ApiOutlined,
  AppstoreOutlined,
  CloudServerOutlined,
  DatabaseOutlined,
  GatewayOutlined,
  GlobalOutlined,
  ProfileOutlined,
  SafetyCertificateOutlined,
  TeamOutlined
} from '@ant-design/icons'
import PageHeader from '@/components/PageHeader'

const services = [
  {
    name: 'wlt-gateway',
    port: 9000,
    icon: <GatewayOutlined />,
    description: '统一入口、JWT 鉴权、路由转发与 CORS',
    link: 'http://localhost:9000/actuator/health'
  },
  {
    name: 'wlt-registry',
    port: 8761,
    icon: <GlobalOutlined />,
    description: 'Eureka 服务注册与发现中心',
    link: 'http://localhost:8761'
  },
  {
    name: 'wlt-auth-service',
    port: 9001,
    icon: <SafetyCertificateOutlined />,
    description: '登录、注册、短信验证码与 JWT 签发',
    link: 'http://localhost:9001/swagger-ui.html'
  },
  {
    name: 'wlt-user-service',
    port: 9002,
    icon: <TeamOutlined />,
    description: '用户、角色、个人资料与账户状态',
    link: 'http://localhost:9002/swagger-ui.html'
  },
  {
    name: 'wlt-product-service',
    port: 9003,
    icon: <AppstoreOutlined />,
    description: '产品目录、筛选、上下架与销量',
    link: 'http://localhost:9003/swagger-ui.html'
  },
  {
    name: 'wlt-order-service',
    port: 9004,
    icon: <ProfileOutlined />,
    description: '订单、支付、收益与状态流转',
    link: 'http://localhost:9004/swagger-ui.html'
  },
  {
    name: 'wlt-content-service',
    port: 9005,
    icon: <DatabaseOutlined />,
    description: '轮播图与帮助中心内容管理',
    link: 'http://localhost:9005/swagger-ui.html'
  },
  {
    name: 'wlt-admin-service',
    port: 9006,
    icon: <CloudServerOutlined />,
    description: '管理后台 BFF，聚合用户/产品/订单指标',
    link: 'http://localhost:9006/swagger-ui.html'
  }
]

export default function SystemPage() {
  return (
    <>
      <PageHeader
        title="系统状态"
        description="微服务拓扑、技术栈与本地环境入口。"
        extra={<Tag color="green">Spring Cloud 2025.0.3</Tag>}
      />

      <div className="system-grid">
        {services.map((service) => (
          <div className="service-card" key={service.name}>
            <div className="service-card__top">
              <strong>
                <span style={{ marginRight: 6, color: '#0e5c4a' }}>{service.icon}</span>
                {service.name}
              </strong>
              <span className="service-card__port">:{service.port}</span>
            </div>
            <p>{service.description}</p>
            <a href={service.link} target="_blank" rel="noreferrer">
              打开入口 →
            </a>
          </div>
        ))}
      </div>

      <div className="panel-card" style={{ marginTop: 16 }}>
        <div className="panel-card__head">
          <div>
            <h2>架构概览</h2>
            <p>浏览器 → 网关 → 领域微服务 → 独立数据库</p>
          </div>
        </div>
        <div className="panel-card__body">
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))',
              gap: 12,
              alignItems: 'stretch'
            }}
          >
            <div className="service-card">
              <div className="service-card__top">
                <strong>用户端 · Vue 3</strong>
                <span className="service-card__port">:5173</span>
              </div>
              <p>Vue 3.5 + Vite 8 + TypeScript + Pinia + Element Plus，面向投资用户。</p>
            </div>
            <div className="service-card">
              <div className="service-card__top">
                <strong>管理端 · React 19</strong>
                <span className="service-card__port">:5174</span>
              </div>
              <p>React 19 + Vite 8 + Ant Design 6 + TanStack Query + Zustand + ECharts。</p>
            </div>
            <div className="service-card">
              <div className="service-card__top">
                <strong>API 网关</strong>
                <span className="service-card__port">:9000</span>
              </div>
              <p>Spring Cloud Gateway + Eureka + Spring Security JWT 资源服务器。</p>
            </div>
            <div className="service-card">
              <div className="service-card__top">
                <strong>数据层</strong>
                <span className="service-card__port">MySQL 8.4</span>
              </div>
              <p>wlt_user / wlt_product / wlt_order / wlt_content 四个独立 schema，Flyway 管理迁移。</p>
            </div>
          </div>

          <div className="arch-note">
            <strong>演示说明：</strong>
            <br />
            1. 支付流程为模拟支付宝收银台：创建订单 → 生成支付单 → 点击「模拟支付成功」触发回调 → 订单转为已支付。
            <br />
            2. 短信验证码未接入真实供应商，验证码会显示在接口响应与 auth 服务日志中（SMS_EXPOSE_CODE=true）。
            <br />
            3. 内部接口 /internal/** 由 X-Internal-Key 保护，网关不会路由；服务间 Feign 调用自动携带该密钥。
            <br />
            4. 演示账户：admin / admin123（管理员）、demo / user123（普通用户）。
          </div>
        </div>
      </div>

      <div className="panel-card" style={{ marginTop: 16 }}>
        <div className="panel-card__head">
          <div>
            <h2>技术栈</h2>
            <p>当前版本基于 2026 年稳定主线</p>
          </div>
        </div>
        <div className="panel-card__body">
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
            {[
              'Java 17',
              'Spring Boot 3.5.16',
              'Spring Cloud 2025.0.3',
              'Spring Security 6',
              'Spring Data JPA',
              'OpenFeign',
              'Resilience4j',
              'Flyway',
              'MySQL 8.4',
              'Springdoc OpenAPI',
              'Vue 3.5',
              'Vite 8',
              'Pinia 4',
              'Vue Router 5',
              'Element Plus 2.14',
              'React 19',
              'Ant Design 6',
              'TanStack Query 5',
              'Zustand 5',
              'ECharts 6'
            ].map((item) => (
              <Tag key={item}>{item}</Tag>
            ))}
          </div>
          <div style={{ marginTop: 18, display: 'flex', flexWrap: 'wrap', gap: 10 }}>
            <Button type="primary" href="http://localhost:9000/actuator/health" target="_blank">
              网关健康检查
            </Button>
            <Button href="http://localhost:8761" target="_blank" icon={<ApiOutlined />}>
              打开 Eureka 控制台
            </Button>
            <Button href="http://localhost:5173" target="_blank">
              打开用户端
            </Button>
          </div>
        </div>
      </div>
    </>
  )
}
