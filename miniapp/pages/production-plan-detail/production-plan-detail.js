const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { ACTION, RESOURCE, hasPermission, guardPage, goHome, goBack } = require('../../utils/permissions')
const { PLAN_STATUS_TEXT, PLAN_STATUS_CLASS, PROCESS_STAGE_TEXT } = require('../../utils/constants')
const { plain } = require('../../utils/format')
const { loadOptions, enumText } = require('../../utils/options')

function clampRate(value) {
  const num = Number(value)
  if (!Number.isFinite(num)) return 0
  return Math.max(0, Math.min(100, num))
}

Page({
  data: {
    denied: false,
    deniedMessage: '',
    id: null,
    plan: null,
    progress: null,
    processes: [],
    loading: true,
    releasing: false
  },

  goHome,
  goBack,

  async onLoad(options) {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ id: options.id })
    if (!(await guardPage(this, RESOURCE.PRODUCTION))) return
    this.loadDetail()
  },

  onPullDownRefresh() { this.loadDetail() },

  async loadDetail() {
    if (!this.data.id) return
    this.setData({ loading: true })
    try {
      const opts = await loadOptions()
      const plan = await request({ url: `/pl/plans/${this.data.id}` })
      let progress = null
      try {
        const list = await request({
          url: '/pl/plans/progress-batch',
          method: 'POST',
          data: [Number(this.data.id)]
        })
        progress = (list || [])[0] || null
      } catch (progressError) {
        // 进度接口失败时仍展示计划基本信息
      }
      const rate = progress ? clampRate(progress.rate) : 0
      const processes = ((progress && progress.processes) || []).map(row => {
        const rowRate = clampRate(row.rate)
        return {
          ...row,
          rateText: rowRate.toFixed(0),
          progressStyle: `width:${rowRate}%`,
          qtyText: `${plain(row.qtyDone)} / ${plain(row.qtyPlan)}`,
          priceText: Number(row.price || 0).toFixed(2)
        }
      })
      this.setData({
        plan: {
          ...plan,
          statusText: enumText(opts, 'PROD_PLAN_STATUS', plan.status, PLAN_STATUS_TEXT),
          statusClass: PLAN_STATUS_CLASS[plan.status] || 'tag-muted',
          stageText: enumText(opts, 'PROCESS_STAGE', plan.prodProcess, PROCESS_STAGE_TEXT),
          qtyText: plain(plan.prodQty),
          dateText: `${plan.startDate || '—'} ~ ${plan.endDate || '—'}`,
          canRelease: Number(plan.status) === 1 && hasPermission(RESOURCE.PRODUCTION, ACTION.APPROVE)
        },
        progress: progress
          ? {
              rateText: rate.toFixed(0),
              progressStyle: `width:${rate}%`,
              qtyDoneText: plain(progress.qtyDone),
              qtyPlanText: plain(progress.qtyPlan),
              taskDone: Number(progress.taskDone || 0),
              taskCount: Number(progress.taskCount || 0)
            }
          : null,
        processes
      })
    } catch (error) {
      wx.showToast({ title: error.message || '计划详情加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  releasePlan() {
    if (this.data.releasing) return
    wx.showModal({
      title: '下发生产',
      content: '下发后会生成待确认的出库流水，确认下发该计划？',
      success: res => {
        if (res.confirm) this.doRelease()
      }
    })
  },

  async doRelease() {
    this.setData({ releasing: true })
    try {
      await request({ url: `/pl/plans/${this.data.id}/release`, method: 'POST', data: {} })
      wx.showToast({ title: '已下发生产', icon: 'success' })
      this.loadDetail()
    } catch (error) {
      wx.showToast({ title: error.message || '下发失败', icon: 'none' })
    } finally {
      this.setData({ releasing: false })
    }
  }
})
