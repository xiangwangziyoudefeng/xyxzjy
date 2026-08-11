import { request } from './request'
import type { AdminCategory, AdminDashboard, AdminGoods, AdminGoodsDetail, AdminGoodsUpdatePayload, AdminNotice, AdminOperationLog, AdminOrder, AdminReport, AdminReview, AdminStatistics, AdminUser, AdminUserDetail, ApiResponse, ImageUploadResult, ListParams, LoginResult, PageResult, SystemSettings, UserProfile } from '@/types/api'

export async function login(username: string, password: string) { return (await request.post<ApiResponse<LoginResult>>('/auth/login', { username, password })).data.data }
export async function currentUser() { return (await request.get<ApiResponse<UserProfile>>('/user/info')).data.data }
export async function statistics() { return (await request.get<ApiResponse<AdminStatistics>>('/admin/statistics')).data.data }
export async function dashboard() { return (await request.get<ApiResponse<AdminDashboard>>('/admin/dashboard')).data.data }
export async function users(params: ListParams) { return (await request.get<ApiResponse<PageResult<AdminUser>>>('/admin/users', { params })).data.data }
export async function userDetail(id: string) { return (await request.get<ApiResponse<AdminUserDetail>>(`/admin/users/${id}`)).data.data }
export async function setUserStatus(id: string, enabled: boolean) { return (await request.put<ApiResponse<AdminUser>>(`/admin/users/${id}/status`, { enabled })).data.data }
export async function goods(params: ListParams) { return (await request.get<ApiResponse<PageResult<AdminGoods>>>('/admin/goods', { params })).data.data }
export async function goodsDetail(id: string) { return (await request.get<ApiResponse<AdminGoodsDetail>>(`/admin/goods/${id}`)).data.data }
export async function updateAdminGoods(id: string, payload: AdminGoodsUpdatePayload) { return (await request.put<ApiResponse<AdminGoods>>(`/admin/goods/${id}`, payload)).data.data }
export async function uploadAdminGoodsImage(file: File) {
  const form = new FormData()
  form.append('file', file)
  return (await request.post<ApiResponse<ImageUploadResult>>('/upload/image', form)).data.data
}
export async function auditGoods(id: string, decision: 'APPROVED' | 'REJECTED') { return (await request.put<ApiResponse<AdminGoods>>(`/admin/goods/${id}/audit`, { decision })).data.data }
export async function setGoodsStatus(id: string, status: 'ON_SALE' | 'OFF_SHELF') { return (await request.put<ApiResponse<AdminGoods>>(`/admin/goods/${id}/status`, { status })).data.data }
export async function removeGoods(id: string) { await request.delete(`/admin/goods/${id}`) }
export async function orders(params: ListParams) { return (await request.get<ApiResponse<PageResult<AdminOrder>>>('/admin/orders', { params })).data.data }
export async function orderDetail(id: string) { return (await request.get<ApiResponse<AdminOrder>>(`/admin/orders/${id}`)).data.data }
export async function categories() { return (await request.get<ApiResponse<AdminCategory[]>>('/admin/categories')).data.data }
export async function saveCategory(payload: { name: string; sortOrder: number; enabled: boolean }, id?: string) { return id ? (await request.put<ApiResponse<AdminCategory>>(`/admin/categories/${id}`, payload)).data.data : (await request.post<ApiResponse<AdminCategory>>('/admin/categories', payload)).data.data }
export async function removeCategory(id: string) { await request.delete(`/admin/categories/${id}`) }
export async function reports(params: ListParams) { return (await request.get<ApiResponse<PageResult<AdminReport>>>('/admin/reports', { params })).data.data }
export async function handleReport(id: string, status: 'RESOLVED' | 'REJECTED', handleResult: string) { return (await request.put<ApiResponse<AdminReport>>(`/admin/reports/${id}/handle`, { status, handleResult })).data.data }
export async function reviews(params: { page: number; size: number }) { return (await request.get<ApiResponse<PageResult<AdminReview>>>('/admin/reviews', { params })).data.data }
export async function removeReview(id: string) { await request.delete(`/admin/reviews/${id}`) }
export async function settings() { return (await request.get<ApiResponse<SystemSettings>>('/admin/settings')).data.data }
export async function administrators(params: ListParams) { return (await request.get<ApiResponse<PageResult<AdminUser>>>('/admin/admins', { params })).data.data }
export async function setAdministratorStatus(id: string, enabled: boolean) { return (await request.put<ApiResponse<AdminUser>>(`/admin/admins/${id}/status`, { enabled })).data.data }
export async function notices(params: ListParams) { return (await request.get<ApiResponse<PageResult<AdminNotice>>>('/admin/notices', { params })).data.data }
export async function saveNotice(payload: { title: string; content: string; status: AdminNotice['status'] }, id?: string) { return id ? (await request.put<ApiResponse<AdminNotice>>(`/admin/notices/${id}`, payload)).data.data : (await request.post<ApiResponse<AdminNotice>>('/admin/notices', payload)).data.data }
export async function removeNotice(id: string) { await request.delete(`/admin/notices/${id}`) }
export async function operationLogs(params: ListParams) { return (await request.get<ApiResponse<PageResult<AdminOperationLog>>>('/admin/logs', { params })).data.data }
