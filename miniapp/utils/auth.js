const TOKEN_KEY = 'ct_access_token'
const USER_KEY = 'ct_login_user'
const PERMISSIONS_KEY = 'ct_permissions'

function saveAuth(loginData) {
  wx.setStorageSync(TOKEN_KEY, loginData.accessToken || '')
  wx.setStorageSync(USER_KEY, loginData.user || {})
  wx.setStorageSync(PERMISSIONS_KEY, loginData.permissions || loginData.user?.permissions || [])
}

function getToken() {
  return wx.getStorageSync(TOKEN_KEY) || ''
}

function getStoredUser() {
  return wx.getStorageSync(USER_KEY) || null
}

function getPermissions() {
  return wx.getStorageSync(PERMISSIONS_KEY) || []
}

function updateStoredUser(user) {
  wx.setStorageSync(USER_KEY, user || {})
  wx.setStorageSync(PERMISSIONS_KEY, user?.permissions || [])
}

function clearAuth() {
  wx.removeStorageSync(TOKEN_KEY)
  wx.removeStorageSync(USER_KEY)
  wx.removeStorageSync(PERMISSIONS_KEY)
}

module.exports = {
  saveAuth,
  getToken,
  getStoredUser,
  getPermissions,
  updateStoredUser,
  clearAuth
}