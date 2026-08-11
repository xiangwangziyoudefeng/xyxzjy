import { createRouter, createWebHistory } from 'vue-router'
import AdminLayout from '@/layouts/AdminLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    {
      path: '/',
      component: AdminLayout,
      meta: { requiresAdmin: true },
      children: [
        { path: '', redirect: '/dashboard' },
        { path: 'dashboard', name: 'dashboard', component: () => import('@/views/DashboardView.vue'), meta: { title: '数据看板' } },
        { path: 'users', name: 'users', component: () => import('@/views/UsersView.vue'), meta: { title: '用户管理' } },
        { path: 'goods', name: 'goods', component: () => import('@/views/GoodsView.vue'), meta: { title: '商品管理' } },
        { path: 'orders', name: 'orders', component: () => import('@/views/OrdersView.vue'), meta: { title: '订单管理' } },
        { path: 'categories', name: 'categories', component: () => import('@/views/CategoriesView.vue'), meta: { title: '分类管理' } },
        { path: 'reviews', name: 'reviews', component: () => import('@/views/ReviewsView.vue'), meta: { title: '评论管理' } },
        { path: 'analytics', name: 'analytics', component: () => import('@/views/AnalyticsView.vue'), meta: { title: '数据分析' } },
        { path: 'settings', name: 'settings', component: () => import('@/views/SettingsView.vue'), meta: { title: '系统设置' } },
        { path: 'reports', name: 'reports', component: () => import('@/views/ReportsView.vue'), meta: { title: '举报管理' } },
        { path: 'notices', name: 'notices', component: () => import('@/views/NoticesView.vue'), meta: { title: '公告管理' } },
        { path: 'admins', name: 'admins', component: () => import('@/views/AdministratorsView.vue'), meta: { title: '管理员管理' } },
        { path: 'logs', name: 'logs', component: () => import('@/views/OperationLogsView.vue'), meta: { title: '操作日志' } },
        { path: 'system', name: 'system', component: () => import('@/views/SettingsView.vue'), meta: { title: '系统信息' } },
        { path: 'profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '个人中心' } },
        { path: ':pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue'), meta: { title: '页面不存在' } },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const token = localStorage.getItem('campus-market-admin-token')
  let role = ''
  try { role = (JSON.parse(localStorage.getItem('campus-market-admin-user') || 'null') as { role?: string } | null)?.role || '' } catch { role = '' }
  if (to.meta.requiresAdmin && (!token || role !== 'ADMIN')) return { name: 'login', query: { redirect: to.fullPath } }
  if (to.name === 'login' && token && role === 'ADMIN') return { name: 'dashboard' }
  return true
})

export default router
