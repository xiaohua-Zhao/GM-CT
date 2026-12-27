const { getPermissions, updateStoredUser } = require('./auth')

const ACTION = {
  ALL: '*',
  VIEW: 'view',
  ADD: 'add',
  EDIT: 'edit',
  DELETE: 'delete',
  APPROVE: 'approve'
}

// 小程序页面使用的后端页面资源，必须与后端 ApiPermissionRegistry 的映射保持一致，
// 否则会出现「页面看得到但接口 403」或「接口能调但页面被藏起来」。
const RESOURCE = {
  ORDERS: '/orders',
  PRODUCTION: '/production',
  REIMBURSE: '/finance?tab=finance-reimbursements',
  EQUIPMENT_DEVICES: '/equipment?tab=devices',
  EQUIPMENT_LOGS: '/equipment?tab=device-logs',
  WAGE_REPORT: '/wage?tab=wage-reports'
}

// 判断当前登录人是否拥有指定页面动作权限，通配规则与 Web 端一致（*:*、资源:*、*:动作）。
function hasPermission(resource, action = ACTION.VIEW) {
  if (!resource) return false
  const list = getPermissions()
  if (!Array.isArray(list) || !list.length) return false
  if (list.indexOf(`${ACTION.ALL}:${ACTION.ALL}`) >= 0) return true
  const text = String(resource)
  const normalized = text.charAt(0) === '/' ? text : `/${text}`
  const base = normalized.indexOf('?') >= 0 ? normalized.slice(0, normalized.indexOf('?')) : normalized
  return list.indexOf(`${normalized}:${action}`) >= 0 ||
    list.indexOf(`${normalized}:${ACTION.ALL}`) >= 0 ||
    list.indexOf(`${base}:${action}`) >= 0 ||
    list.indexOf(`${base}:${ACTION.ALL}`) >= 0 ||
    list.indexOf(`${ACTION.ALL}:${action}`) >= 0
}

// 任意一个资源满足即可，用于「设备台账 / 保养维修任一有权限就能进设备模块」这类场景。
function hasAnyPermission(resources, action = ACTION.VIEW) {
  const list = Array.isArray(resources) ? resources : [resources]
  return list.some(resource => hasPermission(resource, action))
}

// 页面入口鉴权：本地缓存权限未命中时，先用 /auth/me 刷新一次最新权限再判断；
// 仍未授权则置 denied 状态，由页面展示无权限占位并停止发起业务请求。
async function guardPage(page, resources, options = {}) {
  if (hasAnyPermission(resources, ACTION.VIEW)) return true
  try {
    const { request } = require('./request')
    const user = await request({ url: '/auth/me' })
    updateStoredUser(user)
  } catch (error) {
    // 刷新失败时按无权限处理
  }
  if (hasAnyPermission(resources, ACTION.VIEW)) return true
  if (page && typeof page.setData === 'function') {
    page.setData({
      denied: true,
      deniedMessage: options.message || '当前账号没有该模块的访问权限，请联系管理员开通',
      loading: false
    })
  }
  return false
}

// 无权限占位里的「返回工作台」按钮，同时提供给各页面在 Page 配置里直接挂载。
function goHome() {
  wx.switchTab({ url: '/pages/home/home' })
}

// 二级页面统一的「返回上一页」：有上一页就退回；页面栈只有一页（分享/扫码/手输路径直接进入）时兜底回工作台。
function goBack() {
  const pages = getCurrentPages()
  if (pages && pages.length > 1) {
    wx.navigateBack({ delta: 1, fail: () => goHome() })
    return
  }
  goHome()
}

module.exports = {
  ACTION,
  RESOURCE,
  hasPermission,
  hasAnyPermission,
  guardPage,
  goHome,
  goBack
}
