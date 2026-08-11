import { http } from './http'
import type { ApiResponse, PageResult, Review } from '@/types/api'

export async function createReview(payload: { orderId: string; rating: number; content: string }): Promise<Review> {
  return (await http.post<ApiResponse<Review>>('/reviews', payload)).data.data
}

export async function fetchGoodsReviews(goodsId: string, page = 1, size = 20): Promise<PageResult<Review>> {
  return (await http.get<ApiResponse<PageResult<Review>>>(`/reviews/goods/${goodsId}`, { params: { page, size } })).data.data
}

export async function fetchUserReviews(userId: string, page = 1, size = 20): Promise<PageResult<Review>> {
  return (await http.get<ApiResponse<PageResult<Review>>>(`/reviews/user/${userId}`, { params: { page, size } })).data.data
}
