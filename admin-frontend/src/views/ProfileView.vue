<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const loading = ref(false)
onMounted(async () => { loading.value = true; try { await auth.refresh() } catch { ElMessage.error('管理员资料加载失败') } finally { loading.value = false } })
</script>
<template><div><PageHeader title="个人中心" description="查看当前登录的管理员信息" /><section v-loading="loading" class="panel profile-panel"><div class="profile-avatar">{{ auth.user?.nickname?.slice(0, 1) || '管' }}</div><div><span class="status-tag tag-admin">管理员</span><h2>{{ auth.user?.nickname }}</h2><p>@{{ auth.user?.username }}</p></div><dl><div><dt>所属学校</dt><dd>{{ auth.user?.school }}</dd></div><div><dt>邮箱</dt><dd>{{ auth.user?.email }}</dd></div><div><dt>账号创建时间</dt><dd>{{ auth.user?.createTime ? new Date(auth.user.createTime).toLocaleString('zh-CN') : '-' }}</dd></div></dl></section></div></template>
