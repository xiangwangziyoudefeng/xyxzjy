export function resolveImageUrl(source?: string | null): string | null {
  const value = source?.trim()
  if (!value) return null
  if (/^https?:\/\//i.test(value)) {
    try {
      return new URL(value).port === '9001' ? null : value
    } catch {
      return null
    }
  }
  if (value.startsWith('/api/')) return value
  if (value.startsWith('/uploads/')) return `/api${value}`
  if (value.startsWith('/storage/')) return value
  if (value.startsWith('goods/') || value.startsWith('avatars/')) {
    const baseUrl = String(import.meta.env.VITE_IMAGE_OBJECT_BASE_URL ?? '').replace(/\/$/, '')
    return baseUrl ? `${baseUrl}/${value}` : null
  }
  return value
}
