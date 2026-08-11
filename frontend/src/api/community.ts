import { http } from './http'
import type { ApiResponse, PublicNotice, ReportSubmission } from '@/types/api'

export async function fetchPublishedNotices(size = 5): Promise<PublicNotice[]> {
  return (await http.get<ApiResponse<PublicNotice[]>>('/notices', { params: { size } })).data.data
}

export async function createGoodsReport(payload: { goodsId: string; reason: string; description: string }): Promise<ReportSubmission> {
  return (await http.post<ApiResponse<ReportSubmission>>('/reports', payload)).data.data
}
