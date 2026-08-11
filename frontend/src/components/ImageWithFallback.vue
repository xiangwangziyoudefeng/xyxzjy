<script setup lang="ts">
import { ref, watch } from 'vue'

import fallbackImage from '@/assets/images/goods-placeholder.svg'
import { resolveImageUrl } from '@/utils/image'

const props = withDefaults(defineProps<{
  src?: string | null
  alt?: string
}>(), {
  src: null,
  alt: '商品图片',
})

const initialSource = resolveImageUrl(props.src)
const currentSource = ref(initialSource ?? fallbackImage)
const usingFallback = ref(!initialSource)

watch(() => props.src, (source) => {
  const resolved = resolveImageUrl(source)
  currentSource.value = resolved ?? fallbackImage
  usingFallback.value = !resolved
})

function useFallback(event: Event) {
  if (usingFallback.value || currentSource.value === fallbackImage) return
  usingFallback.value = true
  currentSource.value = fallbackImage
  const image = event.currentTarget as HTMLImageElement | null
  if (image) image.onerror = null
}
</script>

<template>
  <img
    class="image-with-fallback"
    :class="{ 'is-fallback': usingFallback }"
    :src="currentSource"
    :alt="alt"
    loading="lazy"
    decoding="async"
    @error="useFallback"
  />
</template>

<style scoped>
.image-with-fallback {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}
</style>
