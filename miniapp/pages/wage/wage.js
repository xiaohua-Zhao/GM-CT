const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { RESOURCE, guardPage, goHome } = require('../../utils/permissions')
const { PIECE_REPORT_STATUS_TEXT } = require('../../utils/constants')
const { currentMonthStr, monthRangeOf, shiftMonth, money, plain } = require('../../utils/format')

const STATUS_CLASS = { 1: 'tag-pending', 2: 'tag-done', 3: 'tag-done', 4: 'tag-rejected' }
const MAX_PAGES = 10
const PAGE_SIZE = 100

function mapRecord(item) {
  return {
    ...item,
    statusText: PIECE_REPORT_STATUS_TEXT[item.status] || '未知',
    statusClass: STATUS_CLASS[item.status] || 'tag-pending',
    qtyText: plain(item.qty),
    amountText: money(item.amount)
  }
}

Page({
  data: {
    denied: false,
    deniedMessage: '',
    month: currentMonthStr(),
    maxMonth: currentMonthStr(),
    canNext: false,
    loading: false,
    records: [],
    summary: {
      count: 0,
      qtyText: '0',
      totalAmountText: '0.00',
      confirmedAmountText: '0.00',
      pendingAmountText: '0.00',
      rejectedAmountText: '0.00'
    }
  },

  goHome,

  async onShow() {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (!(await guardPage(this, RESOURCE.WAGE_REPORT))) return
    this.loadMonth()
  },

  onPullDownRefresh() {
    this.loadMonth()
  },

  applyMonth(month) {
    this.setData({ month, canNext: month < this.data.maxMonth })
    this.loadMonth()
  },

  prevMonth() {
    this.applyMonth(shiftMonth(this.data.month, -1))
  },

  nextMonth() {
    const next = shiftMonth(this.data.month, 1)
    if (next > this.data.maxMonth) return
    this.applyMonth(next)
  },

  onMonthChange(event) {
    this.applyMonth(event.detail.value)
  },

  async fetchAll(from, to) {
    const all = []
    for (let current = 1; current <= MAX_PAGES; current += 1) {
      const page = await request({
        url: '/wg/reports/my-history',
        data: { current, size: PAGE_SIZE, dateFrom: from, dateTo: to }
      })
      const records = page.records || []
      all.push(...records)
      if (!records.length || all.length >= Number(page.total || 0)) break
    }
    return all
  },

  async loadMonth() {
    if (this.data.loading) return
    this.setData({ loading: true })
    try {
      const range = monthRangeOf(this.data.month)
      const raw = await this.fetchAll(range.from, range.to)
      let qty = 0
      let totalAmount = 0
      let confirmedAmount = 0
      let pendingAmount = 0
      let rejectedAmount = 0
      raw.forEach(item => {
        const amount = Number(item.amount || 0)
        qty += Number(item.qty || 0)
        if (Number(item.status) === 4) {
          rejectedAmount += amount
          return
        }
        totalAmount += amount
        if (Number(item.status) === 1) pendingAmount += amount
        else confirmedAmount += amount
      })
      this.setData({
        records: raw.map(mapRecord),
        summary: {
          count: raw.length,
          qtyText: plain(qty),
          totalAmountText: money(totalAmount),
          confirmedAmountText: money(confirmedAmount),
          pendingAmountText: money(pendingAmount),
          rejectedAmountText: money(rejectedAmount)
        }
      })
    } catch (error) {
      wx.showToast({ title: error.message || '工资数据加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  goHistory() {
    wx.navigateTo({ url: '/pages/report-history/report-history' })
  },

  goReport() {
    wx.switchTab({ url: '/pages/report/report' })
  }
})
