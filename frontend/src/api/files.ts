import { http } from './http'
import type { ApiResponse, ImageUploadResult } from '@/types/api'

export async function uploadGoodsImage(file: File): Promise<ImageUploadResult> {
  const formData = new FormData()
  formData.append('file', file)
  const response = await http.post<ApiResponse<ImageUploadResult>>('/upload/image', formData)
  return response.data.data
}
