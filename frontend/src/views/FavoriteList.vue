<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'

import { fetchMyFavorites, removeFavorite } from '@/api/favorite'
import GoodsImage from '@/components/GoodsImage.vue'
import type { FavoriteGoods } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { formatSchoolName } from '@/utils/goods'
import { isDemoMode } from '@/config/runtime'
import { getDemoGoodsDetail } from '@/data/demo'
import { getDemoFavoriteIds, removeDemoFavorite } from '@/data/demoStorage'

const loading = ref(false)
const records = ref<FavoriteGoods[]>([])
const page = ref(1)
const size = 12
const total = ref(0)

async function load() {
  loading.value = true
  if (isDemoMode) {
    const allRecords = getDemoFavoriteIds().flatMap((goodsId) => {
      const goods = getDemoGoodsDetail(goodsId)
      if (!goods) return []
      return [{
        goodsId: goods.id,
        title: goods.title,
        price: goods.price,
        status: goods.status,
        coverImage: goods.images[0] ?? null,
        seller: goods.seller,
        favoritedAt: goods.updateTime,
      } satisfies FavoriteGoods]
    })
    total.value = allRecords.length
    const start = (page.value - 1) * size
    records.value = allRecords.slice(start, start + size)
    loading.value = false
    return
  }
  try {
    const result = await fetchMyFavorites(page.value, size)
    records.value = result.records
    total.value = result.total
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '收藏列表加载失败'))
  } finally {
    loading.value = false
  }
}

async function remove(item: FavoriteGoods) {
  if (isDemoMode) {
    removeDemoFavorite(item.goodsId)
    ElMessage.success('已取消收藏')
    await load()
    return
  }
  try {
    await removeFavorite(item.goodsId)
    ElMessage.success('已取消收藏')
    await load()
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '取消收藏失败'))
  }
}

onMounted(load)
</script>

<template>
  <section class="favorites-page">
    <header class="center-page-heading">
      <div><p class="eyebrow">MY COLLECTION</p><h1>我的收藏</h1><span>把感兴趣的校园好物留在这里</span></div>
      <RouterLink class="publish-link" to="/goods">继续逛逛</RouterLink>
    </header>
    <div v-loading="loading" class="favorite-grid">
      <article v-for="item in records" :key="item.goodsId" class="favorite-card">
        <RouterLink :to="`/goods/${item.goodsId}`"><GoodsImage :goods="item" :alt="item.title" /></RouterLink>
        <div class="favorite-card-body">
          <span>{{ formatSchoolName(item.seller.school) }}</span>
          <RouterLink :to="`/goods/${item.goodsId}`"><h2>{{ item.title }}</h2></RouterLink>
          <div><strong>¥{{ Number(item.price).toFixed(2) }}</strong><button type="button" @click="remove(item)">取消收藏</button></div>
        </div>
      </article>
      <ElEmpty v-if="!loading && records.length === 0" description="还没有收藏商品" />
    </div>
    <ElPagination v-if="total > size" class="goods-pagination" background layout="prev, pager, next" :current-page="page" :page-size="size" :total="total" @current-change="(value: number) => { page = value; load() }" />
  </section>
</template>
