const { request } = require('../../utils/request')
const { getToken, getStoredUser, updateStoredUser } = require('../../utils/auth')

Page({
  data: {
    user: null,
    roleText: '',
    loading: false,
    modules: [
      { key: 'report', icon: '✍️', name: '计件报工', description: '选择工序、填写件数、提交报工', enabled: true },
      { key: 'wage', icon: '💰', name: '我的工资', description: '按月查看计件工资与报工明细', enabled: true },
      { key: 'orders', icon: '📋', name: '订单管理', description: '查询订单、交期和进度', enabled: true },
      { key: 'samples', icon: '🧵', name: '样衣管理', description: '样衣确认与附件查看', enabled: false },
      { key: 'quality', icon: '🔍', name: '质检管理', description: '质检提交与返修处理', enabled: false },
      { key: 'warehouse', icon: '📦', name: '仓库管理', description: '扫码入库、出库和盘点', enabled: false }
    ]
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
    wx.showToast({ title: '该模块将在后续版本接入', icon: 'none' })
  }
})