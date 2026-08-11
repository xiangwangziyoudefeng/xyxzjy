<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'

import { fetchCategories, fetchGoodsList } from '@/api/goods'
import GoodsImage from '@/components/GoodsImage.vue'
import ImageWithFallback from '@/components/ImageWithFallback.vue'
import booksImage from '@/assets/category/books.webp'
import clothesImage from '@/assets/category/clothes.webp'
import dailyImage from '@/assets/category/daily.webp'
import digitalImage from '@/assets/category/digital.webp'
import otherImage from '@/assets/category/other.webp'
import sportsImage from '@/assets/category/sports.webp'
import type { Category, GoodsListParams, GoodsSummary } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { formatSchoolName } from '@/utils/goods'
import { demoCategories, getDemoGoodsPage } from '@/data/demo'
import { isDemoMode } from '@/config/runtime'

const loading = ref(false)
const route = useRoute()
const categories = ref<Category[]>([])
const goods = ref<GoodsSummary[]>([])
const total = ref(0)
const filters = reactive<GoodsListParams>({
  page: 1,
  size: 12,
  keyword: '',
  categoryId: undefined,
  sort: 'newest',
})

const categoryPresentation: Record<string, { image: string; description: string }> = {
  数码电子: { image: digitalImage, description: '手机 · 耳机 · 数码配件' },
  书籍教材: { image: booksImage, description: '教材 · 笔记 · 考研资料' },
  教材资料: { image: booksImage, description: '教材 · 笔记 · 考研资料' },
  生活用品: { image: dailyImage, description: '宿舍 · 收纳 · 日常好物' },
  运动户外: { image: sportsImage, description: '球类 · 骑行 · 运动装备' },
  服装配饰: { image: clothesImage, description: '衣物 · 鞋包 · 校园穿搭' },
}

const quickNames = ['数码电子', '教材资料', '生活用品', '运动户外', '服装配饰']

function findQuickCategory(name: string) {
  return categories.value.find((category) => (
    category.name === name
    || (name === '教材资料' && category.name === '书籍教材')
  ))
}

async function loadGoods() {
  loading.value = true
  if (isDemoMode) {
    const result = getDemoGoodsPage({
      page: filters.page,
      size: filters.size,
      keyword: filters.keyword?.trim() || undefined,
      categoryId: filters.categoryId || undefined,
      sort: filters.sort,
    })
    goods.value = result.records
    total.value = result.total
    loading.value = false
    return
  }
  try {
    const result = await fetchGoodsList({
      page: filters.page,
      size: filters.size,
      keyword: filters.keyword?.trim() || undefined,
      categoryId: filters.categoryId || undefined,
      sort: filters.sort,
    })
    goods.value = result.records
    total.value = result.total
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品列表加载失败'))
  } finally {
    loading.value = false
  }
}

function search() {
  filters.page = 1
  void loadGoods()
}

function selectCategory(category?: Category) {
  filters.categoryId = category?.id
  search()
  document.querySelector('#goods-section')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function changePage(page: number) {
  filters.page = page
  void loadGoods()
  document.querySelector('#goods-section')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function formatPrice(price: number) {
  return Number(price).toFixed(2)
}

function formatTime(value: string) {
  const date = new Date(value)
  const diff = Date.now() - date.getTime()
  if (diff >= 0 && diff < 60 * 60 * 1000) return `${Math.max(1, Math.floor(diff / 60000))} 分钟前`
  if (diff >= 0 && diff < 24 * 60 * 60 * 1000) return `${Math.floor(diff / 3600000)} 小时前`
  if (diff >= 0 && diff < 7 * 24 * 60 * 60 * 1000) return `${Math.floor(diff / 86400000)} 天前`
  return date.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric' })
}

function displayCategoryName(name: string) {
  return name === '书籍教材' ? '教材资料' : name
}

function getCategoryPresentation(name: string) {
  return categoryPresentation[name] ?? { image: otherImage, description: '校园闲置 · 实用好物' }
}

onMounted(async () => {
  if (typeof route.query.categoryId === 'string') filters.categoryId = route.query.categoryId
  if (isDemoMode) {
    categories.value = demoCategories
    await loadGoods()
    return
  }
  try {
    categories.value = await fetchCategories()
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '分类加载失败'))
  }
  await loadGoods()
})
</script>

<template>
  <section class="market-home" aria-labelledby="goods-list-title">
    <div class="market-hero">
      <div class="hero-copy">
        <span class="hero-badge"><i></i> 同校面交 · 安心循环</span>
        <h1 id="goods-list-title">发现同校闲置</h1>
        <p>让不用的物品找到下一位主人</p>
        <div class="hero-actions">
          <RouterLink class="hero-primary" to="/goods/publish">发布我的闲置 <span>→</span></RouterLink>
          <a class="hero-secondary" href="#goods-section">先逛逛好物</a>
        </div>
        <dl class="hero-stats">
          <div><dt>{{ total }}+</dt><dd>校园好物</dd></div>
          <div><dt>同校</dt><dd>实名认证</dd></div>
          <div><dt>0佣金</dt><dd>轻松交易</dd></div>
        </dl>
      </div>
      <div class="hero-visual" aria-hidden="true">
        <div class="hero-orbit orbit-one"></div>
        <div class="hero-orbit orbit-two"></div>
        <div class="hero-product product-book"><span>A+</span><small>学习资料</small></div>
        <div class="hero-product product-camera"><span>◉</span><small>数码好物</small></div>
        <div class="hero-product product-ball"><span>●</span><small>运动装备</small></div>
        <div class="hero-spark spark-one">✦</div>
        <div class="hero-spark spark-two">✦</div>
      </div>
    </div>

    <div class="search-dock" role="search">
      <div class="search-keyword">
        <span class="search-icon"></span>
        <ElInput v-model="filters.keyword" clearable placeholder="搜索你想要的校园好物" @keyup.enter="search" />
      </div>
      <ElSelect v-model="filters.categoryId" clearable placeholder="全部分类" @change="search">
        <ElOption v-for="category in categories" :key="category.id" :label="displayCategoryName(category.name)" :value="category.id" />
      </ElSelect>
      <ElSelect v-model="filters.sort" placeholder="排序" @change="search">
        <ElOption label="最新发布" value="newest" />
        <ElOption label="价格从低到高" value="price_asc" />
        <ElOption label="价格从高到低" value="price_desc" />
      </ElSelect>
      <ElButton class="search-button" type="primary" @click="search">搜索</ElButton>
    </div>

    <section id="categories" class="category-section" aria-labelledby="category-title">
      <div class="section-heading">
        <div class="category-heading-copy">
          <span>按兴趣探索</span>
          <h2 id="category-title">热门分类</h2>
          <p>发现校园里的好东西</p>
        </div>
        <button class="category-view-all" type="button" @click="selectCategory()">查看全部 <b>→</b></button>
      </div>
      <div class="category-quick-grid">
        <button
          v-for="name in quickNames"
          :key="name"
          class="category-quick-card"
          type="button"
          :aria-pressed="filters.categoryId === findQuickCategory(name)?.id"
          @click="selectCategory(findQuickCategory(name))"
        >
          <span class="category-cover">
            <ImageWithFallback :src="getCategoryPresentation(name).image" :alt="`${displayCategoryName(name)}分类商品`" />
          </span>
          <span class="category-info">
            <span class="category-title-row">
              <strong class="category-name">{{ displayCategoryName(name) }}</strong>
              <span class="category-arrow" aria-hidden="true">→</span>
            </span>
            <small class="category-desc">{{ getCategoryPresentation(name).description }}</small>
          </span>
        </button>
      </div>
    </section>

    <section id="goods-section" class="goods-showcase" aria-labelledby="showcase-title">
      <div class="section-heading">
        <div><span>刚刚上新</span><h2 id="showcase-title">同学们都在逛</h2></div>
        <p>共找到 {{ total }} 件好物</p>
      </div>

      <div v-loading="loading" class="goods-grid market-goods-grid">
        <RouterLink v-for="item in goods" :key="item.id" class="goods-card market-goods-card" :to="`/goods/${item.id}`">
          <div class="goods-cover">
            <GoodsImage :goods="item" :alt="item.title" />
            <span class="card-category">{{ displayCategoryName(item.category?.name || '其他闲置') }}</span>
          </div>
          <div class="goods-card-body">
            <h3>{{ item.title }}</h3>
            <div class="seller-line">
              <span class="mini-avatar">{{ item.seller?.nickname?.slice(0, 1) || '校' }}</span>
              <div>
                <strong>{{ item.seller?.nickname || '校园同学' }}</strong>
                <small>{{ formatSchoolName(item.seller?.school) }}</small>
              </div>
            </div>
            <div class="card-bottom">
              <strong><small>¥</small>{{ formatPrice(item.price) }}</strong>
              <span>{{ item.viewCount }} 浏览 · {{ formatTime(item.createTime) }}</span>
            </div>
          </div>
        </RouterLink>
        <ElEmpty v-if="!loading && goods.length === 0" description="暂时没有符合条件的商品，换个关键词试试" />
      </div>

      <ElPagination
        v-if="total > filters.size"
        class="goods-pagination"
        background
        layout="prev, pager, next"
        :current-page="filters.page"
        :page-size="filters.size"
        :total="total"
        @current-change="changePage"
      />
    </section>

    <section class="trust-strip" aria-label="平台服务特色">
      <div><i>✓</i><span><strong>同校认证</strong><small>真实校园身份</small></span></div>
      <div><i>↔</i><span><strong>当面交易</strong><small>看得见更放心</small></span></div>
      <div><i>♡</i><span><strong>绿色循环</strong><small>让每件物品延续价值</small></span></div>
    </section>
  </section>
</template>
