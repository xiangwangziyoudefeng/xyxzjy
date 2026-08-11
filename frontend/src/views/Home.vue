<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchCategories, fetchGoodsList } from '@/api/goods'
import { fetchPublishedNotices } from '@/api/community'
import HomeGoodsSection from '@/components/HomeGoodsSection.vue'
import digitalImage from '@/assets/category/digital.webp'
import booksImage from '@/assets/category/books.webp'
import dailyImage from '@/assets/category/daily.webp'
import clothesImage from '@/assets/category/clothes.webp'
import sportsImage from '@/assets/category/sports.webp'
import dormImage from '@/assets/category/dorm.webp'
import entertainmentImage from '@/assets/category/entertainment.webp'
import otherImage from '@/assets/category/other.webp'
import type { Category, GoodsSummary, PublicNotice } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { demoCategories, demoGoods } from '@/data/demo'

const loading = ref(true)
const categories = ref<Category[]>([])
const popular = ref<GoodsSummary[]>([])
const recommended = ref<GoodsSummary[]>([])
const latest = ref<GoodsSummary[]>([])
const notices = ref<PublicNotice[]>([])
const activeNotice = ref<PublicNotice | null>(null)
const demoMode = import.meta.env.VITE_DEMO_MODE === 'true'
const categoryImages: Record<string, string> = {
  数码电子: digitalImage,
  书籍教材: booksImage,
  生活用品: dailyImage,
  服装配饰: clothesImage,
  运动户外: sportsImage,
  宿舍好物: dormImage,
  乐器文娱: entertainmentImage,
  其他闲置: otherImage,
}

function useDemoContent() {
  categories.value = demoCategories
  popular.value = demoGoods
  recommended.value = [...demoGoods].reverse()
  latest.value = demoGoods.slice(1).concat(demoGoods[0]!)
  notices.value = []
}

onMounted(async () => {
  if (demoMode) {
    useDemoContent()
    loading.value = false
    return
  }
  try {
    const [categoryData, hotData, latestData, recommendData, noticeData] = await Promise.all([
      fetchCategories(),
      fetchGoodsList({ page: 1, size: 8, sort: 'popular' }),
      fetchGoodsList({ page: 1, size: 8, sort: 'newest' }),
      fetchGoodsList({ page: 1, size: 8, sort: 'price_asc' }),
      fetchPublishedNotices(5),
    ])
    categories.value = categoryData
    popular.value = hotData.records
    latest.value = latestData.records
    recommended.value = recommendData.records.filter(item => !hotData.records.some(hot => hot.id === item.id)).slice(0, 8)
    notices.value = noticeData
    if (!recommended.value.length) recommended.value = recommendData.records
  } catch (error) {
    useDemoContent()
    ElMessage.warning(getApiErrorMessage(error, '暂时无法连接服务，已展示本地演示内容'))
  } finally { loading.value = false }
})
</script>

<template>
  <main class="enterprise-home">
    <section class="enterprise-banner">
      <div><span class="hero-badge"><i></i> 校园认证 · 当面交易 · 绿色循环</span><h1>让校园好物，<br /><em>在同学之间继续发光</em></h1><p>发现身边可信的二手好物，也让你的闲置快速遇见下一位主人。</p><div class="hero-actions"><RouterLink class="hero-primary" to="/goods">探索校园好物 <span>→</span></RouterLink><RouterLink class="hero-secondary" to="/goods/publish">发布我的闲置</RouterLink></div><dl><div><dt>0</dt><dd>平台佣金</dd></div><div><dt>同校</dt><dd>可信交易</dd></div><div><dt>实时</dt><dd>在线沟通</dd></div></dl></div>
      <aside aria-hidden="true"><span class="banner-card card-one">教材资料<small>知识继续流动</small></span><span class="banner-card card-two">数码好物<small>高性价比之选</small></span><span class="banner-card card-three">运动装备<small>活力不被闲置</small></span><i></i></aside>
    </section>
    <section class="home-category-entry"><header class="section-heading"><div><span>快速发现</span><h2>按分类逛校园</h2></div><RouterLink to="/goods">全部商品 →</RouterLink></header><div class="category-grid"><RouterLink v-for="category in categories" :key="category.id" class="category-entry" :to="{ path: '/goods', query: { categoryId: category.id } }"><span class="category-image"><img :src="categoryImages[category.name] || otherImage" :alt="`${category.name}分类商品`" /></span><strong>{{ category.name }}</strong></RouterLink></div></section>
    <section v-if="notices.length" class="home-notices"><header class="section-heading"><div><span>PLATFORM NOTICE</span><h2>平台公告</h2></div></header><div><button v-for="notice in notices" :key="notice.id" type="button" @click="activeNotice=notice"><span>{{ notice.title }}</span><time>{{ new Date(notice.publishTime).toLocaleDateString('zh-CN') }}</time></button></div></section>
    <HomeGoodsSection eyebrow="TRENDING NOW" title="热门商品" description="同学们最近关注最多的校园好物" :items="popular" :loading="loading" />
    <HomeGoodsSection eyebrow="JUST FOR YOU" title="猜你喜欢" description="从高性价比好物中为你精选" :items="recommended" :loading="loading" />
    <HomeGoodsSection eyebrow="FRESH ARRIVALS" title="最新商品" description="刚刚发布，抢先发现新鲜闲置" :items="latest" :loading="loading" />
    <section class="home-cta"><div><span>准备好开始循环了吗？</span><h2>让你的闲置，成为别人的刚需</h2></div><RouterLink to="/goods/publish">免费发布闲置 →</RouterLink></section>
    <ElDialog :model-value="Boolean(activeNotice)" :title="activeNotice?.title" width="min(620px, 92vw)" @close="activeNotice=null"><p class="notice-dialog-content">{{ activeNotice?.content }}</p><template #footer><ElButton type="primary" @click="activeNotice=null">我知道了</ElButton></template></ElDialog>
  </main>
</template>
