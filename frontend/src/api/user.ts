import { http } from './http'
import type {
  ApiResponse,
  LoginPayload,
  LoginResult,
  RegisterPayload,
  UpdateProfilePayload,
  UserProfile,
} from '@/types/api'

export async function registerUser(payload: RegisterPayload): Promise<UserProfile> {
  const response = await http.post<ApiResponse<UserProfile>>('/auth/register', payload)
  return response.data.data
}

export async function loginUser(payload: LoginPayload): Promise<LoginResult> {
  const response = await http.post<ApiResponse<LoginResult>>('/auth/login', payload)
  return response.data.data
}

export async function fetchCurrentUser(): Promise<UserProfile> {
  const response = await http.get<ApiResponse<UserProfile>>('/user/info')
  return response.data.data
}

export async function updateCurrentUser(payload: UpdateProfilePayload): Promise<UserProfile> {
  const response = await http.put<ApiResponse<UserProfile>>('/user/info', payload)
  return response.data.data
}

export async function uploadCurrentUserAvatar(file: File): Promise<UserProfile> {
  const formData = new FormData()
  formData.append('file', file)
  const response = await http.post<ApiResponse<UserProfile>>('/user/avatar', formData)
  return response.data.data
}
