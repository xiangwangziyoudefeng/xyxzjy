import axios, { type InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { ApiResponse } from '@/types/api'

const TOKEN_KEY = 'campus-market-admin-token'
const REFRESH_KEY = 'campus-market-admin-refresh-token'
interface RetryConfig extends InternalAxiosRequestConfig { _retry?: boolean }
let refreshRequest: Promise<string> | null = null
let lastMessage = ''
let lastMessageAt = 0
const AUTH_NOTICE_KEY = 'campus-market-admin-auth-notice'

function clearSessionAndRedirect() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(REFRESH_KEY)
  localStorage.removeItem('campus-market-admin-user')
  if (location.pathname === '/login') return
  sessionStorage.setItem(AUTH_NOTICE_KEY, '管理员登录已失效，请重新登录')
  const redirect = `${location.pathname}${location.search}${location.hash}`
  location.assign(`/login?expired=1&redirect=${encodeURIComponent(redirect)}`)
}

export const request = axios.create({ baseURL: '/api', timeout: 12000 })

request.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

request.interceptors.response.use(
  (response) => response,
  async (error: unknown) => {
    if (axios.isAxiosError<ApiResponse<unknown>>(error)) {
      const status = error.response?.status
      const config = error.config as RetryConfig | undefined
      const refreshToken = localStorage.getItem(REFRESH_KEY)
      if (status === 401 && config && !config._retry && refreshToken && !config.url?.includes('/auth/')) {
        config._retry = true
        try {
          refreshRequest ??= axios.post<ApiResponse<import('@/types/api').LoginResult>>('/api/auth/refresh', { refreshToken }).then(({ data }) => {
            localStorage.setItem(TOKEN_KEY, data.data.token); localStorage.setItem(REFRESH_KEY, data.data.refreshToken); return data.data.token
          }).finally(() => { refreshRequest = null })
          config.headers.Authorization = `Bearer ${await refreshRequest}`
          return request(config)
        } catch { /* continue to logout */ }
      }
      const message = error.response?.data?.message || (status ? `请求失败（${status}）` : '无法连接后端服务')
      if (status === 401) {
        clearSessionAndRedirect()
        return Promise.reject(error)
      }
      if (message !== lastMessage || Date.now() - lastMessageAt > 1800) {
        ElMessage.error(message)
        lastMessage = message
        lastMessageAt = Date.now()
      }
    }
    return Promise.reject(error)
  },
)
