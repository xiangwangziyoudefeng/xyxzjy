<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteGoods, fetchMyGoods } from '@/api/goods'
import GoodsImage from '@/components/GoodsImage.vue'
import type { GoodsSummary } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { formatSchoolName } from '@/utils/goods'
import { isDemoMode } from '@/config/runtime'
import { getDemoPublishedGoods, removeDemoPublishedGoods } from '@/data/demoStorage'

const loading = ref(false)
const goods = ref<GoodsSummary[]>([])
const total = ref(0)
const query = reactive({ page: 1, size: 12, keyword: '', sort: 'newest' as const })
const statusLabels: Record<GoodsSummary['status'], string> = {
  PENDING: '待审核', ON_SALE: '在售', REJECTED: '审核未通过', RESERVED: '交易中', SOLD: '已售出', OFF_SHELF: '已下架',
}

async function load() {
  loading.value = true
  if (isDemoMode) {
    const keyword = query.keyword.trim().toLocaleLowerCase('zh-CN')
    const records = getDemoPublishedGoods()
      .filter(item => !keyword || item.title.toLocaleLowerCase('zh-CN').includes(keyword))
      .map((item): GoodsSummary => ({
        id: item.id,
        title: item.title,
        price: item.price,
        status: item.status,
        category: item.category,
        coverImage: item.images[0] ?? null,
        seller: item.seller,
        viewCount: item.viewCount,
        createTime: item.createTime,
      }))
    total.value = records.length
    const start = (query.page - 1) * query.size
    goods.value = records.slice(start, start + query.size)
    loading.value = false
    return
  }
  try {
    const result = await fetchMyGoods({ page: query.page, size: query.size, keyword: query.keyword || undefined, sort: query.sort })
    goods.value = result.records
    total.value = result.total
  } catch (error) { ElMessage.error(getApiErrorMessage(error, '我的商品加载失败')) }
  finally { loading.value = false }
}

function search() { query.page = 1; void load() }
async function remove(item: GoodsSummary) {
  await ElMessageBox.confirm(`确定删除“${item.title}”吗？`, '删除商品', { type: 'warning' })
  if (isDemoMode) {
    removeDemoPublishedGoods(item.id)
    ElMessage.success('商品已删除')
    await load()
    return
  }
  try { await deleteGoods(item.id); ElMessage.success('商品已删除'); await load() }
  catch (error) { ElMessage.error(getApiErrorMessage(error, '删除失败')) }
}
onMounted(load)
</script>

<template>
  <section class="my-goods-page">
    <header class="center-page-heading"><div><p class="eyebrow">USER CENTER</p><h1>我的商品</h1><span>管理你发布过的校园闲置</span></div><RouterLink class="publish-link" to="/goods/publish">发布新商品</RouterLink></header>
    <div class="center-toolbar"><ElInput v-model="query.keyword" clearable placeholder="搜索我发布的商品" @keyup.enter="search" /><ElButton type="primary" @click="search">搜索</ElButton></div>
    <div v-loading="loading" class="my-goods-list">
      <article v-for="item in goods" :key="item.id">
        <RouterLink :to="`/goods/${item.id}`"><GoodsImage :goods="item" :alt="item.title" /></RouterLink>
        <div class="my-goods-info"><span class="category-chip">{{ item.category?.name }}</span><h2>{{ item.title }}</h2><p>{{ formatSchoolName(item.seller?.school) }}</p><strong>¥{{ Number(item.price).toFixed(2) }}</strong></div>
        <div class="my-goods-actions"><span class="goods-status" :class="`status-${item.status.toLowerCase()}`">{{ statusLabels[item.status] }}</span><RouterLink v-if="['PENDING','ON_SALE','REJECTED'].includes(item.status)" :to="`/goods/${item.id}/edit`">编辑</RouterLink><button v-if="['PENDING','ON_SALE','REJECTED'].includes(item.status)" type="button" @click="remove(item)">删除</button></div>
      </article>
      <ElEmpty v-if="!loading && goods.length === 0" description="还没有发布商品，去分享第一件闲置吧" />
    </div>
    <ElPagination v-if="total > query.size" class="goods-pagination" background layout="prev, pager, next" :current-page="query.page" :page-size="query.size" :total="total" @current-change="(page: number) => { query.page = page; load() }" />
  </section>
</template>
