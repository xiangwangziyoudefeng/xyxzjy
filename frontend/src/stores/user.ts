import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { fetchCurrentUser, loginUser } from '@/api/user'
import type { LoginPayload, UserProfile } from '@/types/api'

const TOKEN_KEY = 'campus-market-token'
const USER_KEY = 'campus-market-user'
const REFRESH_KEY = 'campus-market-refresh-token'

function loadStoredUser(): UserProfile | null {
  const value = localStorage.getItem(USER_KEY)
  if (!value) return null
  try {
    return JSON.parse(value) as UserProfile
  } catch {
    localStorage.removeItem(USER_KEY)
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) ?? '')
  const user = ref<UserProfile | null>(loadStoredUser())
  const isAuthenticated = computed(() => Boolean(token.value))

  function persistUser(profile: UserProfile) {
    user.value = profile
    localStorage.setItem(USER_KEY, JSON.stringify(profile))
  }

  async function login(payload: LoginPayload) {
    const result = await loginUser(payload)
    token.value = result.token
    localStorage.setItem(TOKEN_KEY, result.token)
    localStorage.setItem(REFRESH_KEY, result.refreshToken)
    persistUser(result.user)
  }

  async function loadProfile() {
    persistUser(await fetchCurrentUser())
  }

  function setProfile(profile: UserProfile) {
    persistUser(profile)
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    localStorage.removeItem(REFRESH_KEY)
  }

  return { token, user, isAuthenticated, login, loadProfile, setProfile, logout }
})
