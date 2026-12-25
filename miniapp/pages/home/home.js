const { request } = require('../../utils/request')
const { getToken, getStoredUser, updateStoredUser } = require('../../utils/auth')
const { ACTION, RESOURCE, hasAnyPermission } = require('../../utils/permissions')

Page({
  data: {
    user: null,
    roleText: '',
    loading: false,
    modules: [
      { key: 'plan', icon: '🗓️', name: '生产计划', description: '查看计划进度、工序与下发', enabled: true, resources: [RESOURCE.PRODUCTION] },
      { key: 'report', icon: '✍️', name: '计件报工', description: '选择工序、填写件数、提交报工', enabled: true, resources: [RESOURCE.WAGE_REPORT] },
      { key: 'reimburse', icon: '🧾', name: '报账管理', description: '查询报账单、审批与报销状态', enabled: true, resources: [RESOURCE.REIMBURSE] },
      { key: 'wage', icon: '💰', name: '我的工资', description: '按月查看计件工资与报工明细', enabled: true, resources: [RESOURCE.WAGE_REPORT] },
      { key: 'equipment', icon: '⚙️', name: '设备管理', description: '设备台账与保养维修记录', enabled: true, resources: [RESOURCE.EQUIPMENT_DEVICES, RESOURCE.EQUIPMENT_LOGS] },
      { key: 'orders', icon: '📋', name: '订单管理', description: '查询订单、交期和进度', enabled: true, resources: [RESOURCE.ORDERS] },
      { key: 'samples', icon: '🧵', name: '样衣管理', description: '样衣确认与附件查看', enabled: false, resources: ['/samples'] },
      { key: 'quality', icon: '🔍', name: '质检管理', description: '质检提交与返修处理', enabled: false, resources: ['/quality'] },
      { key: 'warehouse', icon: '📦', name: '仓库管理', description: '扫码入库、出库和盘点', enabled: false, resources: ['/warehouse'] }
    ],
    visibleModules: []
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
    this.setData({ user, roleText: roleNames.join('、') || '员工' })
    getApp().globalData.user = user
    this.applyModules()
  },

  // 只展示当前角色有查看权限的模块
  applyModules() {
    const visibleModules = this.data.modules.filter(item => hasAnyPermission(item.resources || [], ACTION.VIEW))
    this.setData({ visibleModules })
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
    const module = this.data.modules.find(item => item.key === key)
    if (!module) return
    if (!hasAnyPermission(module.resources || [], ACTION.VIEW)) {
      wx.showToast({ title: '当前账号无该模块权限', icon: 'none' })
      return
    }
    if (!module.enabled) {
      wx.showToast({ title: '该模块将在后续版本接入', icon: 'none' })
      return
    }
    if (key === 'report') {
      wx.switchTab({ url: '/pages/report/report' })
      return
    }
    if (key === 'wage') {
      wx.switchTab({ url: '/pages/wage/wage' })
      return
    }
    if (key === 'orders') {
      wx.switchTab({ url: '/pages/orders/orders' })
      return
    }
    if (key === 'plan') {
      wx.navigateTo({ url: '/pages/production-plan/production-plan' })
      return
    }
    if (key === 'reimburse') {
      wx.navigateTo({ url: '/pages/reimburse/reimburse' })
      return
    }
    if (key === 'equipment') {
      wx.navigateTo({ url: '/pages/equipment/equipment' })
      return
    }
    wx.showToast({ title: '该模块将在后续版本接入', icon: 'none' })
  }
})
