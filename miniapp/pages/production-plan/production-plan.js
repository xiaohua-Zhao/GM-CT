const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { RESOURCE, guardPage, goHome, goBack } = require('../../utils/permissions')
const { PLAN_STATUS_TEXT, PLAN_STATUS_CLASS, PROCESS_STAGE_TEXT } = require('../../utils/constants')
const { plain } = require('../../utils/format')
const { loadOptions, enumText } = require('../../utils/options')

const STAGE_CHIPS = [
  { value: '', label: '全部' },
  { value: 1, label: '裁剪' },
  { value: 2, label: '缝制' },
  { value: 3, label: '剪线' },
  { value: 4, label: '整烫' },
  { value: 5, label: '包装' },
  { value: 6, label: '质检' }
]

Page({
  data: {
    denied: false,
    deniedMessage: '',
    keyword: '',
    stage: '',
    stageChips: STAGE_CHIPS,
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
    if (!(await guardPage(this, RESOURCE.PRODUCTION))) return
    this.loadPlans(true)
  },

  onPullDownRefresh() { this.loadPlans(true) },

  onSearchInput(event) { this.setData({ keyword: event.detail.value }) },
  search() { this.loadPlans(true) },
  resetSearch() { this.setData({ keyword: '' }); this.loadPlans(true) },

  selectStage(event) {
    const raw = event.currentTarget.dataset.stage
    const stage = raw === '' || raw === undefined || raw === null ? '' : Number(raw)
    if (stage === this.data.stage) return
    this.setData({ stage })
    this.loadPlans(true)
  },

  async loadPlans(reset = false) {
    if (this.data.loading) return
    if (reset) this.setData({ current: 1, records: [], hasMore: true })
    this.setData({ loading: true })
    try {
      const opts = await loadOptions()
      const params = { current: this.data.current, size: this.data.size }
      const keyword = (this.data.keyword || '').trim()
      if (keyword) params.keyword = keyword
      if (this.data.stage !== '') params.stage = this.data.stage
      const page = await request({ url: '/pl/plans/page', data: params })
      const rows = page.records || []
      const progressMap = {}
      if (rows.length) {
        try {
          const list = await request({
            url: '/pl/plans/progress-batch',
            method: 'POST',
            data: rows.map(row => row.id)
          })
          ;(list || []).forEach(item => { progressMap[item.prodPlanId] = item })
        } catch (progressError) {
          // 进度查询失败不影响列表展示
        }
      }
      const records = rows.map(item => {
        const progress = progressMap[item.id]
        const rate = progress ? Math.max(0, Math.min(100, Number(progress.rate || 0))) : 0
        return {
          ...item,
          statusText: enumText(opts, 'PROD_PLAN_STATUS', item.status, PLAN_STATUS_TEXT),
          statusClass: PLAN_STATUS_CLASS[item.status] || 'tag-muted',
          stageText: enumText(opts, 'PROCESS_STAGE', item.prodProcess, PROCESS_STAGE_TEXT),
          qtyText: plain(item.prodQty),
          dateText: `${item.startDate || '—'} ~ ${item.endDate || '—'}`,
          rate: rate.toFixed(0),
          progressStyle: `width:${rate}%`,
          doneText: progress ? `${plain(progress.qtyDone)} / ${plain(progress.qtyPlan)}` : '—'
        }
      })
      const merged = reset ? records : this.data.records.concat(records)
      const total = Number(page.total || 0)
      this.setData({
        records: merged,
        total,
        current: Number(page.current || this.data.current),
        hasMore: merged.length < total
      })
    } catch (error) {
      wx.showToast({ title: error.message || '生产计划加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.setData({ current: this.data.current + 1 })
      this.loadPlans(false)
    }
  },

  openPlan(event) {
    const id = event.currentTarget.dataset.id
    if (id) wx.navigateTo({ url: `/pages/production-plan-detail/production-plan-detail?id=${id}` })
  }
})
