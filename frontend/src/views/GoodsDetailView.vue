<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import { deleteGoods, fetchGoodsDetail, fetchGoodsList } from '@/api/goods'
import { createOrder } from '@/api/order'
import { addFavorite, fetchFavoriteStatus, removeFavorite } from '@/api/favorite'
import { fetchGoodsReviews } from '@/api/review'
import { createGoodsReport } from '@/api/community'
import GoodsImage from '@/components/GoodsImage.vue'
import { useUserStore } from '@/stores/user'
import type { GoodsDetail, GoodsSummary, Review } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { formatSchoolName, getGoodsImages, getGoodsPlaceholder } from '@/utils/goods'
import { getAllDemoGoods, getDemoGoodsDetail } from '@/data/demo'
import { isDemoMode } from '@/config/runtime'
import { createDemoOrder, isDemoFavorite, toggleDemoFavorite } from '@/data/demoStorage'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(true)
const deleting = ref(false)
const buying = ref(false)
const goods = ref<GoodsDetail | null>(null)
const favorited = ref(false)
const favoriteLoading = ref(false)
const reviews = ref<Review[]>([])
const reviewTotal = ref(0)
const relatedGoods = ref<GoodsSummary[]>([])
const reportDialog = ref(false)
const contactDialog = ref(false)
const purchaseDialog = ref(false)
const reporting = ref(false)
const reportReason = ref('商品信息与描述不符')
const reportDescription = ref('')
const isOwner = computed(() => Boolean(goods.value && userStore.user?.id === goods.value.seller.id))
const displayImages = computed<string[]>(() => goods.value
  ? (getGoodsImages(goods.value).length ? getGoodsImages(goods.value) : [getGoodsPlaceholder(goods.value)])
  : [],
)
const averageRating = computed(() => reviews.value.length
  ? reviews.value.reduce((sum, item) => sum + item.rating, 0) / reviews.value.length
  : 0)

async function removeGoods() {
  if (!goods.value) return
  if (isDemoMode) {
    ElMessage.success('商品已从演示列表移除')
    await router.replace('/goods')
    return
  }
  try {
    await ElMessageBox.confirm('删除后商品将不再对外展示，确认删除吗？', '删除商品', { type: 'warning' })
    deleting.value = true
    await deleteGoods(goods.value.id)
    ElMessage.success('商品已删除')
    await router.replace('/goods')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getApiErrorMessage(error, '删除失败'))
  } finally {
    deleting.value = false
  }
}

async function buyGoods() {
  if (!goods.value) return
  if (isDemoMode) {
    purchaseDialog.value = true
    return
  }
  if (!userStore.isAuthenticated) {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  try {
    await ElMessageBox.confirm(`确认以 ¥${Number(goods.value.price).toFixed(2)} 购买该商品吗？`, '创建订单', { type: 'info' })
    buying.value = true
    const order = await createOrder(goods.value.id)
    ElMessage.success('订单创建成功，等待卖家确认')
    await router.replace(`/orders/${order.id}`)
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getApiErrorMessage(error, '订单创建失败'))
  } finally {
    buying.value = false
  }
}

async function contactSeller() {
  if (!goods.value) return
  if (isDemoMode) {
    contactDialog.value = true
    return
  }
  if (!userStore.isAuthenticated) {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  await router.push(`/chat/${goods.value.seller.id}`)
}

async function toggleFavorite() {
  if (!goods.value) return
  if (isDemoMode) {
    if (!userStore.isAuthenticated) userStore.loginDemo()
    favorited.value = toggleDemoFavorite(goods.value.id)
    ElMessage.success(favorited.value ? '收藏成功' : '已取消收藏')
    return
  }
  if (!userStore.isAuthenticated) {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  favoriteLoading.value = true
  try {
    favorited.value = favorited.value
      ? await removeFavorite(goods.value.id)
      : await addFavorite(goods.value.id)
    ElMessage.success(favorited.value ? '已加入收藏' : '已取消收藏')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '收藏操作失败'))
  } finally {
    favoriteLoading.value = false
  }
}

async function openReport() {
  if (isDemoMode) {
    reportReason.value = '虚假信息'
    reportDialog.value = true
    return
  }
  if (!userStore.isAuthenticated) {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  reportDialog.value = true
}

async function submitReport() {
  if (isDemoMode) {
    ElMessage.success('举报已提交，感谢你的反馈')
    reportDialog.value = false
    reportDescription.value = ''
    return
  }
  if (!goods.value || reportDescription.value.trim().length < 5) {
    ElMessage.warning('请填写至少5个字符的举报说明')
    return
  }
  reporting.value = true
  try {
    await createGoodsReport({ goodsId: goods.value.id, reason: reportReason.value, description: reportDescription.value.trim() })
    ElMessage.success('举报已提交，平台将尽快处理')
    reportDialog.value = false
    reportDescription.value = ''
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '举报提交失败'))
  } finally { reporting.value = false }
}

async function confirmDemoPurchase() {
  if (!goods.value) return
  if (!userStore.isAuthenticated) userStore.loginDemo()
  createDemoOrder(goods.value)
  purchaseDialog.value = false
  ElMessage.success('订单已创建（演示）')
  await router.push('/orders')
}

onMounted(async () => {
  const goodsId = String(route.params.id)
  if (isDemoMode) {
    const detail = getDemoGoodsDetail(goodsId)
    if (!detail) {
      ElMessage.warning('未找到对应的演示商品')
      await router.replace('/goods')
    } else {
      goods.value = detail
      favorited.value = isDemoFavorite(goodsId)
      relatedGoods.value = getAllDemoGoods()
        .filter(item => item.category.id === detail.category.id && item.id !== goodsId)
        .slice(0, 4)
    }
    loading.value = false
    return
  }
  try {
    const [detail, reviewPage] = await Promise.all([
      fetchGoodsDetail(goodsId),
      fetchGoodsReviews(goodsId, 1, 20),
    ])
    goods.value = detail
    reviews.value = reviewPage.records
    reviewTotal.value = reviewPage.total
    const relatedPage = await fetchGoodsList({ page: 1, size: 6, categoryId: detail.category.id, sort: 'popular' })
    relatedGoods.value = relatedPage.records.filter(item => item.id !== goodsId).slice(0, 4)
    if (userStore.isAuthenticated && userStore.user?.id !== detail.seller.id) {
      favorited.value = await fetchFavoriteStatus(goodsId)
    }
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品详情加载失败'))
    await router.replace('/goods')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section v-loading="loading" class="goods-detail-page">
    <template v-if="goods">
      <div class="goods-gallery">
        <ElCarousel height="520px" indicator-position="outside">
          <ElCarouselItem v-for="(image, index) in displayImages" :key="image ?? index">
            <GoodsImage :goods="goods" :src="image" :alt="`${goods.title} 图片 ${index + 1}`" :eager="index===0" />
          </ElCarouselItem>
        </ElCarousel>
      </div>
      <aside class="goods-detail-card">
        <span class="category-chip">{{ goods.category.name }}</span>
        <h1>{{ goods.title }}</h1>
        <div class="detail-price">¥{{ Number(goods.price).toFixed(2) }}</div>
        <p class="goods-description">{{ goods.description }}</p>
        <div class="seller-card">
          <div class="seller-avatar">{{ goods.seller.nickname.slice(0, 1) }}</div>
          <div><strong>{{ goods.seller.nickname }}</strong><span>{{ formatSchoolName(goods.seller.school) }}</span></div>
        </div>
        <div class="detail-stats"><span>{{ goods.viewCount }} 次浏览</span><span>{{ new Date(goods.createTime).toLocaleDateString() }} 发布</span></div>
        <div v-if="isOwner" class="owner-actions">
          <ElButton type="primary" @click="router.push(`/goods/${goods.id}/edit`)">编辑商品</ElButton>
          <ElButton type="danger" plain :loading="deleting" @click="removeGoods">删除商品</ElButton>
        </div>
        <div v-else class="buyer-actions">
          <ElButton size="large" :loading="favoriteLoading" @click="toggleFavorite">{{ favorited ? '★ 已收藏' : '☆ 收藏' }}</ElButton>
          <ElButton size="large" @click="contactSeller">联系卖家</ElButton>
          <ElButton size="large" type="danger" plain @click="openReport">举报</ElButton>
          <ElButton type="primary" size="large" :loading="buying" @click="buyGoods">立即购买</ElButton>
        </div>
      </aside>
      <section class="goods-reviews" aria-labelledby="goods-review-title">
        <header>
          <div><p class="eyebrow">TRANSACTION REVIEWS</p><h2 id="goods-review-title">真实交易评价</h2></div>
          <div v-if="reviewTotal" class="review-summary"><strong>{{ averageRating.toFixed(1) }}</strong><ElRate :model-value="averageRating" disabled /><span>{{ reviewTotal }} 条评价</span></div>
        </header>
        <article v-for="review in reviews" :key="review.id" class="review-card">
          <div class="review-avatar">{{ review.reviewer.nickname.slice(0, 1) }}</div>
          <div><header><strong>{{ review.reviewer.nickname }}</strong><ElRate :model-value="review.rating" disabled /></header><p>{{ review.content }}</p><time>{{ new Date(review.createTime).toLocaleDateString('zh-CN') }}</time></div>
        </article>
        <ElEmpty v-if="reviews.length === 0" description="完成交易后可发布第一条评价" />
      </section>
      <section class="related-goods" aria-labelledby="related-goods-title">
        <header class="section-heading"><div><span>MORE TO EXPLORE</span><h2 id="related-goods-title">相关推荐</h2></div><RouterLink :to="{ path: '/goods', query: { categoryId: goods.category.id } }">查看更多 →</RouterLink></header>
        <div class="home-product-grid"><RouterLink v-for="item in relatedGoods" :key="item.id" class="home-product-card" :to="`/goods/${item.id}`"><div class="goods-cover"><GoodsImage :goods="item" :alt="item.title" /></div><div><h3>{{ item.title }}</h3><p class="school-line"><span aria-hidden="true">⌖</span>{{ formatSchoolName(item.seller?.school) }}</p><footer><strong><small>¥</small>{{ Number(item.price).toFixed(2) }}</strong><span>{{ item.viewCount }} 浏览</span></footer></div></RouterLink><ElEmpty v-if="relatedGoods.length === 0" description="暂无同类推荐" /></div>
      </section>
      <ElDialog v-model="reportDialog" title="举报商品" width="min(520px, 92vw)"><ElForm label-position="top"><ElFormItem label="举报原因"><ElSelect v-model="reportReason" style="width:100%"><ElOption label="虚假信息" value="虚假信息"/><ElOption label="违禁商品" value="违禁商品"/><ElOption label="价格异常" value="价格异常"/><ElOption label="其他" value="其他"/></ElSelect></ElFormItem><ElFormItem label="详细说明"><ElInput v-model="reportDescription" type="textarea" :rows="5" maxlength="500" show-word-limit placeholder="请说明具体情况，便于管理员核实"/></ElFormItem></ElForm><template #footer><ElButton @click="reportDialog=false">取消</ElButton><ElButton type="primary" :loading="reporting" @click="submitReport">提交举报</ElButton></template></ElDialog>
      <ElDialog v-model="contactDialog" title="联系卖家" width="min(460px, 92vw)">
        <div v-if="goods" class="demo-contact-card">
          <div class="seller-avatar">{{ goods.seller.nickname.slice(0, 1) }}</div>
          <div><strong>{{ goods.seller.nickname }}</strong><p>{{ formatSchoolName(goods.seller.school) }}</p></div>
        </div>
        <p class="demo-dialog-copy">这是在线展示页面，实际项目连接后端后可使用即时聊天功能。</p>
        <template #footer><ElButton type="primary" @click="contactDialog=false">知道了</ElButton></template>
      </ElDialog>
      <ElDialog v-model="purchaseDialog" title="确认购买" width="min(500px, 92vw)">
        <div v-if="goods" class="demo-purchase-summary">
          <p><span>商品名称</span><strong>{{ goods.title }}</strong></p>
          <p><span>商品价格</span><strong class="detail-price">¥{{ Number(goods.price).toFixed(2) }}</strong></p>
          <p><span>卖家</span><strong>{{ goods.seller.nickname }}</strong></p>
          <p><span>交易方式</span><strong>校内面交</strong></p>
        </div>
        <small class="demo-dialog-note">在线展示数据不会产生真实交易</small>
        <template #footer><ElButton @click="purchaseDialog=false">暂不购买</ElButton><ElButton type="primary" @click="confirmDemoPurchase">确认购买</ElButton></template>
      </ElDialog>
    </template>
  </section>
</template>
