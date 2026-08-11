<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { setUserStatus, userDetail, users } from '@/api/admin'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import type { AdminUser, AdminUserDetail } from '@/types/api'
import { resolveImageUrl } from '@/utils/image'

const loading=ref(false),detailLoading=ref(false),rows=ref<AdminUser[]>([]),total=ref(0),drawer=ref(false)
const detail=ref<AdminUserDetail|null>(null)
const query=reactive({page:1,size:15,keyword:'',status:'',role:''})
const params=()=>({page:query.page,size:query.size,keyword:query.keyword||undefined,status:query.status||undefined,role:query.role||undefined})
async function load(){loading.value=true;try{const data=await users(params());rows.value=data.records;total.value=data.total}finally{loading.value=false}}
function search(){query.page=1;void load()}
function reset(){Object.assign(query,{page:1,keyword:'',status:'',role:''});void load()}
async function show(row:AdminUser){drawer.value=true;detailLoading.value=true;try{detail.value=await userDetail(row.id)}finally{detailLoading.value=false}}
async function toggle(row:AdminUser){await ElMessageBox.confirm(`确定${row.enabled?'禁用':'启用'}用户“${row.nickname}”吗？`,'账号状态确认',{type:'warning',confirmButtonText:'确认'});await setUserStatus(row.id,!row.enabled);ElMessage.success('用户状态已更新');await load()}
const format=(value:string|null)=>value?new Date(value).toLocaleString('zh-CN'):'-'
onMounted(load)
</script>
<template><div><PageHeader title="用户管理" description="真实用户数据、角色与账号状态管理"/>
<section class="panel list-panel"><div class="filter-bar filter-wide"><ElInput v-model="query.keyword" clearable placeholder="用户名 / 昵称 / 学校 / 邮箱" @keyup.enter="search"/><ElSelect v-model="query.status" clearable placeholder="账号状态"><ElOption label="已启用" value="ENABLED"/><ElOption label="已禁用" value="DISABLED"/></ElSelect><ElSelect v-model="query.role" clearable placeholder="用户角色"><ElOption label="普通用户" value="USER"/><ElOption label="管理员" value="ADMIN"/></ElSelect><ElButton type="primary" @click="search">查询</ElButton><ElButton @click="reset">重置</ElButton></div>
<ElTable v-loading="loading" :data="rows" empty-text="暂无用户"><ElTableColumn prop="id" label="ID" min-width="175"/><ElTableColumn label="用户" min-width="180"><template #default="scope"><div class="user-cell"><img v-if="scope.row.avatarUrl" :src="resolveImageUrl(scope.row.avatarUrl)" alt="用户头像"/><span v-else>{{scope.row.nickname?.slice(0,1)}}</span><div><strong>{{scope.row.nickname}}</strong><small>@{{scope.row.username}}</small></div></div></template></ElTableColumn><ElTableColumn prop="school" label="学校" min-width="140" show-overflow-tooltip/><ElTableColumn prop="email" label="邮箱" min-width="190"/><ElTableColumn label="角色" width="100"><template #default="scope"><StatusTag :status="scope.row.role"/></template></ElTableColumn><ElTableColumn label="状态" width="90"><template #default="scope"><StatusTag :status="scope.row.enabled?'ENABLED':'DISABLED'"/></template></ElTableColumn><ElTableColumn label="最后登录" min-width="165"><template #default="scope">{{format(scope.row.lastLoginTime)}}</template></ElTableColumn><ElTableColumn label="注册时间" min-width="165"><template #default="scope">{{format(scope.row.createTime)}}</template></ElTableColumn><ElTableColumn label="操作" width="150" fixed="right"><template #default="scope"><ElButton link type="primary" @click="show(scope.row)">详情</ElButton><ElButton v-if="scope.row.role!=='ADMIN'" link :type="scope.row.enabled?'danger':'success'" @click="toggle(scope.row)">{{scope.row.enabled?'禁用':'启用'}}</ElButton></template></ElTableColumn></ElTable>
<ElPagination background layout="total, sizes, prev, pager, next" :current-page="query.page" :page-size="query.size" :page-sizes="[10,15,30,50]" :total="total" @current-change="(p:number)=>{query.page=p;load()}" @size-change="(s:number)=>{query.size=s;query.page=1;load()}"/></section>
<ElDrawer v-model="drawer" title="用户详情" size="480px"><div v-loading="detailLoading" v-if="detail" class="detail-stack"><div class="detail-hero"><span class="large-avatar">{{detail.user.nickname.slice(0,1)}}</span><div><h2>{{detail.user.nickname}}</h2><p>@{{detail.user.username}}</p><StatusTag :status="detail.user.enabled?'ENABLED':'DISABLED'"/></div></div><div class="detail-stats"><div><strong>{{detail.goodsCount}}</strong><span>发布商品</span></div><div><strong>{{detail.buyingOrderCount}}</strong><span>购买订单</span></div><div><strong>{{detail.sellingOrderCount}}</strong><span>出售订单</span></div></div><ElDescriptions :column="1" border><ElDescriptionsItem label="用户ID">{{detail.user.id}}</ElDescriptionsItem><ElDescriptionsItem label="角色"><StatusTag :status="detail.user.role"/></ElDescriptionsItem><ElDescriptionsItem label="学校">{{detail.user.school}}</ElDescriptionsItem><ElDescriptionsItem label="邮箱">{{detail.user.email}}</ElDescriptionsItem><ElDescriptionsItem label="注册时间">{{format(detail.user.createTime)}}</ElDescriptionsItem><ElDescriptionsItem label="最后登录">{{format(detail.user.lastLoginTime)}}</ElDescriptionsItem></ElDescriptions></div></ElDrawer>
</div></template>
