import { ref } from 'vue'

const TOKEN_KEY = 'ct_access_token'
const USER_KEY = 'ct_login_user'
const PERMISSIONS_KEY = 'ct_permissions'
// 权限变更版本：保存/刷新/清空登录信息后自增，让依赖 hasPermission 的菜单、页签和按钮立即重新计算。
export const authVersion = ref(0)

function bumpAuthVersion() {
  authVersion.value += 1
}

// 保存登录令牌和用户信息，并按“记住登录”选择存储位置。
export function saveAuth(loginData, remember = true) {
  clearAuth()
  const storage = remember ? window.localStorage : window.sessionStorage
  storage.setItem(TOKEN_KEY, loginData.accessToken)
  storage.setItem(USER_KEY, JSON.stringify(loginData.user || {}))
  storage.setItem(PERMISSIONS_KEY, JSON.stringify(loginData.permissions || loginData.user?.permissions || []))
  bumpAuthVersion()
}

// 读取当前浏览器中保存的 JWT 令牌。
export function getToken() {
  return window.localStorage.getItem(TOKEN_KEY) || window.sessionStorage.getItem(TOKEN_KEY)
}

// 读取本地保存的登录用户信息，并兼容旧数据格式。
export function getStoredUser() {
  const raw = window.localStorage.getItem(USER_KEY) || window.sessionStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

// 读取当前员工页面动作权限。
export function getPermissions() {
  const raw = window.localStorage.getItem(PERMISSIONS_KEY) || window.sessionStorage.getItem(PERMISSIONS_KEY)
  if (!raw) return []
  try {
    const list = JSON.parse(raw)
    return Array.isArray(list) ? list : []
  } catch {
    return []
  }
}

// 判断是否拥有指定页面动作权限；管理员使用 *:* 通配。
export function hasPermission(resource, action = PERMISSION_ACTION.VIEW) {
  // 读取版本号建立响应式依赖：权限刷新后菜单、页签、按钮无需刷新页面即可重算。
  void authVersion.value
  const list = getPermissions()
  if (list.includes(`${PERMISSION_ACTION.ALL}:${PERMISSION_ACTION.ALL}`)) return true
  const normalized = resource.startsWith('/') ? resource : '/' + resource
  const base = normalized.includes('?') ? normalized.slice(0, normalized.indexOf('?')) : normalized
  return list.includes(`${normalized}:${action}`) || list.includes(`${normalized}:${PERMISSION_ACTION.ALL}`) ||
    list.includes(`${base}:${action}`) || list.includes(`${base}:${PERMISSION_ACTION.ALL}`) || list.includes(`${PERMISSION_ACTION.ALL}:${action}`)
}

// 使用最新 /auth/me 数据同步用户资料与权限。
export function updateAuthUser(user) {
  const storage = window.localStorage.getItem(TOKEN_KEY) ? window.localStorage : window.sessionStorage
  if (!storage.getItem(TOKEN_KEY)) return
  storage.setItem(USER_KEY, JSON.stringify(user || {}))
  storage.setItem(PERMISSIONS_KEY, JSON.stringify(user?.permissions || []))
  bumpAuthVersion()
}

// 清理登录令牌和用户缓存，退出当前会话；同时清空顶栏选中的公司，避免下个账号沿用。
export function clearAuth() {
  for (const storage of [window.localStorage, window.sessionStorage]) {
    storage.removeItem(TOKEN_KEY)
    storage.removeItem(USER_KEY)
    storage.removeItem(PERMISSIONS_KEY)
  }
  window.sessionStorage.removeItem('ct_current_company')
  bumpAuthVersion()
}

// 判断当前浏览器是否已保存有效登录状态。
export function isAuthenticated() {
  return Boolean(getToken())
}
import { PERMISSION_ACTION } from '../constants/business'
