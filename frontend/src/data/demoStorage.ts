import type { GoodsDetail, Order, UserProfile } from '@/types/api'

const USER_KEY = 'campus-market-user'
const TOKEN_KEY = 'campus-market-token'
const FAVORITES_KEY = 'campus-market-demo-favorites'
const ORDERS_KEY = 'campus-market-demo-orders'
const GOODS_KEY = 'campus-market-demo-goods'

export const defaultDemoUser: UserProfile = {
  id: 'demo-experience-user',
  username: 'campus_demo',
  nickname: '校园体验用户',
  school: 'Campus Market 校园',
  email: 'demo@campus.market',
  avatarUrl: null,
  bio: '喜欢发现校园里的实用好物，也乐于让闲置继续发挥价值。',
  role: 'USER',
  createTime: '2026-08-01T09:00:00',
  updateTime: '2026-08-01T09:00:00',
}

function readJson<T>(key: string, fallback: T): T {
  const value = localStorage.getItem(key)
  if (!value) return fallback
  try {
    return JSON.parse(value) as T
  } catch {
    localStorage.removeItem(key)
    return fallback
  }
}

export function getDemoUser(): UserProfile {
  return readJson<UserProfile>(USER_KEY, defaultDemoUser)
}

export function saveDemoSession(profile: UserProfile = defaultDemoUser) {
  localStorage.setItem(TOKEN_KEY, 'demo-session-token')
  localStorage.setItem(USER_KEY, JSON.stringify(profile))
  return profile
}

export function getDemoFavoriteIds(): string[] {
  return readJson<string[]>(FAVORITES_KEY, [])
}

export function isDemoFavorite(goodsId: string) {
  return getDemoFavoriteIds().includes(goodsId)
}

export function toggleDemoFavorite(goodsId: string) {
  const ids = getDemoFavoriteIds()
  const favorited = !ids.includes(goodsId)
  localStorage.setItem(FAVORITES_KEY, JSON.stringify(favorited ? [...ids, goodsId] : ids.filter(id => id !== goodsId)))
  return favorited
}

export function removeDemoFavorite(goodsId: string) {
  localStorage.setItem(FAVORITES_KEY, JSON.stringify(getDemoFavoriteIds().filter(id => id !== goodsId)))
}

export function getDemoOrders(): Order[] {
  return readJson<Order[]>(ORDERS_KEY, [])
}

export function createDemoOrder(goods: GoodsDetail): Order {
  const now = new Date().toISOString()
  const suffix = Date.now().toString()
  const buyer = getDemoUser()
  const order: Order = {
    id: `demo-order-${suffix}`,
    orderNo: `CM-DEMO-${suffix.slice(-10)}`,
    goodsId: goods.id,
    goodsTitle: goods.title,
    goodsCover: goods.images[0] ?? '',
    amount: goods.price,
    status: 'WAIT_CONFIRM',
    currentUserRole: 'BUYER',
    buyer: { id: buyer.id, nickname: buyer.nickname, school: buyer.school },
    seller: goods.seller,
    finishTime: null,
    cancelTime: null,
    createTime: now,
    updateTime: now,
  }
  localStorage.setItem(ORDERS_KEY, JSON.stringify([order, ...getDemoOrders()]))
  return order
}

export function saveDemoOrder(order: Order) {
  localStorage.setItem(ORDERS_KEY, JSON.stringify([order, ...getDemoOrders().filter(item => item.id !== order.id)]))
}

export function getDemoPublishedGoods(): GoodsDetail[] {
  return readJson<GoodsDetail[]>(GOODS_KEY, [])
}

export function saveDemoPublishedGoods(goods: GoodsDetail) {
  localStorage.setItem(GOODS_KEY, JSON.stringify([goods, ...getDemoPublishedGoods().filter(item => item.id !== goods.id)]))
}

export function removeDemoPublishedGoods(goodsId: string) {
  localStorage.setItem(GOODS_KEY, JSON.stringify(getDemoPublishedGoods().filter(item => item.id !== goodsId)))
}
