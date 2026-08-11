<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <section class="admin-not-found">
    <span>404</span>
    <h1>管理页面不存在</h1>
    <p>该功能地址可能已调整，请从左侧菜单重新选择。</p>
    <div><ElButton type="primary" @click="router.push('/dashboard')">返回数据看板</ElButton><ElButton @click="router.back()">返回上一页</ElButton></div>
  </section>
</template>
