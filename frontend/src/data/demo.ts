import booksImage from '@/assets/category/books.webp'
import clothesImage from '@/assets/category/clothes.webp'
import dailyImage from '@/assets/category/daily.webp'
import digitalImage from '@/assets/category/digital.webp'
import sportsImage from '@/assets/category/sports.webp'
import type { Category, GoodsDetail, GoodsListParams, GoodsSummary, PageResult } from '@/types/api'
import { getDemoPublishedGoods } from '@/data/demoStorage'

export const demoCategories: Category[] = [
  { id: 'demo-digital', name: '数码电子' },
  { id: 'demo-books', name: '教材资料' },
  { id: 'demo-daily', name: '生活用品' },
  { id: 'demo-sports', name: '运动户外' },
  { id: 'demo-clothes', name: '服装配饰' },
]

const seller = { id: 'demo-user', nickname: '校园同学', school: 'Campus Market 校园' }

export const demoGoods: GoodsSummary[] = [
  { id: 'demo-keyboard', title: '粉色机械键盘', price: 129, status: 'ON_SALE', category: demoCategories[0]!, coverImage: digitalImage, seller, viewCount: 126, createTime: '2026-08-10T16:20:00' },
  { id: 'demo-math-book', title: '高等数学教材与笔记', price: 26.8, status: 'ON_SALE', category: demoCategories[1]!, coverImage: booksImage, seller, viewCount: 98, createTime: '2026-08-09T12:10:00' },
  { id: 'demo-lamp', title: '宿舍护眼台灯', price: 35, status: 'ON_SALE', category: demoCategories[2]!, coverImage: dailyImage, seller, viewCount: 87, createTime: '2026-08-08T19:30:00' },
  { id: 'demo-basketball', title: '室内外训练篮球', price: 58, status: 'ON_SALE', category: demoCategories[3]!, coverImage: sportsImage, seller, viewCount: 143, createTime: '2026-08-07T15:00:00' },
  { id: 'demo-hoodie', title: '校园休闲连帽卫衣', price: 69.9, status: 'ON_SALE', category: demoCategories[4]!, coverImage: clothesImage, seller, viewCount: 112, createTime: '2026-08-06T09:40:00' },
]

export function getAllDemoGoods(): GoodsSummary[] {
  const published = getDemoPublishedGoods().map((item): GoodsSummary => ({
    id: item.id,
    title: item.title,
    price: item.price,
    status: item.status,
    category: item.category,
    coverImage: item.images[0] ?? null,
    seller: item.seller,
    viewCount: item.viewCount,
    createTime: item.createTime,
  }))
  return [...published, ...demoGoods]
}

const descriptions: Record<string, string> = {
  'demo-keyboard': '轻巧耐用的机械键盘，键帽和灯光状态良好，适合宿舍学习、编程与日常使用。',
  'demo-math-book': '高等数学教材配套课堂笔记，重点清晰，适合复习、预习和期末备考。',
  'demo-lamp': '宿舍书桌护眼台灯，亮度可调，光线柔和，适合晚间阅读和学习。',
  'demo-basketball': '室内外均可使用的训练篮球，手感稳定，适合日常练习和校园球场活动。',
  'demo-hoodie': '简洁百搭的校园休闲连帽卫衣，面料舒适，日常上课和运动都适合。',
}

export function getDemoGoodsPage(params: GoodsListParams): PageResult<GoodsSummary> {
  const keyword = params.keyword?.trim().toLocaleLowerCase('zh-CN') ?? ''
  const records = getAllDemoGoods()
    .filter(item => !keyword || item.title.toLocaleLowerCase('zh-CN').includes(keyword))
    .filter(item => !params.categoryId || item.category.id === params.categoryId)
    .slice()

  if (params.sort === 'price_asc') records.sort((a, b) => a.price - b.price)
  else if (params.sort === 'price_desc') records.sort((a, b) => b.price - a.price)
  else records.sort((a, b) => Date.parse(b.createTime) - Date.parse(a.createTime))

  const page = Math.max(1, params.page)
  const size = Math.max(1, params.size)
  const total = records.length
  const start = (page - 1) * size
  return {
    records: records.slice(start, start + size),
    total,
    page,
    size,
    pages: Math.ceil(total / size),
  }
}

export function getDemoGoodsDetail(id: string): GoodsDetail | null {
  const published = getDemoPublishedGoods().find(goods => goods.id === id)
  if (published) return published
  const item = demoGoods.find(goods => goods.id === id)
  if (!item?.seller || !item.coverImage) return null
  return {
    ...item,
    description: descriptions[item.id] ?? '来自校园同学的真实闲置好物。',
    images: [item.coverImage],
    seller: item.seller,
    updateTime: item.createTime,
  }
}
