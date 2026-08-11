<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'

import { fetchOrderList } from '@/api/order'
import ImageWithFallback from '@/components/ImageWithFallback.vue'
import type { Order, OrderListParams, OrderRole, OrderStatus } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'
import { isDemoMode } from '@/config/runtime'
import { getDemoOrders } from '@/data/demoStorage'

const loading = ref(false)
const orders = ref<Order[]>([])
const total = ref(0)
const filters = reactive<OrderListParams>({ page: 1, size: 10, role: 'BUYER', status: undefined })
const statusOptions: Array<{ label: string; value: OrderStatus }> = [
  { label: '等待卖家确认', value: 'WAIT_CONFIRM' },
  { label: '交易中', value: 'TRADING' },
  { label: '已完成', value: 'FINISHED' },
  { label: '已取消', value: 'CANCEL' },
]
const statusLabels: Record<OrderStatus, string> = {
  WAIT_CONFIRM: '等待确认', TRADING: '交易中', FINISHED: '已完成', CANCEL: '已取消',
}

async function loadOrders() {
  loading.value = true
  if (isDemoMode) {
    const records = getDemoOrders()
      .filter(order => filters.role === order.currentUserRole)
      .filter(order => !filters.status || order.status === filters.status)
    total.value = records.length
    const start = (filters.page - 1) * filters.size
    orders.value = records.slice(start, start + filters.size)
    loading.value = false
    return
  }
  try {
    const result = await fetchOrderList(filters)
    orders.value = result.records
    total.value = result.total
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '订单列表加载失败'))
  } finally {
    loading.value = false
  }
}

function switchRole(role: OrderRole) {
  filters.role = role
  filters.page = 1
  loadOrders()
}

function handleTabChange(name: string | number) {
  switchRole(String(name) as OrderRole)
}

function filterStatus() {
  filters.page = 1
  loadOrders()
}

function changePage(page: number) {
  filters.page = page
  loadOrders()
}

onMounted(loadOrders)
</script>

<template>
  <section class="orders-page" aria-labelledby="orders-title">
    <div class="orders-heading">
      <div><p class="eyebrow">交易中心</p><h1 id="orders-title">我的订单</h1></div>
      <ElSelect v-model="filters.status" clearable placeholder="全部状态" @change="filterStatus">
        <ElOption v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </ElSelect>
    </div>
    <ElTabs :model-value="filters.role" @tab-change="handleTabChange">
      <ElTabPane label="我买到的" name="BUYER" />
      <ElTabPane label="我卖出的" name="SELLER" />
    </ElTabs>
    <div v-loading="loading" class="order-list">
      <RouterLink v-for="order in orders" :key="order.id" class="order-card" :to="`/orders/${order.id}`">
        <ImageWithFallback :src="order.goodsCover" :alt="order.goodsTitle" />
        <div class="order-card-main">
          <div><span class="order-number">{{ order.orderNo }}</span><span :class="['order-status', `status-${order.status.toLowerCase()}`]">{{ statusLabels[order.status] }}</span></div>
          <h2>{{ order.goodsTitle }}</h2>
          <p>{{ filters.role === 'BUYER' ? `卖家：${order.seller.nickname}` : `买家：${order.buyer.nickname}` }}</p>
        </div>
        <strong>¥{{ Number(order.amount).toFixed(2) }}</strong>
      </RouterLink>
      <ElEmpty v-if="!loading && orders.length === 0" description="暂无订单" />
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
</template>
