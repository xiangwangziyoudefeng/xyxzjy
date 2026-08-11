<script setup lang="ts">
const props = defineProps<{ status: string }>()
const labels: Record<string, string> = { PENDING: '待处理', ON_SALE: '在售', REJECTED: '已拒绝', RESERVED: '交易中', SOLD: '已售出', OFF_SHELF: '已下架', WAIT_CONFIRM: '待确认', TRADING: '交易中', FINISHED: '已完成', CANCEL: '已取消', RESOLVED: '已解决', ENABLED: '启用', DISABLED: '禁用', ADMIN: '管理员', USER: '普通用户', DRAFT: '草稿', PUBLISHED: '已发布', OFFLINE: '已下架', SUCCESS: '成功' }
</script>
<template><span class="status-tag" :class="`tag-${props.status.toLowerCase()}`">{{ labels[props.status] || props.status }}</span></template>
