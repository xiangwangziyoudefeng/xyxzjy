<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { removeReview, reviews } from '@/api/admin'
import PageHeader from '@/components/PageHeader.vue'
import type { AdminReview } from '@/types/api'
const loading=ref(false),rows=ref<AdminReview[]>([]),total=ref(0);const query=reactive({page:1,size:15})
async function load(){loading.value=true;try{const data=await reviews(query);rows.value=data.records;total.value=data.total}finally{loading.value=false}}
async function remove(row:AdminReview){await ElMessageBox.confirm('删除后评价将不再展示，确认继续吗？','删除评价',{type:'warning'});await removeReview(row.id);ElMessage.success('评价已删除');await load()}
onMounted(load)
</script>
<template><div><PageHeader title="评论管理" description="管理已完成交易产生的真实评价"/><section class="panel list-panel"><ElTable v-loading="loading" :data="rows" empty-text="暂无评价"><ElTableColumn label="评价人" min-width="120"><template #default="scope">{{scope.row.reviewer.nickname}}</template></ElTableColumn><ElTableColumn label="卖家" min-width="120"><template #default="scope">{{scope.row.reviewedUser.nickname}}</template></ElTableColumn><ElTableColumn label="评分" width="170"><template #default="scope"><ElRate :model-value="scope.row.rating" disabled/></template></ElTableColumn><ElTableColumn prop="content" label="评价内容" min-width="280" show-overflow-tooltip/><ElTableColumn label="时间" min-width="165"><template #default="scope">{{new Date(scope.row.createTime).toLocaleString('zh-CN')}}</template></ElTableColumn><ElTableColumn label="操作" width="90"><template #default="scope"><ElButton link type="danger" @click="remove(scope.row)">删除</ElButton></template></ElTableColumn></ElTable><ElPagination v-if="total>query.size" background layout="total,prev,pager,next" :current-page="query.page" :page-size="query.size" :total="total" @current-change="(page:number)=>{query.page=page;load()}"/></section></div></template>
