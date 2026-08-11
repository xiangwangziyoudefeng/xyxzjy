export interface ApiResponse<T> { code: number; message: string; data: T; timestamp: string; requestId?: string }
export interface PageResult<T> { records: T[]; total: number; page: number; size: number; pages: number }
export interface UserProfile { id: string; username: string; nickname: string; school: string; email: string; avatarUrl: string | null; role: 'USER' | 'ADMIN'; createTime: string }
export interface LoginResult { token: string; refreshToken: string; tokenType: 'Bearer'; expiresIn: number; refreshExpiresIn: number; user: UserProfile }
export interface AdminStatistics { userCount: number; goodsCount: number; onSaleGoodsCount: number; soldGoodsCount: number; pendingGoodsCount: number; orderCount: number; finishedOrderCount: number; finishedOrderAmount: number; pendingReportCount: number; todayUserCount: number; todayGoodsCount: number }
export interface AdminUser { id: string; username: string; nickname: string; school: string; email: string; avatarUrl: string | null; role: 'USER' | 'ADMIN'; enabled: boolean; lastLoginTime: string | null; createTime: string }
export interface AdminUserDetail { user: AdminUser; goodsCount: number; buyingOrderCount: number; sellingOrderCount: number }
export interface AdminGoods { id: string; title: string; price: number; status: string; coverImage: string; sellerId: string; sellerName: string; createTime: string }
export interface AdminGoodsDetail extends AdminGoods { description: string; categoryId: string; categoryName: string; sellerUsername: string; images: string[]; viewCount: number; updateTime: string }
export interface AdminGoodsUpdatePayload { title: string; description: string; price: number; categoryId: string; images: string[] }
export interface ImageUploadResult { objectName: string; url: string }
export interface AdminOrder { id: string; orderNo: string; goodsId: string; goodsTitle: string; goodsCover: string; amount: number; status: string; buyerId: string; buyerName: string; sellerId: string; sellerName: string; createTime: string; finishTime: string | null; cancelTime: string | null }
export interface AdminCategory { id: string; name: string; sortOrder: number; enabled: boolean; goodsCount: number; createTime: string }
export interface AdminReport { id: string; reporterId: string; reporterName: string | null; reportedUserId: string | null; reportedUserName: string | null; goodsId: string | null; goodsTitle: string | null; reason: string; description: string; status: string; handlerId: string | null; handlerName: string | null; handleResult: string | null; handleTime: string | null; createTime: string }
export interface ListParams { page: number; size: number; keyword?: string; status?: string; role?: string; categoryId?: string; sellerKeyword?: string; buyerKeyword?: string; module?: string; startDate?: string; endDate?: string }
export interface AdminReview { id: string; orderId: string; goodsId: string; reviewer: { id: string; nickname: string; school: string }; reviewedUser: { id: string; nickname: string; school: string }; rating: number; content: string; createTime: string }
export interface SystemSettings { platformName: string; registrationEnabled: boolean; goodsAuditRequired: boolean; maxUploadSizeMb: number; allowedOrigins: string[]; redisRateLimitEnabled: boolean }
export interface TrendPoint { date: string; value: number }
export interface MetricPoint { name: string; value: number }
export interface AdminDashboard { summary: AdminStatistics; userTrend: TrendPoint[]; goodsTrend: TrendPoint[]; categoryDistribution: MetricPoint[]; goodsStatusDistribution: MetricPoint[]; latestUsers: AdminUser[]; latestGoods: AdminGoods[]; pendingReports: AdminReport[]; recentOrders: AdminOrder[] }
export interface AdminNotice { id: string; title: string; content: string; status: 'DRAFT' | 'PUBLISHED' | 'OFFLINE'; publisherId: string; publisherName: string; publishTime: string | null; createTime: string; updateTime: string }
export interface AdminOperationLog { id: string; adminId: string; adminName: string; module: string; action: string; targetType: string | null; targetId: string | null; detail: string | null; ipAddress: string | null; result: string; createTime: string }
