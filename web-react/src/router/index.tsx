import { lazy, Suspense, type ReactNode } from 'react'
import { createBrowserRouter, Navigate, Outlet, useLocation } from 'react-router-dom'
import AdminLayout from '@/components/AdminLayout'
import PageFallback from '@/components/PageFallback'
import { useAdminAuth } from '@/stores/auth'

const LoginPage = lazy(() => import('@/pages/LoginPage'))
const DashboardPage = lazy(() => import('@/pages/DashboardPage'))
const UsersPage = lazy(() => import('@/pages/UsersPage'))
const ProductsPage = lazy(() => import('@/pages/ProductsPage'))
const OrdersPage = lazy(() => import('@/pages/OrdersPage'))
const WithdrawalsPage = lazy(() => import('@/pages/WithdrawalsPage'))
const ContentPage = lazy(() => import('@/pages/ContentPage'))
const SystemPage = lazy(() => import('@/pages/SystemPage'))
const NotFoundPage = lazy(() => import('@/pages/NotFoundPage'))

function SuspensePage({ children }: { children: ReactNode }) {
  return <Suspense fallback={<PageFallback />}>{children}</Suspense>
}

function RequireAdmin() {
  const token = useAdminAuth((state) => state.token)
  const user = useAdminAuth((state) => state.user)
  const location = useLocation()

  if (!token) {
    const redirect = encodeURIComponent(location.pathname + location.search)
    return <Navigate to={`/login?redirect=${redirect}`} replace />
  }
  if (!user?.roles?.includes('ROLE_ADMIN')) {
    return <Navigate to="/login?error=forbidden" replace />
  }
  return <Outlet />
}

const router = createBrowserRouter([
  {
    path: '/login',
    element: (
      <SuspensePage>
        <LoginPage />
      </SuspensePage>
    )
  },
  {
    path: '/',
    element: <RequireAdmin />,
    children: [
      {
        element: <AdminLayout />,
        children: [
          { index: true, element: <Navigate to="/dashboard" replace /> },
          {
            path: 'dashboard',
            element: (
              <SuspensePage>
                <DashboardPage />
              </SuspensePage>
            )
          },
          {
            path: 'users',
            element: (
              <SuspensePage>
                <UsersPage />
              </SuspensePage>
            )
          },
          {
            path: 'products',
            element: (
              <SuspensePage>
                <ProductsPage />
              </SuspensePage>
            )
          },
          {
            path: 'orders',
            element: (
              <SuspensePage>
                <OrdersPage />
              </SuspensePage>
            )
          },
          {
            path: 'withdrawals',
            element: (
              <SuspensePage>
                <WithdrawalsPage />
              </SuspensePage>
            )
          },
          {
            path: 'content',
            element: (
              <SuspensePage>
                <ContentPage />
              </SuspensePage>
            )
          },
          {
            path: 'system',
            element: (
              <SuspensePage>
                <SystemPage />
              </SuspensePage>
            )
          },
          {
            path: '*',
            element: (
              <SuspensePage>
                <NotFoundPage />
              </SuspensePage>
            )
          }
        ]
      }
    ]
  }
])

export default router
