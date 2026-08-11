import { http } from './http'
import type {
  AdminGoods,
  AdminListParams,
  AdminReport,
  AdminStatistics,
  AdminUser,
  ApiResponse,
  PageResult,
} from '@/types/api'

export async function fetchAdminStatistics() {
  const response = await http.get<ApiResponse<AdminStatistics>>('/admin/statistics')
  return response.data.data
}

export async function fetchAdminUsers(params: AdminListParams) {
  const response = await http.get<ApiResponse<PageResult<AdminUser>>>('/admin/users', { params })
  return response.data.data
}

export async function updateAdminUserStatus(id: string, enabled: boolean) {
  const response = await http.put<ApiResponse<AdminUser>>(`/admin/users/${id}/status`, { enabled })
  return response.data.data
}

export async function fetchAdminGoods(params: AdminListParams) {
  const response = await http.get<ApiResponse<PageResult<AdminGoods>>>('/admin/goods', { params })
  return response.data.data
}

export async function auditAdminGoods(id: string, decision: 'APPROVED' | 'REJECTED') {
  const response = await http.put<ApiResponse<AdminGoods>>(`/admin/goods/${id}/audit`, { decision })
  return response.data.data
}

export async function deleteAdminGoods(id: string) {
  await http.delete(`/admin/goods/${id}`)
}

export async function fetchAdminReports(params: AdminListParams) {
  const response = await http.get<ApiResponse<PageResult<AdminReport>>>('/admin/reports', { params })
  return response.data.data
}

export async function handleAdminReport(
  id: string,
  status: 'RESOLVED' | 'REJECTED',
  handleResult: string,
) {
  const response = await http.put<ApiResponse<AdminReport>>(`/admin/reports/${id}/handle`, {
    status,
    handleResult,
  })
  return response.data.data
}
