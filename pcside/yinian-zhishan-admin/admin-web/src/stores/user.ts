import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as apiLogin, logout as apiLogout } from '@/api/auth'
import type { LoginRequest, LoginResponse, MenuNode } from '@/api/types'

const USER_INFO_KEY = 'userInfo'

interface StoredUserInfo {
  userId: number
  username: string
  realName: string
  menus: MenuNode[]
  permissions: string[]
  superAdmin: boolean
}

function loadUserInfo(): StoredUserInfo | null {
  try {
    const raw = localStorage.getItem(USER_INFO_KEY)
    return raw ? (JSON.parse(raw) as StoredUserInfo) : null
  } catch {
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('accessToken') || '')
  const refreshToken = ref<string>(localStorage.getItem('refreshToken') || '')
  const info = ref<StoredUserInfo | null>(loadUserInfo())

  const userId = computed(() => info.value?.userId ?? 0)
  const username = computed(() => info.value?.username ?? '')
  const realName = computed(() => info.value?.realName ?? '')
  const menus = computed<MenuNode[]>(() => info.value?.menus ?? [])
  const permissions = computed<string[]>(() => info.value?.permissions ?? [])
  const superAdmin = computed(() => !!info.value?.superAdmin)
  const isLoggedIn = computed(() => !!token.value)

  function setLoginData(data: LoginResponse) {
    token.value = data.accessToken
    refreshToken.value = data.refreshToken
    info.value = {
      userId: data.userId,
      username: data.username,
      realName: data.realName,
      menus: data.menus || [],
      permissions: data.permissions || [],
      superAdmin: !!data.superAdmin
    }
    localStorage.setItem('accessToken', data.accessToken)
    localStorage.setItem('refreshToken', data.refreshToken)
    localStorage.setItem(USER_INFO_KEY, JSON.stringify(info.value))
  }

  async function login(req: LoginRequest) {
    const data = await apiLogin(req)
    setLoginData(data)
  }

  async function logout() {
    try {
      await apiLogout()
    } catch {
      // 退出时忽略接口错误，本地状态照常清理
    }
    reset()
  }

  function reset() {
    token.value = ''
    refreshToken.value = ''
    info.value = null
    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem(USER_INFO_KEY)
  }

  /** 是否拥有某个权限码（超管恒为真） */
  function hasPerm(code: string): boolean {
    if (superAdmin.value) return true
    return permissions.value.includes(code)
  }

  return {
    token, refreshToken, userId, username, realName, menus, permissions, superAdmin,
    isLoggedIn, login, logout, reset, setLoginData, hasPerm
  }
})
