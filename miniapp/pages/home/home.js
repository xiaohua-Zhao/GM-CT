const { request } = require('../../utils/request')
const { getToken, getStoredUser, updateStoredUser } = require('../../utils/auth')
const { ACTION, RESOURCE, hasAnyPermission } = require('../../utils/permissions')
const { GROUPS, MODULES: BIZ_MODULES } = require('../../utils/bizRegistry')

// 已有专属页面的模块
const FEATURED_MODULES = [
  { key: 'orders', icon: '📋', name: '订单管理', description: '查询订单、交期和进度', group: 'biz', tab: true, url: '/pages/orders/orders', resources: [RESOURCE.ORDERS] },
  { key: 'plan', icon: '🗓️', name: '生产计划', description: '查看计划进度、工序与下发', group: 'biz', tab: false, url: '/pages/production-plan/production-plan', resources: [RESOURCE.PRODUCTION] },
  { key: 'report', icon: '✍️', name: '计件报工', description: '选择工序、填写件数、提交报工', group: 'other', tab: true, url: '/pages/report/report', resources: [RESOURCE.WAGE_REPORT] },
  { key: 'wage', icon: '💰', name: '我的工资', description: '按月查看计件工资与报工明细', group: 'other', tab: true, url: '/pages/wage/wage', resources: [RESOURCE.WAGE_REPORT] },
  { key: 'equipment', icon: '⚙️', name: '设备管理', description: '设备台账与保养维修记录', group: 'other', tab: false, url: '/pages/equipment/equipment', resources: [RESOURCE.EQUIPMENT_DEVICES, RESOURCE.EQUIPMENT_LOGS] }
]

// 配置驱动的通用业务页面（生产/业务、仓库、财务）
const REGISTRY_MODULES = BIZ_MODULES.map(mod => ({
  key: mod.key,
  icon: mod.icon,
  name: mod.name,
  description: mod.description,
  group: mod.group,
  tab: false,
  url: `/pages/biz-list/biz-list?key=${mod.key}`,
  resources: mod.resources || [mod.resource]
}))

const ALL_MODULES = [...FEATURED_MODULES, ...REGISTRY_MODULES]

Page({
  data: {
    user: null,
    roleText: '',
    avatarText: '员',
    loading: false,
    visibleSections: [],
    moduleCount: 0,
    hasModules: false
  },

  onShow() {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    const cached = getStoredUser()
    if (cached) this.applyUser(cached)
    this.loadProfile()
  },

  applyUser(user) {
    const roleNames = user?.roleNames || user?.roles || []
    const staffName = user?.staffName || '员工'
    this.setData({
      user,
      roleText: roleNames.join('、') || '员工',
      avatarText: staffName.slice(0, 1)
    })
    getApp().globalData.user = user
    this.applyModules()
  },

  // 只展示当前角色有查看权限的模块，并按分组渲染
  applyModules() {
    const visibleSections = GROUPS.map(group => ({
      key: group.key,
      name: group.name,
      modules: ALL_MODULES.filter(item => item.group === group.key && hasAnyPermission(item.resources || [], ACTION.VIEW))
    })).filter(section => section.modules.length)
    this.setData({
      visibleSections,
      moduleCount: visibleSections.reduce((sum, section) => sum + section.modules.length, 0),
      hasModules: visibleSections.length > 0
    })
  },

  async loadProfile() {
    if (this.data.loading) return
    this.setData({ loading: true })
    try {
      const user = await request({ url: '/auth/me' })
      updateStoredUser(user)
      this.applyUser(user)
    } catch (error) {
      wx.showToast({ title: error.message || '加载用户信息失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  openModule(event) {
    const key = event.currentTarget.dataset.key
    let module = null
    for (const section of this.data.visibleSections) {
      module = (section.modules || []).find(item => item.key === key)
      if (module) break
    }
    if (!module) {
      wx.showToast({ title: '当前账号无该模块权限', icon: 'none' })
      return
    }
    if (module.tab) {
      wx.switchTab({ url: module.url })
      return
    }
    wx.navigateTo({ url: module.url })
  }
})
