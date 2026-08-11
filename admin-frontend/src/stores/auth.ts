import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { currentUser, login } from '@/api/admin'
import type { UserProfile } from '@/types/api'

const TOKEN_KEY = 'campus-market-admin-token'
const USER_KEY = 'campus-market-admin-user'
const REFRESH_KEY = 'campus-market-admin-refresh-token'

function readUser(): UserProfile | null {
  try { return JSON.parse(localStorage.getItem(USER_KEY) || 'null') as UserProfile | null } catch { return null }
}

export const useAuthStore = defineStore('admin-auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref<UserProfile | null>(readUser())
  const isAdmin = computed(() => Boolean(token.value) && user.value?.role === 'ADMIN')

  async function signIn(username: string, password: string) {
    const result = await login(username, password)
    if (result.user.role !== 'ADMIN') throw new Error('当前账号没有管理员权限')
    token.value = result.token
    user.value = result.user
    localStorage.setItem(TOKEN_KEY, result.token)
    localStorage.setItem(REFRESH_KEY, result.refreshToken)
    localStorage.setItem(USER_KEY, JSON.stringify(result.user))
  }

  async function refresh() {
    const profile = await currentUser()
    if (profile.role !== 'ADMIN') throw new Error('当前账号没有管理员权限')
    user.value = profile
    localStorage.setItem(USER_KEY, JSON.stringify(profile))
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    localStorage.removeItem(REFRESH_KEY)
  }

  return { token, user, isAdmin, signIn, refresh, logout }
})
