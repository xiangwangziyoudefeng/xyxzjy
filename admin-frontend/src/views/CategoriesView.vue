<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { categories, removeCategory, saveCategory } from '@/api/admin'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import type { AdminCategory } from '@/types/api'

const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const rows = ref<AdminCategory[]>([])
const formRef = ref<FormInstance>()
const form = reactive({ id: '', name: '', sortOrder: 10, enabled: true })
const rules: FormRules = { name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }], sortOrder: [{ required: true, message: '请输入排序值', trigger: 'blur' }] }
async function load() { loading.value = true; try { rows.value = await categories() } finally { loading.value = false } }
function open(row?: AdminCategory) { Object.assign(form, row ? { id: row.id, name: row.name, sortOrder: row.sortOrder, enabled: row.enabled } : { id: '', name: '', sortOrder: 10, enabled: true }); dialog.value = true }
async function submit() { if (!(await formRef.value?.validate().catch(() => false))) return; saving.value = true; try { await saveCategory({ name: form.name, sortOrder: form.sortOrder, enabled: form.enabled }, form.id || undefined); ElMessage.success(form.id ? '分类已更新' : '分类已创建'); dialog.value = false; await load() } finally { saving.value = false } }
async function remove(row: AdminCategory) { await ElMessageBox.confirm(`确定删除分类“${row.name}”吗？有商品关联时系统会拒绝删除。`, '删除分类', { type: 'warning' }); await removeCategory(row.id); ElMessage.success('分类已删除'); await load() }
onMounted(load)
</script>
<template><div><PageHeader title="分类管理" description="维护用户端分类入口、排序和启用状态"><ElButton type="primary" @click="open()">新增分类</ElButton></PageHeader><section class="panel list-panel"><ElTable v-loading="loading" :data="rows" row-key="id" empty-text="暂无分类"><ElTableColumn prop="sortOrder" label="排序" width="100" /><ElTableColumn prop="name" label="分类名称" min-width="180" /><ElTableColumn prop="goodsCount" label="商品数量" width="120" /><ElTableColumn label="状态" width="110"><template #default="scope"><StatusTag :status="scope.row.enabled ? 'ENABLED' : 'DISABLED'" /></template></ElTableColumn><ElTableColumn label="创建时间" min-width="180"><template #default="scope">{{ new Date(scope.row.createTime).toLocaleString('zh-CN') }}</template></ElTableColumn><ElTableColumn label="操作" width="150" fixed="right"><template #default="scope"><ElButton link type="primary" @click="open(scope.row)">编辑</ElButton><ElButton link type="danger" @click="remove(scope.row)">删除</ElButton></template></ElTableColumn></ElTable></section><ElDialog v-model="dialog" :title="form.id ? '编辑分类' : '新增分类'" width="460px"><ElForm ref="formRef" :model="form" :rules="rules" label-position="top"><ElFormItem label="分类名称" prop="name"><ElInput v-model="form.name" maxlength="50" /></ElFormItem><ElFormItem label="排序值" prop="sortOrder"><ElInputNumber v-model="form.sortOrder" :min="0" :max="9999" /></ElFormItem><ElFormItem label="启用状态"><ElSwitch v-model="form.enabled" active-text="启用" inactive-text="停用" /></ElFormItem></ElForm><template #footer><ElButton @click="dialog = false">取消</ElButton><ElButton type="primary" :loading="saving" @click="submit">保存</ElButton></template></ElDialog></div></template>
