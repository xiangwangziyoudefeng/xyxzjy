import booksImage from '@/assets/category/books.webp'
import clothesImage from '@/assets/category/clothes.webp'
import dailyImage from '@/assets/category/daily.webp'
import digitalImage from '@/assets/category/digital.webp'
import sportsImage from '@/assets/category/sports.webp'
import type { Category, GoodsSummary } from '@/types/api'

export const demoCategories: Category[] = [
  { id: 'demo-digital', name: '数码电子' },
  { id: 'demo-books', name: '教材资料' },
  { id: 'demo-daily', name: '生活用品' },
  { id: 'demo-sports', name: '运动户外' },
  { id: 'demo-clothes', name: '服装配饰' },
]

const seller = { id: 'demo-user', nickname: '校园同学', school: 'Campus Market' }
const createTime = '2026-08-01T10:00:00'

export const demoGoods: GoodsSummary[] = [
  { id: 'demo-keyboard', title: '粉色机械键盘', price: 129, status: 'ON_SALE', category: demoCategories[0]!, coverImage: digitalImage, seller, viewCount: 126, createTime },
  { id: 'demo-math-book', title: '高等数学教材与笔记', price: 26.8, status: 'ON_SALE', category: demoCategories[1]!, coverImage: booksImage, seller, viewCount: 98, createTime },
  { id: 'demo-lamp', title: '宿舍护眼台灯', price: 35, status: 'ON_SALE', category: demoCategories[2]!, coverImage: dailyImage, seller, viewCount: 87, createTime },
  { id: 'demo-basketball', title: '室内外训练篮球', price: 58, status: 'ON_SALE', category: demoCategories[3]!, coverImage: sportsImage, seller, viewCount: 143, createTime },
  { id: 'demo-hoodie', title: '校园休闲连帽卫衣', price: 69.9, status: 'ON_SALE', category: demoCategories[4]!, coverImage: clothesImage, seller, viewCount: 112, createTime },
]
