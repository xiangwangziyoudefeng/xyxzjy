import axios, { type InternalAxiosRequestConfig } from 'axios'
import type { ApiResponse, LoginResult } from '@/types/api'
import { isDemoMode } from '@/config/runtime'

interface RetryConfig extends InternalAxiosRequestConfig { _retry?: boolean }
let refreshRequest: Promise<string> | null = null
const AUTH_NOTICE_KEY = 'campus-market-auth-notice'

function clearSessionAndRedirect() {
  localStorage.removeItem('campus-market-token')
  localStorage.removeItem('campus-market-refresh-token')
  localStorage.removeItem('campus-market-user')
  if (window.location.hash.startsWith('#/login')) return
  sessionStorage.setItem(AUTH_NOTICE_KEY, '登录状态已失效，请重新登录')
  const redirect = window.location.hash.slice(1) || '/'
  window.location.assign(`${import.meta.env.BASE_URL}#/login?expired=1&redirect=${encodeURIComponent(redirect)}`)
}

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10_000,
})

http.interceptors.request.use((config) => {
  if (isDemoMode) return Promise.reject(new Error('Demo request blocked before network'))
  const token = localStorage.getItem('campus-market-token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  async (error) => {
    const config = error.config as RetryConfig | undefined
    const refreshToken = localStorage.getItem('campus-market-refresh-token')
    if (error.response?.status === 401 && config && !config._retry && refreshToken && !config.url?.includes('/auth/')) {
      config._retry = true
      try {
        refreshRequest ??= axios.post<ApiResponse<LoginResult>>(`${http.defaults.baseURL}/auth/refresh`, { refreshToken }).then(({ data }) => {
          localStorage.setItem('campus-market-token', data.data.token)
          localStorage.setItem('campus-market-refresh-token', data.data.refreshToken)
          return data.data.token
        }).finally(() => { refreshRequest = null })
        config.headers.Authorization = `Bearer ${await refreshRequest}`
        return http(config)
      } catch { /* fall through to logout */ }
    }
    if (error.response?.status === 401 && !config?.url?.endsWith('/login')) {
      clearSessionAndRedirect()
    }
    return Promise.reject(error)
  },
)
