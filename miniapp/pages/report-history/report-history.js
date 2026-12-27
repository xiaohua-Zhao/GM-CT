const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { RESOURCE, guardPage, goHome, goBack } = require('../../utils/permissions')
const { PIECE_REPORT_STATUS_TEXT } = require('../../utils/constants')
const { todayStr, monthRange, money, plain } = require('../../utils/format')

const STATUS_CLASS = { 1: 'tag-pending', 2: 'tag-done', 3: 'tag-done', 4: 'tag-rejected' }

function mapRecord(item) {
  return {
    ...item,
    statusText: PIECE_REPORT_STATUS_TEXT[item.status] || '未知',
    statusClass: STATUS_CLASS[item.status] || 'tag-pending',
    qtyText: plain(item.qty),
    qtyRejectText: plain(item.qtyReject),
    priceText: money(item.price),
    amountText: money(item.amount)
  }
}

Page({
  data: {
    denied: false,
    deniedMessage: '',
    presets: [
      { key: 'month', label: '本月' },
      { key: 'lastMonth', label: '上月' },
      { key: 'all', label: '全部' }
    ],
    preset: 'month',
    dateFrom: '',
    dateTo: '',
    maxDate: todayStr(),
    records: [],
    current: 1,
    size: 10,
    total: 0,
    loading: false,
    hasMore: true,
    summary: { count: 0, qtyText: '0', amountText: '0.00' }
  },

  onLoad() {
    const range = monthRange(0)
    this.setData({ dateFrom: range.from, dateTo: range.to })
  },

  goHome,
  goBack,

  async onShow() {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (!(await guardPage(this, RESOURCE.WAGE_REPORT))) return
    this.loadRecords(true)
  },

  choosePreset(event) {
    const key = event.currentTarget.dataset.key
    let dateFrom = ''
    let dateTo = ''
    if (key === 'month') {
      const range = monthRange(0)
      dateFrom = range.from
      dateTo = range.to
    } else if (key === 'lastMonth') {
      const range = monthRange(-1)
      dateFrom = range.from
      dateTo = range.to
    }
    this.setData({ preset: key, dateFrom, dateTo })
    this.loadRecords(true)
  },

  onFromChange(event) {
    this.setData({ dateFrom: event.detail.value, preset: 'custom' })
    this.loadRecords(true)
  },

  onToChange(event) {
    this.setData({ dateTo: event.detail.value, preset: 'custom' })
    this.loadRecords(true)
  },

  refreshSummary(records) {
    let qty = 0
    let amount = 0
    records.forEach(item => {
      qty += Number(item.qty || 0)
      if (Number(item.status) !== 4) amount += Number(item.amount || 0)
    })
    this.setData({
      summary: { count: records.length, qtyText: plain(qty), amountText: money(amount) }
    })
  },

  async loadRecords(reset = false) {
    if (this.data.loading) return
    if (reset) this.setData({ current: 1, records: [], hasMore: true })
    this.setData({ loading: true })
    try {
      const page = await request({
        url: '/wg/reports/my-history',
        data: {
          current: reset ? 1 : this.data.current,
          size: this.data.size,
          dateFrom: this.data.dateFrom || undefined,
          dateTo: this.data.dateTo || undefined
        }
      })
      const fetched = (page.records || []).map(mapRecord)
      const merged = reset ? fetched : this.data.records.concat(fetched)
      const total = Number(page.total || 0)
      this.setData({
        records: merged,
        total,
        current: Number(page.current || this.data.current),
        hasMore: merged.length < total
      })
      this.refreshSummary(merged)
    } catch (error) {
      wx.showToast({ title: error.message || '报工记录加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  onPullDownRefresh() {
    this.loadRecords(true)
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.setData({ current: this.data.current + 1 })
      this.loadRecords(false)
    }
  },

  goReport() {
    wx.switchTab({ url: '/pages/report/report' })
  }
})
