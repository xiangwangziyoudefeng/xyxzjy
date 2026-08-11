<script setup lang="ts">
import GoodsImage from './GoodsImage.vue'
import type { GoodsSummary } from '@/types/api'
import { formatSchoolName } from '@/utils/goods'

defineProps<{ eyebrow: string; title: string; description: string; items: GoodsSummary[]; loading?: boolean }>()
</script>

<template>
  <section class="home-goods-section">
    <header class="section-heading">
      <div><span>{{ eyebrow }}</span><h2>{{ title }}</h2></div>
      <p>{{ description }}</p>
    </header>
    <div v-loading="loading" class="home-product-grid">
      <RouterLink v-for="item in items" :key="item.id" class="home-product-card" :to="`/goods/${item.id}`">
        <div class="goods-cover"><GoodsImage :goods="item" :alt="item.title" /><span v-if="item.category?.name" class="card-category">{{ item.category.name }}</span><span v-if="item.status !== 'ON_SALE'" class="card-status">{{ item.status === 'SOLD' ? '已售' : item.status === 'PENDING' ? '审核中' : item.status === 'RESERVED' ? '交易中' : '已下架' }}</span></div>
        <div><h3>{{ item.title }}</h3><p class="school-line"><span aria-hidden="true">⌖</span>{{ formatSchoolName(item.seller?.school) }}</p><footer><strong><small>¥</small>{{ Number(item.price).toFixed(2) }}</strong><span><i aria-hidden="true">◉</i>{{ item.viewCount }} 浏览</span></footer></div>
      </RouterLink>
      <ElEmpty v-if="!loading && items.length === 0" description="暂无可展示商品" />
    </div>
  </section>
</template>
