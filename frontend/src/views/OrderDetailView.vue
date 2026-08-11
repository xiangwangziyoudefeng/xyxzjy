<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import { cancelOrder, completeOrder, confirmOrder, fetchOrderDetail } from '@/api/order'
import { createReview, fetchGoodsReviews } from '@/api/review'
import ImageWithFallback from '@/components/ImageWithFallback.vue'
import type { Order, OrderStatus, Review } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { isDemoMode } from '@/config/runtime'
import { getDemoOrders, saveDemoOrder } from '@/data/demoStorage'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const acting = ref(false)
const order = ref<Order | null>(null)
const existingReview = ref<Review | null>(null)
const reviewRating = ref(5)
const reviewContent = ref('')
const reviewing = ref(false)
const statusLabels: Record<OrderStatus, string> = {
  WAIT_CONFIRM: '等待卖家确认', TRADING: '交易进行中', FINISHED: '交易已完成', CANCEL: '订单已取消',
}
const statusDescriptions: Record<OrderStatus, string> = {
  WAIT_CONFIRM: '订单已提交，正在等待卖家确认',
  TRADING: '订单正在交易中，请按约定完成交付',
  FINISHED: '交易流程已完成，感谢你参与校园循环',
  CANCEL: '该订单已取消，交易流程已结束',
}
const counterpart = computed(() => order.value?.currentUserRole === 'BUYER' ? order.value.seller : order.value?.buyer)

async function changeStatus(target: OrderStatus, message: string) {
  if (!order.value) return
  try {
    await ElMessageBox.confirm(message, '订单状态确认', { type: target === 'CANCEL' ? 'warning' : 'info' })
    acting.value = true
    if (isDemoMode) {
      const now = new Date().toISOString()
      order.value = {
        ...order.value,
        status: target,
        updateTime: now,
        finishTime: target === 'FINISHED' ? now : order.value.finishTime,
        cancelTime: target === 'CANCEL' ? now : order.value.cancelTime,
      }
      saveDemoOrder(order.value)
      ElMessage.success('订单状态已更新')
      return
    }
    order.value = target === 'TRADING'
      ? await confirmOrder(order.value.id)
      : target === 'FINISHED'
        ? await completeOrder(order.value.id)
        : await cancelOrder(order.value.id)
    ElMessage.success('订单状态已更新')
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(getApiErrorMessage(error, '订单状态更新失败'))
  } finally {
    acting.value = false
  }
}

async function loadExistingReview() {
  if (!order.value || order.value.status !== 'FINISHED') return
  if (isDemoMode) return
  const result = await fetchGoodsReviews(order.value.goodsId, 1, 100)
  existingReview.value = result.records.find((item) => item.orderId === order.value?.id) ?? null
}

async function submitReview() {
  if (!order.value || reviewContent.value.trim().length < 2) {
    ElMessage.warning('请填写至少 2 个字符的评价内容')
    return
  }
  reviewing.value = true
  try {
    if (isDemoMode) {
      const now = new Date().toISOString()
      existingReview.value = {
        id: `demo-review-${Date.now()}`,
        orderId: order.value.id,
        goodsId: order.value.goodsId,
        reviewer: order.value.buyer,
        reviewedUser: order.value.seller,
        rating: reviewRating.value,
        content: reviewContent.value.trim(),
        createTime: now,
      }
      ElMessage.success('评价已发布，感谢你的分享')
      return
    }
    existingReview.value = await createReview({
      orderId: order.value.id,
      rating: reviewRating.value,
      content: reviewContent.value.trim(),
    })
    ElMessage.success('评价已发布，感谢你的分享')
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '评价发布失败'))
  } finally {
    reviewing.value = false
  }
}

onMounted(async () => {
  if (isDemoMode) {
    order.value = getDemoOrders().find(item => item.id === String(route.params.id)) ?? null
    if (!order.value) await router.replace('/orders')
    loading.value = false
    return
  }
  try {
    order.value = await fetchOrderDetail(String(route.params.id))
    await loadExistingReview()
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '订单加载失败'))
    await router.replace('/orders')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section v-loading="loading" class="order-detail-card">
    <template v-if="order">
      <div class="order-detail-header">
        <div class="order-header-main">
          <p class="order-number">订单 {{ order.orderNo }}</p>
          <h1>{{ statusLabels[order.status] }}</h1>
          <p class="order-status-description">{{ statusDescriptions[order.status] }}</p>
        </div>
        <span :class="['order-status', `status-${order.status.toLowerCase()}`]">{{ statusLabels[order.status] }}</span>
      </div>
      <div class="order-product-card">
        <div class="order-product-image-wrap">
          <ImageWithFallback :src="order.goodsCover" :alt="order.goodsTitle" />
        </div>
        <div class="order-product-info">
          <div class="product-info-top">
            <div class="product-main">
              <h2 class="product-name">{{ order.goodsTitle }}</h2>
              <p class="product-meta">订单商品</p>
            </div>
            <strong class="product-price">¥{{ Number(order.amount).toFixed(2) }}</strong>
          </div>
          <div class="product-divider"></div>
          <div class="product-bottom"><span>商品编号</span><strong>{{ order.goodsId }}</strong></div>
        </div>
      </div>
      <section class="order-information" aria-labelledby="order-information-title">
        <h2 id="order-information-title">订单信息</h2>
        <dl class="order-info">
          <div><dt>订单金额</dt><dd class="order-info-amount">¥{{ Number(order.amount).toFixed(2) }}</dd></div>
          <div><dt>订单状态</dt><dd>{{ statusLabels[order.status] }}</dd></div>
          <div><dt>{{ order.currentUserRole === 'BUYER' ? '卖家' : '买家' }}</dt><dd>{{ counterpart?.nickname }} · {{ counterpart?.school }}</dd></div>
          <div><dt>创建时间</dt><dd>{{ new Date(order.createTime).toLocaleString() }}</dd></div>
          <div v-if="order.finishTime"><dt>完成时间</dt><dd>{{ new Date(order.finishTime).toLocaleString() }}</dd></div>
          <div v-if="order.cancelTime"><dt>取消时间</dt><dd>{{ new Date(order.cancelTime).toLocaleString() }}</dd></div>
        </dl>
      </section>
      <div class="order-actions">
        <template v-if="order.status === 'WAIT_CONFIRM'">
          <ElButton v-if="order.currentUserRole === 'SELLER'" type="primary" :loading="acting" @click="changeStatus('TRADING', '确认接受该订单并开始交易吗？')">确认订单</ElButton>
          <ElButton type="danger" plain :loading="acting" @click="changeStatus('CANCEL', '确认取消该订单吗？')">取消订单</ElButton>
        </template>
        <template v-else-if="order.status === 'TRADING'">
          <ElButton v-if="order.currentUserRole === 'BUYER'" type="primary" :loading="acting" @click="changeStatus('FINISHED', '确认已经完成交易吗？')">确认交易完成</ElButton>
          <ElButton type="danger" plain :loading="acting" @click="changeStatus('CANCEL', '确认取消正在进行的交易吗？')">取消订单</ElButton>
        </template>
        <div v-else-if="order.status === 'FINISHED'" class="order-review-panel">
          <template v-if="existingReview">
            <div><strong>我的评价</strong><ElRate :model-value="existingReview.rating" disabled /></div>
            <p>{{ existingReview.content }}</p>
          </template>
          <template v-else-if="order.currentUserRole === 'BUYER'">
            <strong>为这次交易打分</strong>
            <ElRate v-model="reviewRating" />
            <ElInput v-model="reviewContent" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="商品是否符合描述？卖家沟通如何？" />
            <ElButton type="primary" :loading="reviewing" @click="submitReview">发布评价</ElButton>
          </template>
          <p v-else class="finished-tip">交易已完成，等待买家评价。</p>
        </div>
      </div>
    </template>
  </section>
</template>
