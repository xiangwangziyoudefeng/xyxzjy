import { createRouter, createWebHashHistory } from 'vue-router'
import { isDemoMode } from '@/config/runtime'

const router = createRouter({
  history: createWebHashHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', name: 'home', component: () => import('@/views/Home.vue') },
    { path: '/goods', name: 'goods-list', component: () => import('@/views/GoodsListView.vue') },
    { path: '/goods/publish', name: 'goods-publish', component: () => import('@/views/CreateGoods.vue'), meta: { requiresAuth: true } },
    { path: '/goods/:id/edit', name: 'goods-edit', component: () => import('@/views/GoodsFormView.vue'), meta: { requiresAuth: true } },
    { path: '/goods/:id', name: 'goods-detail', component: () => import('@/views/GoodsDetail.vue') },
    { path: '/orders', name: 'order-list', component: () => import('@/views/OrderList.vue'), meta: { requiresAuth: true } },
    { path: '/orders/:id', name: 'order-detail', component: () => import('@/views/OrderDetailView.vue'), meta: { requiresAuth: true } },
    { path: '/chat', name: 'chat', component: () => import('@/views/Chat.vue'), meta: { requiresAuth: true } },
    { path: '/chat/:userId', name: 'chat-conversation', component: () => import('@/views/Chat.vue'), meta: { requiresAuth: true } },
    { path: '/admin', name: 'admin', component: () => import('@/views/AdminView.vue'), meta: { requiresAuth: true, requiresAdmin: true } },
    { path: '/login', name: 'login', component: () => import('@/views/Login.vue') },
    { path: '/register', name: 'register', component: () => import('@/views/Register.vue') },
    { path: '/profile/goods', name: 'my-goods', component: () => import('@/views/MyGoods.vue'), meta: { requiresAuth: true } },
    { path: '/profile/favorites', name: 'my-favorites', component: () => import('@/views/FavoriteList.vue'), meta: { requiresAuth: true } },
    {
      path: '/profile',
      name: 'profile',
      component: () => import('@/views/UserCenter.vue'),
      meta: { requiresAuth: true },
    },
    { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue') },
  ],
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const hasToken = Boolean(localStorage.getItem('campus-market-token'))
  if (to.meta.requiresAuth && !hasToken) {
    if (isDemoMode && (to.name === 'goods-publish' || to.name === 'goods-edit')) return true
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin) {
    try {
      const user = JSON.parse(localStorage.getItem('campus-market-user') ?? 'null') as { role?: string } | null
      if (user?.role !== 'ADMIN') return { name: 'goods-list' }
    } catch {
      return { name: 'goods-list' }
    }
  }
  if ((to.name === 'login' || to.name === 'register') && hasToken) {
    return { name: 'goods-list' }
  }
  return true
})

export default router
