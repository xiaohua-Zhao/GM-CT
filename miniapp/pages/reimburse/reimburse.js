const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { RESOURCE, guardPage, goHome, goBack } = require('../../utils/permissions')
const { REIMBURSE_STATUS_TEXT, REIMBURSE_STATUS_CLASS, REIMBURSE_TYPE_TEXT } = require('../../utils/constants')
const { money } = require('../../utils/format')
const { loadOptions, enumText, dictText } = require('../../utils/options')

const STATUS_CHIPS = [
  { value: '', label: '全部' },
  { value: 20, label: '审批中' },
  { value: 25, label: '已驳回' },
  { value: 40, label: '审核通过' },
  { value: 50, label: '已报销' },
  { value: 10, label: '初始' }
]

Page({
  data: {
    denied: false,
    deniedMessage: '',
    keyword: '',
    status: '',
    statusChips: STATUS_CHIPS,
    records: [],
    current: 1,
    size: 10,
    total: 0,
    loading: false,
    hasMore: true
  },

  goHome,
  goBack,

  async onShow() {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (!(await guardPage(this, RESOURCE.REIMBURSE))) return
    this.loadList(true)
  },

  onPullDownRefresh() { this.loadList(true) },

  onSearchInput(event) { this.setData({ keyword: event.detail.value }) },
  search() { this.loadList(true) },
  resetSearch() { this.setData({ keyword: '' }); this.loadList(true) },

  selectStatus(event) {
    const raw = event.currentTarget.dataset.status
    const status = raw === '' || raw === undefined || raw === null ? '' : Number(raw)
    if (status === this.data.status) return
    this.setData({ status })
    this.loadList(true)
  },

  async loadList(reset = false) {
    if (this.data.loading) return
    if (reset) this.setData({ current: 1, records: [], hasMore: true })
    this.setData({ loading: true })
    try {
      const opts = await loadOptions()
      const params = { current: this.data.current, size: this.data.size }
      const keyword = (this.data.keyword || '').trim()
      if (keyword) params.keyword = keyword
      if (this.data.status !== '') params.status = this.data.status
      const page = await request({ url: '/fin/reimbursements/page', data: params })
      const records = (page.records || []).map(item => ({
        ...item,
        statusText: enumText(opts, 'REIMBURSE_STATUS', item.status, REIMBURSE_STATUS_TEXT),
        statusClass: REIMBURSE_STATUS_CLASS[item.status] || 'tag-muted',
        typeText: dictText(opts, 'REIMBURSE_TYPE', item.reimburseType, REIMBURSE_TYPE_TEXT),
        amountText: money(item.amount),
        nodeText: item.currentNodeName || '—',
        itemText: item.item || item.reason || '—',
        flowText: item.flowName || '未绑定审批流'
      }))
      const merged = reset ? records : this.data.records.concat(records)
      const total = Number(page.total || 0)
      this.setData({
        records: merged,
        total,
        current: Number(page.current || this.data.current),
        hasMore: merged.length < total
      })
    } catch (error) {
      wx.showToast({ title: error.message || '报账单加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.setData({ current: this.data.current + 1 })
      this.loadList(false)
    }
  },

  openDetail(event) {
    const id = event.currentTarget.dataset.id
    if (id) wx.navigateTo({ url: `/pages/reimburse-detail/reimburse-detail?id=${id}` })
  }
})
