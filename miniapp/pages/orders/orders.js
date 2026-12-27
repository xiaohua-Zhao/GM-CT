const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { RESOURCE, guardPage, goHome } = require('../../utils/permissions')
const { ORDER_STATUS_TEXT, ORDER_REVIEW_TEXT, ORDER_STATUS_CLASS } = require('../../utils/constants')

Page({
  data: {
    denied: false,
    deniedMessage: '',
    keyword: '',
    records: [],
    current: 1,
    size: 10,
    total: 0,
    loading: false,
    hasMore: true
  },

  goHome,

  async onShow() {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (!(await guardPage(this, RESOURCE.ORDERS))) return
    this.loadOrders(true)
  },

  onSearchInput(event) { this.setData({ keyword: event.detail.value }) },
  search() { this.loadOrders(true) },
  resetSearch() { this.setData({ keyword: '' }); this.loadOrders(true) },

  async loadOrders(reset = false) {
    if (this.data.loading) return
    if (reset) this.setData({ current: 1, records: [], hasMore: true })
    this.setData({ loading: true })
    try {
      const page = await request({
        url: '/od/order/list',
        data: { current: this.data.current, size: this.data.size, keyword: this.data.keyword || undefined }
      })
      const records = (page.records || []).map(item => ({
        ...item,
        statusText: ORDER_STATUS_TEXT[item.status] || '未知',
        statusClass: ORDER_STATUS_CLASS[item.status] || 'tag-muted',
        reviewText: ORDER_REVIEW_TEXT[item.reviewResult] || '未评审',
        deliveryText: item.deliveryDatePlan || '未设置',
        amountText: Number(item.amountTotal || 0).toFixed(2)
      }))
      const merged = reset ? records : this.data.records.concat(records)
      this.setData({
        records: merged,
        total: Number(page.total || 0),
        current: Number(page.current || this.data.current),
        hasMore: merged.length < Number(page.total || 0)
      })
    } catch (error) {
      wx.showToast({ title: error.message || '订单加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  onPullDownRefresh() { this.loadOrders(true) },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.setData({ current: this.data.current + 1 })
      this.loadOrders(false)
    }
  },

  openOrder(event) {
    const id = event.currentTarget.dataset.id
    if (id) wx.navigateTo({ url: `/pages/order-detail/order-detail?id=${id}` })
  }
})