<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { settings } from '@/api/admin'
import PageHeader from '@/components/PageHeader.vue'
import type { SystemSettings } from '@/types/api'
const loading=ref(false);const config=ref<SystemSettings|null>(null)
onMounted(async()=>{loading.value=true;try{config.value=await settings()}finally{loading.value=false}})
</script>
<template><div v-loading="loading"><PageHeader title="系统设置" description="查看当前服务端生效的安全与业务策略"/><section v-if="config" class="panel settings-panel"><h2>平台配置</h2><ElDescriptions :column="1" border><ElDescriptionsItem label="应用名称">{{config.platformName}}</ElDescriptionsItem><ElDescriptionsItem label="开放注册"><ElTag :type="config.registrationEnabled?'success':'info'">{{config.registrationEnabled?'已启用':'已关闭'}}</ElTag></ElDescriptionsItem><ElDescriptionsItem label="商品审核"><ElTag type="warning">{{config.goodsAuditRequired?'必须审核':'无需审核'}}</ElTag></ElDescriptionsItem><ElDescriptionsItem label="图片上限">{{config.maxUploadSizeMb}} MB</ElDescriptionsItem><ElDescriptionsItem label="Redis 限流"><ElTag :type="config.redisRateLimitEnabled?'success':'info'">{{config.redisRateLimitEnabled?'已启用':'已关闭'}}</ElTag></ElDescriptionsItem><ElDescriptionsItem label="允许来源"><div class="origin-list"><code v-for="origin in config.allowedOrigins" :key="origin">{{origin}}</code></div></ElDescriptionsItem></ElDescriptions><p class="settings-note">企业环境配置通过环境变量和部署配置管理，避免网页端直接修改敏感参数。</p></section></div></template>
