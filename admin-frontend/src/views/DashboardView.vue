<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { init, use, type ECharts } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { dashboard } from '@/api/admin'
import AdminImage from '@/components/AdminImage.vue'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import type { AdminDashboard } from '@/types/api'

use([LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])
const data = ref<AdminDashboard>({ summary: { userCount: 0, goodsCount: 0, onSaleGoodsCount: 0, soldGoodsCount: 0, pendingGoodsCount: 0, orderCount: 0, finishedOrderCount: 0, finishedOrderAmount: 0, pendingReportCount: 0, todayUserCount: 0, todayGoodsCount: 0 }, userTrend: [], goodsTrend: [], categoryDistribution: [], goodsStatusDistribution: [], latestUsers: [], latestGoods: [], pendingReports: [], recentOrders: [] })
const loading = ref(false)
const userChart = ref<HTMLDivElement>(), goodsChart = ref<HTMLDivElement>(), categoryChart = ref<HTMLDivElement>(), statusChart = ref<HTMLDivElement>()
const charts: ECharts[] = []

function line(element: HTMLDivElement | undefined, points: { date: string; value: number }[], color: string, name: string) {
  if (!element) return
  const chart = init(element); charts.push(chart)
  chart.setOption({ tooltip: { trigger: 'axis' }, grid: { left: 36, right: 16, top: 20, bottom: 28 }, xAxis: { type: 'category', data: points.map(v => v.date), boundaryGap: false }, yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#edf2ef' } } }, series: [{ name, type: 'line', smooth: true, symbolSize: 7, data: points.map(v => v.value), lineStyle: { width: 3, color }, itemStyle: { color }, areaStyle: { color: `${color}20` } }] })
}
function pie(element: HTMLDivElement | undefined, points: { name: string; value: number }[]) {
  if (!element) return
  const chart = init(element); charts.push(chart)
  chart.setOption({ tooltip: { trigger: 'item' }, legend: { bottom: 0, type: 'scroll', textStyle: { fontSize: 10 } }, series: [{ type: 'pie', radius: ['43%', '68%'], center: ['50%', '43%'], itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 7 }, label: { formatter: '{b}\n{c}', fontSize: 10 }, data: points }] })
}
function render() { line(userChart.value, data.value.userTrend, '#23a668', '新增用户'); line(goodsChart.value, data.value.goodsTrend, '#4c86cf', '新增商品'); pie(categoryChart.value, data.value.categoryDistribution); pie(statusChart.value, data.value.goodsStatusDistribution) }
function resize() { charts.forEach(chart => chart.resize()) }
onMounted(async () => { loading.value = true; try { data.value = await dashboard(); await nextTick(); render() } finally { loading.value = false }; window.addEventListener('resize', resize) })
onBeforeUnmount(() => { window.removeEventListener('resize', resize); charts.forEach(chart => chart.dispose()) })
const formatTime = (value: string) => new Date(value).toLocaleString('zh-CN')
</script>

<template><div v-loading="loading" class="dashboard-page">
  <PageHeader title="运营驾驶舱" description="平台用户、商品、交易和治理数据均来自实时数据库"><span class="today-chip">实时数据 · 最近7天</span></PageHeader>
  <section class="metric-grid dashboard-metrics">
    <article><i class="green">人</i><div><span>用户总数</span><strong>{{ data.summary.userCount }}</strong><small>今日 +{{ data.summary.todayUserCount }}</small></div></article>
    <article><i class="blue">物</i><div><span>商品总数</span><strong>{{ data.summary.goodsCount }}</strong><small>今日 +{{ data.summary.todayGoodsCount }}</small></div></article>
    <article><i class="green">售</i><div><span>在售商品</span><strong>{{ data.summary.onSaleGoodsCount }}</strong><small>待审核 {{ data.summary.pendingGoodsCount }}</small></div></article>
    <article><i class="orange">单</i><div><span>订单总数</span><strong>{{ data.summary.orderCount }}</strong><small>完成 {{ data.summary.finishedOrderCount }}</small></div></article>
    <article><i class="orange">新</i><div><span>今日新增用户</span><strong>{{ data.summary.todayUserCount }}</strong><small>自然日统计</small></div></article>
    <article><i class="blue">发</i><div><span>今日新增商品</span><strong>{{ data.summary.todayGoodsCount }}</strong><small>自然日统计</small></div></article>
    <article><i class="green">成</i><div><span>已售商品</span><strong>{{ data.summary.soldGoodsCount }}</strong><small>完整交易闭环</small></div></article>
    <article><i class="red">!</i><div><span>待处理举报</span><strong>{{ data.summary.pendingReportCount }}</strong><small>需及时处理</small></div></article>
  </section>
  <section class="chart-grid">
    <article class="panel chart-card"><header><div><h2>最近7天用户增长</h2><p>按注册时间统计</p></div></header><div ref="userChart" class="dashboard-chart" /></article>
    <article class="panel chart-card"><header><div><h2>最近7天商品发布</h2><p>按发布时间统计</p></div></header><div ref="goodsChart" class="dashboard-chart" /></article>
    <article class="panel chart-card"><header><div><h2>商品分类占比</h2><p>当前有效商品口径</p></div></header><div ref="categoryChart" class="dashboard-chart" /></article>
    <article class="panel chart-card"><header><div><h2>商品状态分布</h2><p>覆盖审核与交易状态</p></div></header><div ref="statusChart" class="dashboard-chart" /></article>
  </section>
  <section class="dashboard-lists">
    <article class="panel"><header><div><h2>最新注册用户</h2><p>最近加入平台的用户</p></div><RouterLink to="/users">查看更多 →</RouterLink></header><ul class="compact-list"><li v-for="item in data.latestUsers" :key="item.id"><span class="mini-avatar">{{ item.nickname.slice(0,1) }}</span><div><strong>{{ item.nickname }}</strong><small>@{{ item.username }} · {{ item.school }}</small></div><time>{{ formatTime(item.createTime) }}</time></li><ElEmpty v-if="!data.latestUsers.length" :image-size="64" description="暂无用户" /></ul></article>
    <article class="panel"><header><div><h2>最新发布商品</h2><p>包含待审核商品</p></div><RouterLink to="/goods">查看更多 →</RouterLink></header><ul class="compact-list"><li v-for="item in data.latestGoods" :key="item.id"><AdminImage :src="item.coverImage" :alt="item.title"/><div><strong>{{ item.title }}</strong><small>{{ item.sellerName }} · ¥{{ Number(item.price).toFixed(2) }}</small></div><StatusTag :status="item.status"/></li><ElEmpty v-if="!data.latestGoods.length" :image-size="64" description="暂无商品" /></ul></article>
    <article class="panel"><header><div><h2>待处理举报</h2><p>平台治理待办事项</p></div><RouterLink to="/reports">查看更多 →</RouterLink></header><ul class="compact-list"><li v-for="item in data.pendingReports" :key="item.id"><span class="mini-alert">!</span><div><strong>{{ item.reason }}</strong><small>{{ item.goodsTitle || item.reportedUserName || '用户举报' }}</small></div><time>{{ formatTime(item.createTime) }}</time></li><ElEmpty v-if="!data.pendingReports.length" :image-size="64" description="暂无待处理举报" /></ul></article>
    <article class="panel"><header><div><h2>最近订单</h2><p>最新交易快照</p></div><RouterLink to="/orders">查看更多 →</RouterLink></header><ul class="compact-list"><li v-for="item in data.recentOrders" :key="item.id"><AdminImage :src="item.goodsCover" :alt="item.goodsTitle"/><div><strong>{{ item.goodsTitle }}</strong><small>{{ item.buyerName }} → {{ item.sellerName }}</small></div><StatusTag :status="item.status"/></li><ElEmpty v-if="!data.recentOrders.length" :image-size="64" description="暂无订单" /></ul></article>
  </section>
</div></template>
