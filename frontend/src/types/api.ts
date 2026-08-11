export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: string
  requestId?: string
}

export interface UserProfile {
  id: string
  username: string
  nickname: string
  school: string
  email: string
  avatarUrl: string | null
  bio: string | null
  role: string
  createTime: string
  updateTime: string
}

export interface RegisterPayload {
  username: string
  password: string
  nickname: string
  school: string
  email: string
}

export interface LoginPayload {
  username: string
  password: string
}

export interface LoginResult {
  token: string
  refreshToken: string
  tokenType: 'Bearer'
  expiresIn: number
  refreshExpiresIn: number
  user: UserProfile
}

export interface UpdateProfilePayload {
  nickname: string
  school: string
  email: string
  avatarUrl?: string
  bio?: string
}

export interface Category {
  id: string
  name: string
}

export interface Seller {
  id: string
  nickname: string
  school: string
}

export interface GoodsSummary {
  id: string
  title: string
  price: number
  status: 'PENDING' | 'ON_SALE' | 'REJECTED' | 'RESERVED' | 'SOLD' | 'OFF_SHELF'
  category: Category
  coverImage: string | null
  seller: Seller | null
  viewCount: number
  createTime: string
}

export interface GoodsDetail {
  id: string
  title: string
  description: string
  price: number
  status: GoodsSummary['status']
  category: Category
  images: string[]
  seller: Seller
  viewCount: number
  createTime: string
  updateTime: string
}

export interface GoodsPayload {
  title: string
  description: string
  price: number
  categoryId: string
  images: string[]
}

export interface GoodsListParams {
  page: number
  size: number
  categoryId?: string
  keyword?: string
  sort?: 'newest' | 'popular' | 'price_asc' | 'price_desc'
}

export interface ImageUploadResult {
  objectName: string
  url: string
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
  pages: number
}

export type OrderStatus = 'WAIT_CONFIRM' | 'TRADING' | 'FINISHED' | 'CANCEL'
export type OrderRole = 'BUYER' | 'SELLER'

export interface OrderUser {
  id: string
  nickname: string
  school: string
}

export interface Order {
  id: string
  orderNo: string
  goodsId: string
  goodsTitle: string
  goodsCover: string
  amount: number
  status: OrderStatus
  currentUserRole: OrderRole
  buyer: OrderUser
  seller: OrderUser
  finishTime: string | null
  cancelTime: string | null
  createTime: string
  updateTime: string
}

export interface OrderListParams {
  page: number
  size: number
  role: OrderRole
  status?: OrderStatus
}

export interface ChatMessage {
  id: string
  senderId: string
  receiverId: string
  content: string
  createTime: string
}

export interface ChatUser {
  id: string
  nickname: string
  school: string
  online: boolean
}

export interface Conversation {
  counterpart: ChatUser
  lastMessage: ChatMessage
}

export interface FavoriteStatus {
  favorited: boolean
}

export interface FavoriteGoods {
  goodsId: string
  title: string
  price: number
  status: GoodsSummary['status']
  coverImage: string | null
  seller: Seller
  favoritedAt: string
}

export interface Review {
  id: string
  orderId: string
  goodsId: string
  reviewer: Seller
  reviewedUser: Seller
  rating: number
  content: string
  createTime: string
}

export interface PublicNotice {
  id: string
  title: string
  content: string
  publishTime: string
}

export interface ReportSubmission {
  id: string
  goodsId: string
  reason: string
  description: string
  status: 'PENDING'
  createTime: string
}

export interface AdminStatistics {
  userCount: number
  goodsCount: number
  orderCount: number
  pendingReportCount: number
}

export interface AdminUser {
  id: string
  username: string
  nickname: string
  school: string
  email: string
  role: 'USER' | 'ADMIN'
  enabled: boolean
  lastLoginTime: string | null
  createTime: string
}

export interface AdminGoods {
  id: string
  title: string
  price: number
  status: 'PENDING' | 'ON_SALE' | 'REJECTED' | 'RESERVED' | 'SOLD' | 'OFF_SHELF'
  coverImage: string | null
  sellerId: string
  sellerName: string
  createTime: string
}

export interface AdminReport {
  id: string
  reporterId: string
  reporterName: string | null
  reportedUserId: string | null
  reportedUserName: string | null
  goodsId: string | null
  goodsTitle: string | null
  reason: string
  description: string
  status: 'PENDING' | 'RESOLVED' | 'REJECTED'
  handlerId: string | null
  handleResult: string | null
  handleTime: string | null
  createTime: string
}

export interface AdminListParams {
  page: number
  size: number
  keyword?: string
  status?: string
}
