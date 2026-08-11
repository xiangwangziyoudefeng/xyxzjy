<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { getGoodsCover, getGoodsPlaceholder, resolveGoodsImageUrl, type GoodsImageLike } from '@/utils/goods'

const props = withDefaults(defineProps<{ goods: GoodsImageLike; src?: string | null; alt?: string; eager?: boolean }>(), {
  src: undefined, alt: '商品图片', eager: false,
})
const requested = computed(() => props.src === undefined ? getGoodsCover(props.goods) : resolveGoodsImageUrl(props.src) ?? getGoodsPlaceholder(props.goods))
const current = ref(requested.value)
const loaded = ref(false)
const fallbackApplied = ref(current.value === getGoodsPlaceholder(props.goods))

watch(requested, (value) => {
  current.value = value
  loaded.value = false
  fallbackApplied.value = value === getGoodsPlaceholder(props.goods)
})

function handleError(event: Event) {
  if (fallbackApplied.value) {
    const image = event.currentTarget as HTMLImageElement | null
    if (image) image.onerror = null
    return
  }
  fallbackApplied.value = true
  loaded.value = false
  current.value = getGoodsPlaceholder(props.goods)
}
</script>

<template>
  <span class="goods-image" :class="{ 'is-loaded': loaded }">
    <span v-if="!loaded" class="goods-image-skeleton" aria-hidden="true" />
    <img :src="current" :alt="alt" :loading="eager ? 'eager' : 'lazy'" decoding="async" @load="loaded=true" @error="handleError" />
  </span>
</template>

<style scoped>
.goods-image { display: block; position: relative; width: 100%; height: 100%; overflow: hidden; background: #edf5f0; }
.goods-image img { width: 100%; height: 100%; opacity: 0; object-fit: cover; transition: opacity .25s ease, transform .25s ease; }
.goods-image.is-loaded img { opacity: 1; }
.goods-image-skeleton { position: absolute; inset: 0; background: linear-gradient(100deg,#edf5f0 20%,#f7faf8 40%,#edf5f0 60%); background-size: 200% 100%; animation: goods-shimmer 1.3s ease-in-out infinite; }
@keyframes goods-shimmer { to { background-position-x: -200%; } }
@media (prefers-reduced-motion: reduce) { .goods-image img { transition: none; }.goods-image-skeleton { animation: none; } }
</style>
