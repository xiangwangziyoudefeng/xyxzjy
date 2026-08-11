<script setup lang="ts">
import { useRouter } from 'vue-router'
import BrandLogo from '@/components/BrandLogo.vue'

const router = useRouter()
</script>

<template>
  <section class="not-found-page" aria-labelledby="not-found-title">
    <div class="not-found-illustration" aria-hidden="true"><span>4</span><span class="not-found-brand"><BrandLogo variant="compact" :size="84" /></span><span>4</span></div>
    <p class="eyebrow">PAGE NOT FOUND</p>
    <h1 id="not-found-title">这件闲置暂时找不到了</h1>
    <p>页面可能已移动、下架或地址输入有误，你可以返回首页继续逛逛。</p>
    <div class="not-found-actions">
      <ElButton type="primary" size="large" @click="router.push('/')">返回首页</ElButton>
      <ElButton size="large" @click="router.back()">返回上一页</ElButton>
    </div>
  </section>
</template>
