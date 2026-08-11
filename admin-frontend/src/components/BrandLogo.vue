<script setup lang="ts">
import { computed, ref } from 'vue'
import logoDefault from '@/assets/brand/campus-market-logo-web.png'
import logoMark from '@/assets/brand/campus-market-mark-web.png'

const props = withDefaults(defineProps<{
  variant?: 'default' | 'admin' | 'compact'
  size?: number
  showSubtitle?: boolean
}>(), {
  variant: 'default',
  size: 42,
  showSubtitle: false,
})

const failed = ref(false)
const source = computed(() => props.variant === 'compact' ? logoMark : logoDefault)
const imageHeight = computed(() => props.variant === 'compact' ? props.size : Math.max(38, props.size))
</script>

<template>
  <span class="brand-logo" :class="`brand-logo--${variant}`">
    <img v-if="!failed" :src="source" alt="Campus Market 校园二手交易平台" :style="{ height: `${imageHeight}px` }" @error="failed = true" />
    <strong v-else>Campus Market</strong>
    <small v-if="showSubtitle">{{ variant === 'admin' ? '管理后台' : '校园二手交易平台' }}</small>
  </span>
</template>

<style scoped>
.brand-logo { display: inline-flex; min-width: 0; align-items: flex-start; flex-direction: column; justify-content: center; line-height: 1; }
.brand-logo img { display: block; width: auto; max-width: 100%; object-fit: contain; }
.brand-logo strong { color: #17352a; font-size: 1.05rem; white-space: nowrap; }
.brand-logo small { margin: 2px 0 0 54px; color: #789086; font-size: .58rem; font-weight: 700; letter-spacing: .12em; white-space: nowrap; }
.brand-logo--admin strong { color: #f3faf6; }
.brand-logo--admin small { margin: 8px 0 0; color: rgb(255 255 255 / 72%); font-size: .68rem; font-weight: 600; letter-spacing: .2em; }
.brand-logo--compact img { width: var(--brand-compact-size, auto); }
</style>
