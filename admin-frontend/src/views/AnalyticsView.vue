<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { statistics } from '@/api/admin'
import PageHeader from '@/components/PageHeader.vue'
import type { AdminStatistics } from '@/types/api'
const loading=ref(false);const data=ref<AdminStatistics>({userCount:0,goodsCount:0,onSaleGoodsCount:0,soldGoodsCount:0,pendingGoodsCount:0,orderCount:0,finishedOrderCount:0,finishedOrderAmount:0,pendingReportCount:0,todayUserCount:0,todayGoodsCount:0})
const completionRate=computed(()=>data.value.orderCount?Math.round(data.value.finishedOrderCount/data.value.orderCount*100):0)
const saleRate=computed(()=>data.value.goodsCount?Math.round(data.value.onSaleGoodsCount/data.value.goodsCount*100):0)
onMounted(async()=>{loading.value=true;try{data.value=await statistics()}finally{loading.value=false}})
</script>
<template><div v-loading="loading"><PageHeader title="数据分析" description="基于平台实时业务数据评估交易效率"/><section class="analysis-grid"><article class="panel"><span>交易完成率</span><strong>{{completionRate}}%</strong><ElProgress :percentage="completionRate" :stroke-width="10"/></article><article class="panel"><span>商品在售率</span><strong>{{saleRate}}%</strong><ElProgress :percentage="saleRate" :stroke-width="10" color="#28a866"/></article><article class="panel"><span>待审核商品</span><strong>{{data.pendingGoodsCount}}</strong><small>需要运营人员处理</small></article><article class="panel"><span>待处理举报</span><strong>{{data.pendingReportCount}}</strong><small>平台治理事项</small></article></section></div></template>
