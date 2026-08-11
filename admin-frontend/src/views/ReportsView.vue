<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { handleReport, reports } from '@/api/admin'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import type { AdminReport } from '@/types/api'

const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const rows = ref<AdminReport[]>([])
const total = ref(0)
const selected = ref<AdminReport | null>(null)
const formRef = ref<FormInstance>()
const query = reactive({ page: 1, size: 15, keyword: '', status: '' })
const form = reactive({ status: 'RESOLVED' as 'RESOLVED' | 'REJECTED', handleResult: '' })
const rules: FormRules = { handleResult: [{ required: true, message: '请输入处理结果', trigger: 'blur' }, { min: 2, max: 500, message: '处理结果须为2-500个字符', trigger: 'blur' }] }
async function load() { loading.value = true; try { const data = await reports({ ...query, keyword: query.keyword || undefined, status: query.status || undefined }); rows.value = data.records; total.value = data.total } finally { loading.value = false } }
function search() { query.page = 1; void load() }
function open(row: AdminReport) { selected.value = row; form.status = 'RESOLVED'; form.handleResult = row.handleResult || ''; dialog.value = true }
async function submit() { if (!selected.value || !(await formRef.value?.validate().catch(() => false))) return; saving.value = true; try { await handleReport(selected.value.id, form.status, form.handleResult); ElMessage.success('举报处理完成'); dialog.value = false; await load() } finally { saving.value = false } }
onMounted(load)
</script>
<template><div><PageHeader title="举报审核" description="核实举报对象并记录平台处理人、结论和备注" /><section class="panel list-panel"><div class="filter-bar"><ElInput v-model="query.keyword" clearable placeholder="搜索举报原因或描述" @keyup.enter="search" /><ElSelect v-model="query.status" clearable placeholder="全部状态" @change="search"><ElOption label="待处理" value="PENDING" /><ElOption label="已解决" value="RESOLVED" /><ElOption label="已驳回" value="REJECTED" /></ElSelect><ElButton type="primary" @click="search">查询</ElButton></div><ElTable v-loading="loading" :data="rows" empty-text="暂无举报"><ElTableColumn prop="id" label="举报ID" min-width="175"/><ElTableColumn prop="reporterName" label="举报人" min-width="100" /><ElTableColumn label="被举报对象" min-width="180"><template #default="scope">{{ scope.row.goodsTitle || scope.row.reportedUserName || '-' }}</template></ElTableColumn><ElTableColumn prop="reason" label="举报原因" min-width="150" show-overflow-tooltip /><ElTableColumn label="状态" width="100"><template #default="scope"><StatusTag :status="scope.row.status" /></template></ElTableColumn><ElTableColumn prop="handlerName" label="处理人" min-width="100"/><ElTableColumn label="提交时间" min-width="165"><template #default="scope">{{ new Date(scope.row.createTime).toLocaleString('zh-CN') }}</template></ElTableColumn><ElTableColumn label="操作" width="100" fixed="right"><template #default="scope"><ElButton link type="primary" @click="open(scope.row)">{{scope.row.status==='PENDING'?'处理':'查看'}}</ElButton></template></ElTableColumn></ElTable><ElPagination v-if="total > query.size" background layout="total, prev, pager, next" :current-page="query.page" :page-size="query.size" :total="total" @current-change="(page: number) => { query.page = page; load() }" /></section><ElDialog v-model="dialog" :title="selected?.status==='PENDING'?'处理举报':'举报详情'" width="560px"><div v-if="selected" class="detail-stack"><ElDescriptions :column="1" border><ElDescriptionsItem label="举报人">{{selected.reporterName||selected.reporterId}}</ElDescriptionsItem><ElDescriptionsItem label="举报对象">{{selected.goodsTitle||selected.reportedUserName||'-'}}</ElDescriptionsItem><ElDescriptionsItem label="举报原因">{{selected.reason}}</ElDescriptionsItem><ElDescriptionsItem label="详细说明">{{selected.description}}</ElDescriptionsItem><ElDescriptionsItem v-if="selected.handlerName" label="处理人">{{selected.handlerName}}</ElDescriptionsItem><ElDescriptionsItem v-if="selected.handleTime" label="处理时间">{{new Date(selected.handleTime).toLocaleString('zh-CN')}}</ElDescriptionsItem></ElDescriptions><ElForm v-if="selected.status==='PENDING'" ref="formRef" :model="form" :rules="rules" label-position="top"><ElFormItem label="处理结论"><ElRadioGroup v-model="form.status"><ElRadioButton value="RESOLVED">举报成立</ElRadioButton><ElRadioButton value="REJECTED">驳回举报</ElRadioButton></ElRadioGroup></ElFormItem><ElFormItem label="处理备注" prop="handleResult"><ElInput v-model="form.handleResult" type="textarea" :rows="4" maxlength="500" show-word-limit /></ElFormItem></ElForm><div v-else class="report-summary"><strong>处理结果</strong><p>{{selected.handleResult||'无备注'}}</p></div></div><template #footer><ElButton @click="dialog = false">关闭</ElButton><ElButton v-if="selected?.status==='PENDING'" type="primary" :loading="saving" @click="submit">确认处理</ElButton></template></ElDialog></div></template>
