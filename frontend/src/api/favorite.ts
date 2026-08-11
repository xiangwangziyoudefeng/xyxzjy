import { http } from './http'
import type { ApiResponse, FavoriteGoods, FavoriteStatus, PageResult } from '@/types/api'

export async function fetchFavoriteStatus(goodsId: string): Promise<boolean> {
  const response = await http.get<ApiResponse<FavoriteStatus>>(`/favorites/${goodsId}/status`)
  return response.data.data.favorited
}

export async function addFavorite(goodsId: string): Promise<boolean> {
  const response = await http.post<ApiResponse<FavoriteStatus>>(`/favorites/${goodsId}`)
  return response.data.data.favorited
}

export async function removeFavorite(goodsId: string): Promise<boolean> {
  const response = await http.delete<ApiResponse<FavoriteStatus>>(`/favorites/${goodsId}`)
  return response.data.data.favorited
}

export async function fetchMyFavorites(page = 1, size = 12): Promise<PageResult<FavoriteGoods>> {
  const response = await http.get<ApiResponse<PageResult<FavoriteGoods>>>('/favorites/my', { params: { page, size } })
  return response.data.data
}
