const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { RESOURCE, guardPage, goHome, goBack } = require('../../utils/permissions')
const { ORDER_STATUS_TEXT, ORDER_REVIEW_TEXT } = require('../../utils/constants')

Page({
  data: { denied: false, deniedMessage: '', id: null, order: null, items: [], finance: null, loading: true },

  goHome,
  goBack,

  async onLoad(options) {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ id: options.id })
    if (!(await guardPage(this, RESOURCE.ORDERS))) return
    this.loadDetail()
  },

  async loadDetail() {
    if (!this.data.id) return
    this.setData({ loading: true })
    try {
      const detail = await request({ url: `/od/order/${this.data.id}` })
      const order = detail.order || {}
      const items = (detail.items || []).map(row => ({
        ...row,
        amountText: Number(row.amount || 0).toFixed(2)
      }))
      this.setData({
        order: {
          ...order,
          statusText: ORDER_STATUS_TEXT[order.status] || '未知',
          reviewText: ORDER_REVIEW_TEXT[order.reviewResult] || '未评审',
          amountText: Number(order.amountTotal || 0).toFixed(2),
          costText: Number(order.costPlan || 0).toFixed(2),
          deliveryText: order.deliveryDatePlan || '未设置'
        },
        items
      })
      try {
        const finance = await request({ url: `/od/order/${this.data.id}/finance-progress` })
        this.setData({
          finance: {
            ...finance,
            totalText: Number(finance.totalAmount || 0).toFixed(2),
            settledText: Number(finance.settledAmount || 0).toFixed(2),
            outstandingText: Number(finance.outstandingAmount || 0).toFixed(2),
            rate: Number(finance.progressRate || 0).toFixed(1)
          }
        })
      } catch (financeError) {
        this.setData({ finance: null })
      }
    } catch (error) {
      wx.showToast({ title: error.message || '订单详情加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  }
})