import React from 'react'
import ReactDOM from 'react-dom/client'
import { App as AntApp, ConfigProvider } from 'antd'
import zhCN from 'antd/locale/zh_CN'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { RouterProvider } from 'react-router-dom'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'
import router from './router'
import './styles/global.css'

dayjs.locale('zh-cn')

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
      refetchOnWindowFocus: false
    }
  }
})

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <ConfigProvider
      locale={zhCN}
      theme={{
        token: {
          colorPrimary: '#0e5c4a',
          colorSuccess: '#1f7a5c',
          colorWarning: '#bd8638',
          colorError: '#b4543f',
          colorInfo: '#0e5c4a',
          colorText: '#12231e',
          colorTextSecondary: '#53665e',
          colorBgLayout: '#f3f1ea',
          colorBgContainer: '#fffdf8',
          colorBorderSecondary: 'rgba(18, 35, 30, 0.09)',
          borderRadius: 10,
          fontFamily:
            '"Avenir Next", "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", -apple-system, BlinkMacSystemFont, sans-serif'
        },
        components: {
          Layout: {
            siderBg: '#0b3d32',
            triggerBg: '#092f27',
            headerBg: 'rgba(255, 253, 248, 0.86)',
            bodyBg: '#f3f1ea'
          },
          Menu: {
            darkItemBg: '#0b3d32',
            darkSubMenuItemBg: '#092f27',
            darkItemSelectedBg: '#176a55',
            darkItemSelectedColor: '#f6e3c2',
            darkItemHoverBg: 'rgba(255, 255, 255, 0.06)'
          },
          Table: {
            headerBg: '#f7f3ea',
            headerColor: '#53665e',
            rowHoverBg: '#faf7ef',
            borderColor: 'rgba(18, 35, 30, 0.08)'
          },
          Button: {
            fontWeight: 600,
            primaryShadow: 'none'
          },
          Tabs: {
            inkBarColor: '#0e5c4a',
            itemSelectedColor: '#0e5c4a'
          },
          Tag: {
            borderRadiusSM: 6
          }
        }
      }}
    >
      <AntApp>
        <QueryClientProvider client={queryClient}>
          <RouterProvider router={router} />
        </QueryClientProvider>
      </AntApp>
    </ConfigProvider>
  </React.StrictMode>
)
