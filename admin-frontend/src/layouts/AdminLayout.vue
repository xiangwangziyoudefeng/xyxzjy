<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, ArrowLeft, Bell, Box, ChatLineRound, Collection, DataAnalysis, Document, Fold, Goods, List, Menu, Setting, TrendCharts, User, UserFilled } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import BrandLogo from '@/components/BrandLogo.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const collapsed = ref(false)
const mobileOpen = ref(false)
const title = computed(() => String(route.meta.title || '管理系统'))
const adminName = computed(() => auth.user?.nickname || '平台管理员')
const adminRole = computed(() => auth.user?.role === 'ADMIN' ? '超级管理员' : '平台管理账号')

const menu = [
  { path: '/dashboard', label: '数据看板', icon: DataAnalysis },
  { path: '/users', label: '用户管理', icon: User },
  { path: '/goods', label: '商品管理', icon: Goods },
  { path: '/orders', label: '订单管理', icon: Document },
  { path: '/categories', label: '分类管理', icon: Collection },
  { path: '/reviews', label: '评论管理', icon: ChatLineRound },
  { path: '/analytics', label: '数据分析', icon: TrendCharts },
  { path: '/settings', label: '系统设置', icon: Setting },
  { path: '/reports', label: '举报管理', icon: Box },
  { path: '/notices', label: '公告管理', icon: Bell },
  { path: '/admins', label: '管理员管理', icon: UserFilled },
  { path: '/logs', label: '操作日志', icon: List },
  { path: '/system', label: '系统信息', icon: Setting },
]

function logout() {
  auth.logout()
  void router.replace('/login')
}

function accountCommand(command: string) {
  if (command === 'profile') void router.push('/profile')
  if (command === 'logout') logout()
}
</script>

<template>
  <div class="admin-shell" :class="{ collapsed, 'mobile-open': mobileOpen }">
    <aside class="admin-sidebar">
      <RouterLink class="admin-brand" to="/dashboard" aria-label="Campus Market 管理后台首页">
        <span class="brand-logo-wrap"><BrandLogo variant="compact" :size="collapsed ? 38 : 46" /></span>
        <span class="brand-meta">
          <strong class="brand-name">Campus Market</strong>
          <span class="brand-title">管理后台</span>
          <small class="brand-subtitle">ADMIN CONSOLE</small>
        </span>
      </RouterLink>
      <nav>
        <span class="menu-group-title">工作台</span>
        <RouterLink v-for="item in menu" :key="item.path" :to="item.path" @click="mobileOpen = false">
          <ElIcon><component :is="item.icon" /></ElIcon><span>{{ item.label }}</span>
        </RouterLink>
      </nav>
      <a class="back-to-site" href="http://localhost:5173"><ElIcon><ArrowLeft /></ElIcon><span>返回用户端</span></a>
    </aside>
    <button v-if="mobileOpen" class="sidebar-mask" aria-label="关闭菜单" @click="mobileOpen = false"></button>
    <section class="admin-main">
      <header class="admin-topbar">
        <button class="collapse-button desktop-only" type="button" @click="collapsed = !collapsed"><ElIcon><Fold /></ElIcon></button>
        <button class="collapse-button mobile-only" type="button" @click="mobileOpen = true"><ElIcon><Menu /></ElIcon></button>
        <div class="breadcrumb"><small>Campus Market /</small><strong>{{ title }}</strong></div>
        <ElDropdown class="topbar-user" trigger="click" @command="accountCommand">
          <div class="topbar-account" role="button" tabindex="0" aria-label="打开管理员账户菜单">
            <span class="admin-avatar"><ElIcon><UserFilled /></ElIcon></span>
            <div class="admin-identity"><strong>{{ adminName }}</strong><small>{{ adminRole }}</small></div>
            <ElIcon class="account-chevron"><ArrowDown /></ElIcon>
          </div>
          <template #dropdown><ElDropdownMenu><ElDropdownItem command="profile">个人中心</ElDropdownItem><ElDropdownItem command="logout" divided>退出登录</ElDropdownItem></ElDropdownMenu></template>
        </ElDropdown>
      </header>
      <main class="admin-content"><RouterView /></main>
    </section>
  </div>
</template>
