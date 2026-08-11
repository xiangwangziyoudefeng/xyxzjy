<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'

import { useUserStore } from '@/stores/user'
import { resolveImageUrl } from '@/utils/image'
import BrandLogo from '@/components/BrandLogo.vue'

const router = useRouter()
const userStore = useUserStore()
const mobileOpen = ref(false)
const headerAvatarFailed = ref(false)
const headerAvatarSrc = computed(() => resolveImageUrl(userStore.user?.avatarUrl))
watch(() => userStore.user?.avatarUrl, () => { headerAvatarFailed.value = false })

function logout() {
  userStore.logout()
  router.push('/login')
}

function closeMenu() {
  mobileOpen.value = false
}
</script>

<template>
  <div class="app-layout">
    <header class="app-header">
      <div class="header-inner">
        <RouterLink class="brand" to="/" @click="closeMenu">
          <BrandLogo :size="42" />
        </RouterLink>
        <button class="mobile-menu-button" type="button" aria-label="打开导航" @click="mobileOpen = !mobileOpen">
          <span></span><span></span><span></span>
        </button>
        <nav :class="{ open: mobileOpen }" aria-label="主导航" @click="closeMenu">
          <RouterLink to="/">首页</RouterLink>
          <RouterLink to="/goods#categories">商品分类</RouterLink>
          <RouterLink to="/goods/publish">发布闲置</RouterLink>
          <RouterLink to="/orders">我的订单</RouterLink>
          <RouterLink to="/profile">个人中心</RouterLink>
          <a v-if="userStore.user?.role === 'ADMIN'" class="admin-entry" href="http://localhost:5174">管理后台</a>
          <button v-if="userStore.isAuthenticated" class="header-user" type="button" @click.stop="logout">
            <span class="header-user-avatar"><img v-if="headerAvatarSrc && !headerAvatarFailed" :src="headerAvatarSrc" alt="" @error="headerAvatarFailed = true" /><i v-else>{{ userStore.user?.nickname?.slice(0, 1) || '我' }}</i></span>
            <span>{{ userStore.user?.nickname || '校园用户' }} · 退出</span>
          </button>
          <RouterLink v-else class="login-entry" to="/login">登录 / 注册</RouterLink>
        </nav>
      </div>
    </header>
    <main class="page-container">
      <RouterView />
    </main>
  </div>
</template>
