import { lazy, Suspense, useMemo } from 'react'
import { Alert, Button, Skeleton, Table, Tag, Tooltip } from 'antd'
import type { TableProps } from 'antd'
import {
  AppstoreOutlined,
  ArrowUpOutlined,
  ProfileOutlined,
  ReloadOutlined,
  RiseOutlined,
  TeamOutlined
} from '@ant-design/icons'
import { useQuery } from '@tanstack/react-query'
import dayjs from 'dayjs'
import type { EChartsCoreOption } from 'echarts/core'
import PageHeader from '@/components/PageHeader'
import StatCard from '@/components/StatCard'
import { OrderStatusTag } from '@/components/StatusTag'
import { dashboardApi } from '@/api/dashboard'
import { ORDER_STATUS_LABEL } from '@/utils/format'
import type { DashboardOverview, OrderStatus } from '@/types'

type RecentOrder = DashboardOverview['recentOrders'][number]

const EChart = lazy(() => import('@/components/EChart'))

function DashboardChart({ option }: { option: EChartsCoreOption }) {
  return (
    <div className="panel-card__body">
      <Suspense fallback={<Skeleton.Node active style={{ width: '100%', height: 296 }} />}>
        <EChart option={option} height={296} />
      </Suspense>
    </div>
  )
}

const STATUS_COLORS: Record<OrderStatus, string> = {
  PENDING_PAYMENT: '#bd8638',
  PAID: '#2a6082',
  EARNING: '#0e5c4a',
  COMPLETED: '#98a39d',
  CANCELLED: '#b4543f'
}

export default function DashboardPage() {
  const { data, dataUpdatedAt, isLoading, isError, error, refetch, isFetching } = useQuery({
    queryKey: ['dashboard'],
    queryFn: dashboardApi.overview
  })

  const trendOption = useMemo<EChartsCoreOption>(() => {
    const trend = data?.dailyTrend || []
    return {
      grid: { left: 12, right: 16, top: 28, bottom: 8, containLabel: true },
      tooltip: {
        trigger: 'axis',
        backgroundColor: '#fffdf8',
        borderColor: 'rgba(18,35,30,.12)',
        textStyle: { color: '#12231e', fontSize: 11 }
      },
      legend: {
        top: 0,
        right: 0,
        itemWidth: 8,
        itemHeight: 8,
        textStyle: { color: '#53665e', fontSize: 10 }
      },
      xAxis: {
        type: 'category',
        boundaryGap: true,
        data: trend.map((item) => dayjs(item.date).format('MM-DD')),
        axisLine: { lineStyle: { color: 'rgba(18,35,30,.12)' } },
        axisTick: { show: false },
        axisLabel: { color: '#8a978f', fontSize: 10 }
      },
      yAxis: [
        {
          type: 'value',
          splitLine: { lineStyle: { color: 'rgba(18,35,30,.06)' } },
          axisLabel: { color: '#8a978f', fontSize: 10 }
        },
        {
          type: 'value',
          splitLine: { show: false },
          axisLabel: { color: '#8a978f', fontSize: 10 }
        }
      ],
      series: [
        {
          name: '订单数',
          type: 'line',
          smooth: true,
          symbol: 'circle',
          symbolSize: 6,
          data: trend.map((item) => item.orders),
          lineStyle: { width: 2.4, color: '#0e5c4a' },
          itemStyle: { color: '#0e5c4a', borderColor: '#fffdf8', borderWidth: 2 },
          tooltip: { valueFormatter: (value: number) => `${value} 笔` },
          areaStyle: {
            color: {
              type: 'linear',
              x: 0,
              y: 0,
              x2: 0,
              y2: 1,
              colorStops: [
                { offset: 0, color: 'rgba(14,92,74,.18)' },
                { offset: 1, color: 'rgba(14,92,74,0)' }
              ]
            }
          }
        },
        {
          name: '下单金额',
          type: 'bar',
          yAxisIndex: 1,
          barWidth: 12,
          data: trend.map((item) => Number((item.investment / 10000).toFixed(2))),
          itemStyle: { color: 'rgba(189,134,56,.55)', borderRadius: [4, 4, 0, 0] },
          tooltip: { valueFormatter: (value: number) => `${value} 万元` }
        }
      ]
    }
  }, [data])

  const statusOption = useMemo<EChartsCoreOption>(() => {
    const distribution = data?.orderStatusDistribution || []
    return {
      tooltip: {
        trigger: 'item',
        backgroundColor: '#fffdf8',
        borderColor: 'rgba(18,35,30,.12)',
        textStyle: { color: '#12231e', fontSize: 11 }
      },
      legend: {
        bottom: 0,
        left: 'center',
        itemWidth: 8,
        itemHeight: 8,
        textStyle: { color: '#53665e', fontSize: 10 }
      },
      series: [
        {
          type: 'pie',
          radius: ['52%', '74%'],
          center: ['50%', '43%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: '#fffdf8', borderWidth: 3 },
          label: { show: false },
          data: distribution.map((item) => ({
            name: ORDER_STATUS_LABEL[item.status],
            value: item.count,
            itemStyle: { color: STATUS_COLORS[item.status] }
          }))
        }
      ],
      title: {
        text: String(data?.totalOrders ?? 0),
        subtext: '订单总数',
        left: 'center',
        top: '34%',
        textStyle: { fontFamily: 'Songti SC, serif', fontSize: 28, color: '#12231e', fontWeight: 500 },
        subtextStyle: { fontSize: 10, color: '#8a978f' }
      }
    }
  }, [data])

  const recentColumns: TableProps<RecentOrder>['columns'] = [
    {
      title: '订单号',
      dataIndex: 'orderNo',
      render: (value: string) => <span className="mono-text">{value}</span>
    },
    {
      title: '用户',
      dataIndex: 'username',
      render: (value: string) => <span>{value}</span>
    },
    {
      title: '产品',
      dataIndex: 'productName',
      ellipsis: true
    },
    {
      title: '金额',
      dataIndex: 'amount',
      align: 'right',
      render: (value: number) => <span className="money-text">¥{Number(value).toLocaleString('zh-CN')}</span>
    },
    {
      title: '状态',
      dataIndex: 'status',
      render: (status: OrderStatus) => <OrderStatusTag status={status} />
    },
    {
      title: '时间',
      dataIndex: 'createdAt',
      render: (value: string) => <span className="muted-text">{dayjs(value).format('MM-DD HH:mm')}</span>
    }
  ]

  if (isLoading) {
    return (
      <>
        <PageHeader title="数据概览" description="实时聚合用户、产品与订单核心指标。" />
        <Skeleton active paragraph={{ rows: 12 }} />
      </>
    )
  }

  if (isError || !data) {
    return (
      <>
        <PageHeader title="数据概览" description="实时聚合用户、产品与订单核心指标。" />
        <Alert
          type="error"
          showIcon
          message="数据加载失败"
          description={error instanceof Error ? error.message : '请确认后端服务已启动'}
          action={
            <Button size="small" onClick={() => refetch()}>
              重新加载
            </Button>
          }
        />
      </>
    )
  }

  return (
    <>
      <PageHeader
        title="数据概览"
        description={`平台运营全景 · 数据更新于 ${dayjs(dataUpdatedAt).format('HH:mm:ss')}`}
        extra={
          <>
            <Tag color="green">实时聚合</Tag>
            <Button icon={<ReloadOutlined />} loading={isFetching} onClick={() => refetch()}>
              刷新数据
            </Button>
          </>
        }
      />

      <div className="stat-grid">
        <StatCard
          label="用户总数"
          value={data.totalUsers.toLocaleString('zh-CN')}
          hint={
            <>
              活跃 {data.activeUsers} 人
              <span style={{ marginInline: 6, color: '#d5cec1' }}>|</span>
              今日新增 {data.newUsersToday} 人
            </>
          }
          icon={<TeamOutlined />}
          accent="green"
        />
        <StatCard
          label="产品总数"
          value={data.totalProducts}
          hint={`在售 ${data.onSaleProducts} 款 · 覆盖 16 家银行`}
          icon={<AppstoreOutlined />}
          accent="gold"
        />
        <StatCard
          label="订单总数"
          value={data.totalOrders.toLocaleString('zh-CN')}
          hint={
            <>
              已支付 {data.paidOrders} 笔
              <span style={{ marginInline: 6, color: '#d5cec1' }}>|</span>
              今日 {data.todayOrders} 笔
            </>
          }
          icon={<ProfileOutlined />}
          accent="blue"
        />
        <StatCard
          label="累计投资额"
          value={`¥${Number(data.totalInvestment || 0).toLocaleString('zh-CN')}`}
          hint={
            <>
              <ArrowUpOutlined style={{ color: '#1f7a5c', fontSize: 9 }} /> 今日下单 ¥
              {Number(data.todayInvestment || 0).toLocaleString('zh-CN')}
            </>
          }
          icon={<RiseOutlined />}
          accent="ink"
        />
      </div>

      <div className="dashboard-grid">
        <div className="panel-card">
          <div className="panel-card__head">
            <div>
              <h2>近 7 日订单趋势</h2>
              <p>按创建日期统计全部订单数和下单金额（万元）</p>
            </div>
          </div>
          <DashboardChart option={trendOption} />
        </div>

        <div className="panel-card">
          <div className="panel-card__head">
            <div>
              <h2>订单状态分布</h2>
              <p>当前全部订单的状态构成</p>
            </div>
          </div>
          <DashboardChart option={statusOption} />
        </div>
      </div>

      <div className="dashboard-bottom">
        <div className="panel-card table-card">
          <div className="panel-card__head">
            <div>
              <h2>最近订单</h2>
              <p>最新 6 笔订单动态</p>
            </div>
            <Tag>LIVE</Tag>
          </div>
          <div className="panel-card__body" style={{ paddingTop: 14 }}>
            <Table<RecentOrder>
              rowKey="id"
              size="small"
              columns={recentColumns}
              dataSource={data.recentOrders}
              pagination={false}
              scroll={{ x: 620 }}
            />
          </div>
        </div>

        <div className="panel-card">
          <div className="panel-card__head">
            <div>
              <h2>热门产品</h2>
              <p>按关注度排序的产品表现</p>
            </div>
          </div>
          <div className="panel-card__body">
            <div className="rank-list">
              {data.topProducts.map((product, index) => (
                <div className="rank-item" key={product.id}>
                  <span className="rank-item__index">{String(index + 1).padStart(2, '0')}</span>
                  <div className="rank-item__main">
                    <strong>{product.name}</strong>
                    <span>
                      {product.bank} · {product.termDays} 天 · 销量 {product.salesCount}
                    </span>
                  </div>
                  <Tooltip title="业绩比较基准">
                    <span className="rank-item__value">{Number(product.annualRateMin).toFixed(2)}%</span>
                  </Tooltip>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </>
  )
}
