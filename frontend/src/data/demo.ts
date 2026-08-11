import advancedMathNotesImage from '@/assets/demo-goods/advanced-math-notes.jpg'
import badmintonRacketsImage from '@/assets/demo-goods/badminton-rackets.jpg'
import bluetoothHeadphonesImage from '@/assets/demo-goods/bluetooth-headphones.jpg'
import compactKeyboardImage from '@/assets/demo-goods/compact-keyboard.jpg'
import cyclingHelmetImage from '@/assets/demo-goods/cycling-helmet.jpg'
import dormStorageRackImage from '@/assets/demo-goods/dorm-storage-rack.jpg'
import hoodieImage from '@/assets/demo-goods/hoodie.jpg'
import java17BookImage from '@/assets/demo-goods/java17-book.jpg'
import javaIntroImage from '@/assets/demo-goods/java-intro.jpg'
import mechanicalKeyboardImage from '@/assets/demo-goods/mechanical-keyboard.jpg'
import monitorStandImage from '@/assets/demo-goods/monitor-stand.jpg'
import postgraduateEnglishImage from '@/assets/demo-goods/postgraduate-english.jpg'
import scientificCalculatorImage from '@/assets/demo-goods/scientific-calculator.jpg'
import studyLampImage from '@/assets/demo-goods/study-lamp.jpg'
import tabletStandImage from '@/assets/demo-goods/tablet-stand.jpg'
import trainingBasketballImage from '@/assets/demo-goods/training-basketball.jpg'
import warmDeskLampImage from '@/assets/demo-goods/warm-desk-lamp.jpg'
import { getDemoPublishedGoods } from '@/data/demoStorage'
import type { Category, GoodsDetail, GoodsListParams, GoodsSummary, PageResult, Seller } from '@/types/api'

export const demoCategories: Category[] = [
  { id: 'demo-digital', name: '数码电子' },
  { id: 'demo-books', name: '教材资料' },
  { id: 'demo-daily', name: '生活用品' },
  { id: 'demo-clothes', name: '服装配饰' },
  { id: 'demo-sports', name: '运动户外' },
  { id: 'demo-dorm', name: '宿舍好物' },
  { id: 'demo-entertainment', name: '乐器文娱' },
  { id: 'demo-other', name: '其他闲置' },
]

const category = (id: string) => demoCategories.find(item => item.id === id)!

const blfreeSeller: Seller = { id: 'demo-seller-blfree', nickname: 'blfree', school: '史莱姆学院' }
const campusShopSeller: Seller = { id: 'demo-seller-campus-shop', nickname: '校园好物演示店', school: '示例大学' }
const greenCycleSeller: Seller = { id: 'demo-seller-green-cycle', nickname: '绿色循环社', school: '示例大学' }

type DemoGoodsRecord = GoodsDetail & { coverImage: string }

const demoGoodsRecords: DemoGoodsRecord[] = [
  {
    id: 'demo-tablet-stand',
    title: '九成新可折叠平板电脑支架 桌面学习追剧支架',
    description: '九成新桌面平板电脑支架，平时主要放在宿舍书桌上使用，整体保存良好，无明显磕碰，功能正常。支持多角度调节，可以根据使用习惯调整观看角度，底部放置稳定，使用时不容易晃动。支架可折叠收纳，占用空间小，携带也比较方便。适合平板电脑、部分大屏手机使用，可用于上网课、看视频、学习、视频通话等场景。因闲置所以低价转让，校内可约地点当面交易。',
    price: 19.9,
    status: 'ON_SALE',
    category: category('demo-dorm'),
    coverImage: tabletStandImage,
    images: [tabletStandImage],
    seller: blfreeSeller,
    viewCount: 2,
    createTime: '2026-08-11T22:54:51',
    updateTime: '2026-08-11T22:54:51',
  },
  {
    id: 'demo-cycling-helmet',
    title: '校园通勤骑行头盔',
    description: '轻量通风设计，调节扣完好，适合校园骑行和短途通勤。',
    price: 49.5,
    status: 'ON_SALE',
    category: category('demo-sports'),
    coverImage: cyclingHelmetImage,
    images: [cyclingHelmetImage],
    seller: campusShopSeller,
    viewCount: 6,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-training-basketball',
    title: '室内外训练篮球',
    description: '球面纹理清晰、弹性正常，适合日常球场训练和体育课使用。',
    price: 58,
    status: 'ON_SALE',
    category: category('demo-sports'),
    coverImage: trainingBasketballImage,
    images: [trainingBasketballImage],
    seller: campusShopSeller,
    viewCount: 3,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-study-lamp',
    title: '宿舍学习护眼台灯',
    description: '亮度可调，灯臂角度灵活，适合晚间阅读和桌面学习。',
    price: 32,
    status: 'ON_SALE',
    category: category('demo-dorm'),
    coverImage: studyLampImage,
    images: [studyLampImage],
    seller: campusShopSeller,
    viewCount: 0,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-monitor-stand',
    title: '桌面显示器增高支架',
    description: '金属结构稳固，可收纳键盘和文具，适合宿舍小桌面提升空间利用率。',
    price: 45,
    status: 'ON_SALE',
    category: category('demo-dorm'),
    coverImage: monitorStandImage,
    images: [monitorStandImage],
    seller: campusShopSeller,
    viewCount: 0,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-bluetooth-headphones',
    title: '头戴式蓝牙耳机',
    description: '续航表现良好，耳罩干净，适合自习室听课、音乐和在线会议。',
    price: 76.5,
    status: 'ON_SALE',
    category: category('demo-digital'),
    coverImage: bluetoothHeadphonesImage,
    images: [bluetoothHeadphonesImage],
    seller: campusShopSeller,
    viewCount: 1,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-compact-keyboard',
    title: '紧凑型机械键盘',
    description: '宿舍桌面使用约一学期，按键反馈清晰，外观整洁，连接稳定。',
    price: 89,
    status: 'ON_SALE',
    category: category('demo-digital'),
    coverImage: compactKeyboardImage,
    images: [compactKeyboardImage],
    seller: campusShopSeller,
    viewCount: 1,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-scientific-calculator',
    title: '科学计算器九成新',
    description: '功能正常、按键灵敏，适合高数、统计和工科课程日常计算使用。',
    price: 39.9,
    status: 'ON_SALE',
    category: category('demo-digital'),
    coverImage: scientificCalculatorImage,
    images: [scientificCalculatorImage],
    seller: campusShopSeller,
    viewCount: 1,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-postgraduate-english',
    title: '考研英语真题与复习资料',
    description: '包含历年真题整理、阅读笔记和作文素材，资料分类清晰，可直接使用。',
    price: 42.8,
    status: 'ON_SALE',
    category: category('demo-books'),
    coverImage: postgraduateEnglishImage,
    images: [postgraduateEnglishImage],
    seller: campusShopSeller,
    viewCount: 0,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-java-intro',
    title: 'Java 程序设计入门教材',
    description: '适合零基础学习 Java，书页无缺失，重点章节有少量铅笔标注。',
    price: 35,
    status: 'ON_SALE',
    category: category('demo-books'),
    coverImage: javaIntroImage,
    images: [javaIntroImage],
    seller: campusShopSeller,
    viewCount: 1,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-advanced-math-notes',
    title: '高等数学教材与重点笔记',
    description: '教材保存完整，附带章节重点笔记和常用公式整理，适合大一复习与期末备考。',
    price: 28.5,
    status: 'ON_SALE',
    category: category('demo-books'),
    coverImage: advancedMathNotesImage,
    images: [advancedMathNotesImage],
    seller: campusShopSeller,
    viewCount: 9,
    createTime: '2026-08-09T14:31:20',
    updateTime: '2026-08-09T14:31:20',
  },
  {
    id: 'demo-dorm-storage-rack',
    title: '可折叠宿舍收纳架',
    description: '三层金属收纳架，可折叠，尺寸适合书桌侧边。',
    price: 36,
    status: 'ON_SALE',
    category: category('demo-dorm'),
    coverImage: dormStorageRackImage,
    images: [dormStorageRackImage],
    seller: greenCycleSeller,
    viewCount: 12,
    createTime: '2026-08-03T20:46:27',
    updateTime: '2026-08-03T20:46:27',
  },
  {
    id: 'demo-badminton-rackets',
    title: '入门羽毛球拍一对',
    description: '轻量球拍两支，附拍套，适合体育课和日常锻炼。',
    price: 58,
    status: 'ON_SALE',
    category: category('demo-sports'),
    coverImage: badmintonRacketsImage,
    images: [badmintonRacketsImage],
    seller: blfreeSeller,
    viewCount: 32,
    createTime: '2026-08-03T20:46:27',
    updateTime: '2026-08-03T20:46:27',
  },
  {
    id: 'demo-hoodie',
    title: '春秋连帽卫衣',
    description: 'M 码，穿过两次，已清洗，无污渍和破损。',
    price: 69,
    status: 'ON_SALE',
    category: category('demo-clothes'),
    coverImage: hoodieImage,
    images: [hoodieImage],
    seller: greenCycleSeller,
    viewCount: 14,
    createTime: '2026-08-03T20:46:27',
    updateTime: '2026-08-03T20:46:27',
  },
  {
    id: 'demo-warm-desk-lamp',
    title: '宿舍暖光台灯',
    description: '三档亮度可调，Type-C 供电，适合夜间阅读。',
    price: 45,
    status: 'ON_SALE',
    category: category('demo-daily'),
    coverImage: warmDeskLampImage,
    images: [warmDeskLampImage],
    seller: greenCycleSeller,
    viewCount: 18,
    createTime: '2026-08-03T20:46:27',
    updateTime: '2026-08-03T20:46:27',
  },
  {
    id: 'demo-java17-book',
    title: 'Java 17 核心技术教材',
    description: '课程结束后闲置，书页整洁，重点章节有少量铅笔标注。',
    price: 32,
    status: 'ON_SALE',
    category: category('demo-books'),
    coverImage: java17BookImage,
    images: [java17BookImage],
    seller: blfreeSeller,
    viewCount: 21,
    createTime: '2026-08-03T20:46:27',
    updateTime: '2026-08-03T20:46:27',
  },
  {
    id: 'demo-mechanical-keyboard',
    title: '九成新机械键盘',
    description: '青轴机械键盘，功能正常，附原装数据线，可在校内当面试用。',
    price: 128,
    status: 'ON_SALE',
    category: category('demo-digital'),
    coverImage: mechanicalKeyboardImage,
    images: [mechanicalKeyboardImage],
    seller: blfreeSeller,
    viewCount: 48,
    createTime: '2026-08-03T20:46:27',
    updateTime: '2026-08-03T20:46:27',
  },
]

export const demoGoods: GoodsSummary[] = demoGoodsRecords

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

export function getDemoGoodsPage(params: GoodsListParams): PageResult<GoodsSummary> {
  const keyword = params.keyword?.trim().toLocaleLowerCase('zh-CN') ?? ''
  const records = getAllDemoGoods()
    .filter(item => !keyword || item.title.toLocaleLowerCase('zh-CN').includes(keyword))
    .filter(item => (
      !params.categoryId
      || item.category.id === params.categoryId
      || (params.categoryId === 'demo-daily' && item.category.id === 'demo-dorm')
    ))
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
  return demoGoodsRecords.find(goods => goods.id === id) ?? null
}
