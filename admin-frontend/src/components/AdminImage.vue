<script setup lang="ts">
import { ref, watch } from 'vue'
import { defaultGoodsImage, resolveImageUrl } from '@/utils/image'

const props = withDefaults(defineProps<{ src?: string | null; alt?: string }>(), { src: null, alt: '商品图片' })
const current = ref(resolveImageUrl(props.src))
const failed = ref(current.value === defaultGoodsImage)
watch(() => props.src, value => { current.value = resolveImageUrl(value); failed.value = current.value === defaultGoodsImage })
function fallback(event: Event) {
  if (failed.value) return
  failed.value = true
  current.value = defaultGoodsImage
  const image = event.currentTarget as HTMLImageElement | null
  if (image) image.onerror = null
}
</script>
<template><img :src="current" :alt="alt" loading="lazy" decoding="async" @error="fallback" /></template>
