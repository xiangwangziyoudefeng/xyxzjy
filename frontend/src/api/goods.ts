import { http } from './http'
import type {
  ApiResponse,
  Category,
  GoodsDetail,
  GoodsListParams,
  GoodsPayload,
  GoodsSummary,
  PageResult,
} from '@/types/api'

export async function fetchCategories(): Promise<Category[]> {
  const response = await http.get<ApiResponse<Category[]>>('/categories')
  return response.data.data
}

export async function fetchGoodsList(params: GoodsListParams): Promise<PageResult<GoodsSummary>> {
  const response = await http.get<ApiResponse<PageResult<GoodsSummary>>>('/goods/list', { params })
  return response.data.data
}

export async function fetchMyGoods(params: GoodsListParams): Promise<PageResult<GoodsSummary>> {
  const response = await http.get<ApiResponse<PageResult<GoodsSummary>>>('/goods/my', { params })
  return response.data.data
}

export async function fetchGoodsDetail(id: string): Promise<GoodsDetail> {
  const response = await http.get<ApiResponse<GoodsDetail>>(`/goods/${id}`)
  return response.data.data
}

export async function fetchManageGoodsDetail(id: string): Promise<GoodsDetail> {
  const response = await http.get<ApiResponse<GoodsDetail>>(`/goods/${id}/manage`)
  return response.data.data
}

export async function createGoods(payload: GoodsPayload): Promise<GoodsDetail> {
  const response = await http.post<ApiResponse<GoodsDetail>>('/goods', payload)
  return response.data.data
}

export async function updateGoods(id: string, payload: GoodsPayload): Promise<GoodsDetail> {
  const response = await http.put<ApiResponse<GoodsDetail>>(`/goods/${id}`, payload)
  return response.data.data
}

export async function deleteGoods(id: string): Promise<void> {
  await http.delete(`/goods/${id}`)
}
