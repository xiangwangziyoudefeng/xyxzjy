<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import {
  auditAdminGoods,
  deleteAdminGoods,
  fetchAdminGoods,
  fetchAdminReports,
  fetchAdminStatistics,
  fetchAdminUsers,
  handleAdminReport,
  updateAdminUserStatus,
} from '@/api/admin'
import ImageWithFallback from '@/components/ImageWithFallback.vue'
import type { AdminGoods, AdminListParams, AdminReport, AdminStatistics, AdminUser } from '@/types/api'
import { getApiErrorMessage } from '@/utils/apiError'

const activeTab = ref('users')
const loading = ref(false)
const statistics = ref<AdminStatistics>({ userCount: 0, goodsCount: 0, orderCount: 0, pendingReportCount: 0 })
const users = ref<AdminUser[]>([])
const goods = ref<AdminGoods[]>([])
const reports = ref<AdminReport[]>([])
const userTotal = ref(0)
const goodsTotal = ref(0)
const reportTotal = ref(0)
const userQuery = reactive<AdminListParams>({ page: 1, size: 10 })
const goodsQuery = reactive<AdminListParams>({ page: 1, size: 10, status: 'PENDING' })
const reportQuery = reactive<AdminListParams>({ page: 1, size: 10, status: 'PENDING' })

const goodsStatusLabels: Record<string, string> = {
  PENDING: '待审核', ON_SALE: '在售', REJECTED: '审核拒绝', RESERVED: '交易锁定', SOLD: '已售出', OFF_SHELF: '已下架',
}
const reportStatusLabels: Record<string, string> = { PENDING: '待处理', RESOLVED: '已处理', REJECTED: '已驳回' }

function formatTime(value: string | null) {
  return value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '—'
}

async function loadStatistics() {
  statistics.value = await fetchAdminStatistics()
}

async function loadUsers() {
  loading.value = true
  try {
    const result = await fetchAdminUsers(userQuery)
    users.value = result.records
    userTotal.value = result.total
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '用户列表加载失败'))
  } finally {
    loading.value = false
  }
}

async function loadGoods() {
  loading.value = true
  try {
    const result = await fetchAdminGoods(goodsQuery)
    goods.value = result.records
    goodsTotal.value = result.total
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '商品列表加载失败'))
  } finally {
    loading.value = false
  }
}

async function loadReports() {
  loading.value = true
  try {
    const result = await fetchAdminReports(reportQuery)
    reports.value = result.records
    reportTotal.value = result.total
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '举报列表加载失败'))
  } finally {
    loading.value = false
  }
}

function searchUsers() { userQuery.page = 1; loadUsers() }
function searchGoods() { goodsQuery.page = 1; loadGoods() }
function searchReports() { reportQuery.page = 1; loadReports() }

async function toggleUser(user: AdminUser) {
  const action = user.enabled ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${action}用户“${user.nickname}”吗？`, `${action}用户`, { type: 'warning' })
    await updateAdminUserStatus(user.id, !user.enabled)
    ElMessage.success(`用户已${action}`)
    await Promise.all([loadUsers(), loadStatistics()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(getApiErrorMessage(error, `${action}失败`))
  }
}

async function auditGoods(item: AdminGoods, decision: 'APPROVED' | 'REJECTED') {
  try {
    await ElMessageBox.confirm(
      `确定${decision === 'APPROVED' ? '通过' : '拒绝'}商品“${item.title}”吗？`,
      '商品审核', { type: decision === 'APPROVED' ? 'success' : 'warning' },
    )
    await auditAdminGoods(item.id, decision)
    ElMessage.success('审核结果已保存')
    await loadGoods()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(getApiErrorMessage(error, '商品审核失败'))
  }
}

async function removeGoods(item: AdminGoods) {
  try {
    await ElMessageBox.confirm(`违规商品“${item.title}”删除后将不再展示，是否继续？`, '删除违规商品', { type: 'error' })
    await deleteAdminGoods(item.id)
    ElMessage.success('违规商品已删除')
    await Promise.all([loadGoods(), loadStatistics()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(getApiErrorMessage(error, '删除失败'))
  }
}

async function handleReport(item: AdminReport, status: 'RESOLVED' | 'REJECTED') {
  try {
    const result = await ElMessageBox.prompt('请输入处理说明（必填）', status === 'RESOLVED' ? '处理举报' : '驳回举报', {
      inputValidator: (value) => Boolean(value?.trim()) || '请输入处理说明',
      inputPlaceholder: '说明核查结果及采取的措施',
      confirmButtonText: '提交',
    })
    await handleAdminReport(item.id, status, result.value.trim())
    ElMessage.success('举报处理结果已保存')
    await Promise.all([loadReports(), loadStatistics()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(getApiErrorMessage(error, '举报处理失败'))
  }
}

function onTabChange(name: string | number) {
  const tab = String(name)
  if (tab === 'users') loadUsers()
  if (tab === 'goods') loadGoods()
  if (tab === 'reports') loadReports()
}

onMounted(async () => {
  try {
    await Promise.all([loadStatistics(), loadUsers()])
  } catch (error) {
    ElMessage.error(getApiErrorMessage(error, '统计数据加载失败'))
  }
})
</script>

<template>
  <section class="admin-page" aria-labelledby="admin-title">
    <div class="admin-heading">
      <div><p class="eyebrow">ADMIN CONSOLE</p><h1 id="admin-title">校园市场管理后台</h1></div>
      <span>仅管理员可访问</span>
    </div>

    <div class="admin-statistics">
      <article><span>用户数量</span><strong>{{ statistics.userCount }}</strong></article>
      <article><span>商品数量</span><strong>{{ statistics.goodsCount }}</strong></article>
      <article><span>订单数量</span><strong>{{ statistics.orderCount }}</strong></article>
      <article><span>待处理举报</span><strong>{{ statistics.pendingReportCount }}</strong></article>
    </div>

    <div class="admin-panel">
      <ElTabs v-model="activeTab" @tab-change="onTabChange">
        <ElTabPane label="用户管理" name="users">
          <div class="admin-toolbar">
            <ElInput v-model="userQuery.keyword" clearable placeholder="用户名、昵称、学校或邮箱" @keyup.enter="searchUsers" />
            <ElSelect v-model="userQuery.status" clearable placeholder="全部状态" @change="searchUsers">
              <ElOption label="已启用" value="ENABLED" /><ElOption label="已禁用" value="DISABLED" />
            </ElSelect>
            <ElButton type="primary" @click="searchUsers">查询</ElButton>
          </div>
          <ElTable v-loading="loading" :data="users" stripe>
            <ElTableColumn prop="username" label="用户名" min-width="130" />
            <ElTableColumn prop="nickname" label="昵称" min-width="120" />
            <ElTableColumn prop="school" label="学校" min-width="150" />
            <ElTableColumn prop="email" label="邮箱" min-width="210" />
            <ElTableColumn label="角色" width="90"><template #default="scope"><ElTag>{{ scope.row.role }}</ElTag></template></ElTableColumn>
            <ElTableColumn label="状态" width="90"><template #default="scope"><ElTag :type="scope.row.enabled ? 'success' : 'danger'">{{ scope.row.enabled ? '启用' : '禁用' }}</ElTag></template></ElTableColumn>
            <ElTableColumn label="操作" width="100"><template #default="scope"><ElButton v-if="scope.row.role !== 'ADMIN'" link :type="scope.row.enabled ? 'danger' : 'success'" @click="toggleUser(scope.row)">{{ scope.row.enabled ? '禁用' : '启用' }}</ElButton></template></ElTableColumn>
          </ElTable>
          <ElPagination v-if="userTotal > userQuery.size" background layout="prev, pager, next" :total="userTotal" :page-size="userQuery.size" :current-page="userQuery.page" @current-change="(page: number) => { userQuery.page = page; loadUsers() }" />
        </ElTabPane>

        <ElTabPane label="商品审核" name="goods">
          <div class="admin-toolbar">
            <ElInput v-model="goodsQuery.keyword" clearable placeholder="商品标题或描述" @keyup.enter="searchGoods" />
            <ElSelect v-model="goodsQuery.status" clearable placeholder="全部状态" @change="searchGoods">
              <ElOption v-for="(label, value) in goodsStatusLabels" :key="value" :label="label" :value="value" />
            </ElSelect>
            <ElButton type="primary" @click="searchGoods">查询</ElButton>
          </div>
          <ElTable v-loading="loading" :data="goods" stripe>
            <ElTableColumn label="商品" min-width="260"><template #default="scope"><div class="admin-goods-cell"><ImageWithFallback :src="scope.row.coverImage" :alt="scope.row.title" /><div><strong>{{ scope.row.title }}</strong><span>卖家：{{ scope.row.sellerName }}</span></div></div></template></ElTableColumn>
            <ElTableColumn label="价格" width="110"><template #default="scope">¥{{ Number(scope.row.price).toFixed(2) }}</template></ElTableColumn>
            <ElTableColumn label="状态" width="110"><template #default="scope"><ElTag>{{ goodsStatusLabels[scope.row.status] }}</ElTag></template></ElTableColumn>
            <ElTableColumn label="发布时间" width="180"><template #default="scope">{{ formatTime(scope.row.createTime) }}</template></ElTableColumn>
            <ElTableColumn label="操作" width="210"><template #default="scope"><ElButton link type="success" :disabled="scope.row.status === 'RESERVED' || scope.row.status === 'SOLD'" @click="auditGoods(scope.row, 'APPROVED')">通过</ElButton><ElButton link type="warning" :disabled="scope.row.status === 'RESERVED' || scope.row.status === 'SOLD'" @click="auditGoods(scope.row, 'REJECTED')">拒绝</ElButton><ElButton link type="danger" @click="removeGoods(scope.row)">删除</ElButton></template></ElTableColumn>
          </ElTable>
          <ElPagination v-if="goodsTotal > goodsQuery.size" background layout="prev, pager, next" :total="goodsTotal" :page-size="goodsQuery.size" :current-page="goodsQuery.page" @current-change="(page: number) => { goodsQuery.page = page; loadGoods() }" />
        </ElTabPane>

        <ElTabPane label="举报管理" name="reports">
          <div class="admin-toolbar">
            <ElInput v-model="reportQuery.keyword" clearable placeholder="举报原因或描述" @keyup.enter="searchReports" />
            <ElSelect v-model="reportQuery.status" clearable placeholder="全部状态" @change="searchReports"><ElOption v-for="(label, value) in reportStatusLabels" :key="value" :label="label" :value="value" /></ElSelect>
            <ElButton type="primary" @click="searchReports">查询</ElButton>
          </div>
          <ElTable v-loading="loading" :data="reports" stripe>
            <ElTableColumn prop="reason" label="举报原因" min-width="140" />
            <ElTableColumn prop="description" label="详细说明" min-width="240" show-overflow-tooltip />
            <ElTableColumn label="举报对象" min-width="170"><template #default="scope">{{ scope.row.goodsTitle || scope.row.reportedUserName || '—' }}</template></ElTableColumn>
            <ElTableColumn label="举报人" width="120"><template #default="scope">{{ scope.row.reporterName || '未知' }}</template></ElTableColumn>
            <ElTableColumn label="状态" width="100"><template #default="scope"><ElTag>{{ reportStatusLabels[scope.row.status] }}</ElTag></template></ElTableColumn>
            <ElTableColumn label="操作" width="150"><template #default="scope"><template v-if="scope.row.status === 'PENDING'"><ElButton link type="success" @click="handleReport(scope.row, 'RESOLVED')">处理</ElButton><ElButton link type="info" @click="handleReport(scope.row, 'REJECTED')">驳回</ElButton></template><span v-else>{{ scope.row.handleResult }}</span></template></ElTableColumn>
          </ElTable>
          <ElPagination v-if="reportTotal > reportQuery.size" background layout="prev, pager, next" :total="reportTotal" :page-size="reportQuery.size" :current-page="reportQuery.page" @current-change="(page: number) => { reportQuery.page = page; loadReports() }" />
        </ElTabPane>
      </ElTabs>
    </div>
  </section>
</template>
