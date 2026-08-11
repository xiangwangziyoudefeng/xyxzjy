export const defaultGoodsImage = '/api/uploads/default-goods.svg'
export function resolveImageUrl(source?: string | null): string {
  const value = source?.trim()
  if (!value) return defaultGoodsImage
  if (/^https?:\/\//i.test(value)) {
    try { return new URL(value).port === '9001' ? defaultGoodsImage : value } catch { return defaultGoodsImage }
  }
  if (value.startsWith('/api/')) return value
  if (value.startsWith('/uploads/')) return `/api${value}`
  if (value.startsWith('/storage/')) return value
  if (value.startsWith('goods/')) {
    const base = String(import.meta.env.VITE_IMAGE_OBJECT_BASE_URL || '/storage/campus-market').replace(/\/$/, '')
    return `${base}/${value}`
  }
  return value
}
