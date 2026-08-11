import badminton from '@/assets/placeholders/badminton.svg'
import basketball from '@/assets/placeholders/basketball.svg'
import book from '@/assets/placeholders/book.svg'
import calculator from '@/assets/placeholders/calculator.svg'
import clothes from '@/assets/placeholders/clothes.svg'
import daily from '@/assets/placeholders/daily.svg'
import defaultImage from '@/assets/placeholders/default.svg'
import digital from '@/assets/placeholders/digital.svg'
import helmet from '@/assets/placeholders/helmet.svg'
import keyboard from '@/assets/placeholders/keyboard.svg'
import lamp from '@/assets/placeholders/lamp.svg'
import programmingBook from '@/assets/placeholders/programming-book.svg'
import sports from '@/assets/placeholders/sports.svg'
import storage from '@/assets/placeholders/storage.svg'
import { resolveImageUrl } from '@/utils/image'

export interface GoodsImageEntry { url?: string | null; imageUrl?: string | null; sortOrder?: number; sort_order?: number }
export interface GoodsImageLike {
  title?: string | null
  category?: { name?: string | null } | null
  coverImage?: string | null
  coverUrl?: string | null
  mainImage?: string | null
  image?: string | null
  imageUrl?: string | null
  images?: Array<string | GoodsImageEntry> | null
  goodsImages?: Array<string | GoodsImageEntry> | null
}

const serverPlaceholders = /(?:^|\/)(?:default-goods|goods-placeholder)\.svg(?:\?|$)/i

export function formatSchoolName(name?: string | null): string {
  const value = name?.trim()
  return !value || value === '示例大学' ? '史莱克学院' : value
}

export function resolveGoodsImageUrl(source?: string | null): string | null {
  const resolved = resolveImageUrl(source)
  return resolved && !serverPlaceholders.test(resolved) ? resolved : null
}

function entrySource(entry: string | GoodsImageEntry): string | null {
  return typeof entry === 'string' ? entry : entry.url ?? entry.imageUrl ?? null
}

function entryOrder(entry: string | GoodsImageEntry): number {
  return typeof entry === 'string' ? Number.MAX_SAFE_INTEGER : entry.sortOrder ?? entry.sort_order ?? Number.MAX_SAFE_INTEGER
}

export function getGoodsImages(goods: GoodsImageLike): string[] {
  const primary = [goods.coverImage, goods.coverUrl, goods.mainImage, goods.image, goods.imageUrl]
  const collection = [...(goods.images ?? []), ...(goods.goodsImages ?? [])]
    .slice().sort((a, b) => entryOrder(a) - entryOrder(b)).map(entrySource)
  return [...primary, ...collection]
    .map(resolveGoodsImageUrl)
    .filter((value, index, values): value is string => Boolean(value) && values.indexOf(value) === index)
}

export function getGoodsPlaceholder(goods: GoodsImageLike): string {
  const text = `${goods.title ?? ''} ${goods.category?.name ?? ''}`.toLowerCase()
  if (/计算器/.test(text)) return calculator
  if (/键盘|机械键盘/.test(text)) return keyboard
  if (/羽毛球|球拍/.test(text)) return badminton
  if (/篮球/.test(text)) return basketball
  if (/骑行|头盔/.test(text)) return helmet
  if (/java|编程|程序设计|代码/.test(text)) return programmingBook
  if (/教材|高数|数学|书|课本|笔记|资料/.test(text)) return book
  if (/台灯|护眼灯|灯具|暖光灯/.test(text)) return lamp
  if (/卫衣|衣服|服装|外套|配饰/.test(text)) return clothes
  if (/收纳|收纳架|置物/.test(text)) return storage
  if (/鼠标|耳机|数码|电脑|显示器|电子/.test(text)) return digital
  if (/足球|运动|健身|户外/.test(text)) return sports
  if (/生活|宿舍|日用/.test(text)) return daily
  return defaultImage
}

export function getGoodsCover(goods: GoodsImageLike): string {
  return getGoodsImages(goods)[0] ?? getGoodsPlaceholder(goods)
}
