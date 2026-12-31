import { lazy, Suspense, type ComponentType } from 'react'
import { createBrowserRouter, Navigate, Outlet, useLocation } from 'react-router-dom'
import PageFallback from '@/components/PageFallback'
import { useAdminAuth } from '@/stores/auth'

function lazyPage(load: () => Promise<{ default: ComponentType }>) {
  const Page = lazy(load)
  return (
    <Suspense fallback={<PageFallback />}>
      <Page />
    </Suspense>
  )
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
  { path: '/login', element: lazyPage(() => import('@/pages/LoginPage')) },
  {
    path: '/',
    element: <RequireAdmin />,
    children: [
      {
        element: lazyPage(() => import('@/components/AdminLayout')),
        children: [
          { index: true, element: <Navigate to="/dashboard" replace /> },
          { path: 'dashboard', element: lazyPage(() => import('@/pages/DashboardPage')) },
          { path: 'users', element: lazyPage(() => import('@/pages/UsersPage')) },
          { path: 'products', element: lazyPage(() => import('@/pages/ProductsPage')) },
          { path: 'orders', element: lazyPage(() => import('@/pages/OrdersPage')) },
          { path: 'withdrawals', element: lazyPage(() => import('@/pages/WithdrawalsPage')) },
          { path: 'content', element: lazyPage(() => import('@/pages/ContentPage')) },
          { path: 'system', element: lazyPage(() => import('@/pages/SystemPage')) },
          { path: '*', element: lazyPage(() => import('@/pages/NotFoundPage')) }
        ]
      }
    ]
  }
])

export default router
