const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { ACTION, RESOURCE, hasPermission, guardPage, goHome, goBack } = require('../../utils/permissions')
const { PLAN_STATUS_TEXT, PLAN_STATUS_CLASS, PROCESS_STAGE_TEXT } = require('../../utils/constants')
const { plain } = require('../../utils/format')
const { loadOptions, enumText } = require('../../utils/options')
const { buildPlanProcessRows } = require('../../utils/processView')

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
    processRows: [],
    loading: true,
    releasing: false,
    processViewVisible: false,
    processViewTitle: '查看工序',
    processViewSubtitle: '',
    processViewRows: []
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
      const stageNameText = enumText(opts, 'PROCESS_STAGE', plan.prodProcess, PROCESS_STAGE_TEXT)
      const rawProcesses = (progress && progress.processes) || []
      const processes = rawProcesses.map(row => {
        const rowRate = clampRate(row.rate)
        return {
          ...row,
          desc: row.processDesc || '',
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
          stageText: stageNameText,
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
        processes,
        processRows: buildPlanProcessRows(rawProcesses, stageNameText)
      })
    } catch (error) {
      wx.showToast({ title: error.message || '计划详情加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  // 查看单道工序说明：组长点计划里某道工序，直接看这道工序怎么做。
  openProcessView(event) {
    const index = Number(event.currentTarget.dataset.index)
    const rows = this.data.processRows || []
    const row = rows[index]
    const plan = this.data.plan
    if (!row || !plan) return
    this.setData({
      processViewVisible: true,
      processViewTitle: `查看工序 · ${row.name}`,
      processViewSubtitle: [plan.prodPlanNo || `计划 #${plan.id}`, plan.stageText, `计划数量 ${plan.qtyText} 件`].filter(Boolean).join(' · '),
      processViewRows: [row]
    })
  },

  // 查看全部工序：一次看完整份计划的作业说明，按顺序往下读。
  openAllProcesses() {
    const rows = this.data.processRows || []
    const plan = this.data.plan
    if (!rows.length || !plan) {
      wx.showToast({ title: '该计划暂无工序信息', icon: 'none' })
      return
    }
    this.setData({
      processViewVisible: true,
      processViewTitle: `查看工序 · ${plan.prodPlanNo || '计划 #' + plan.id}`,
      processViewSubtitle: [plan.stageText, `计划数量 ${plan.qtyText} 件`, `共 ${rows.length} 道工序`].filter(Boolean).join(' · '),
      processViewRows: rows
    })
  },

  closeProcessView() {
    this.setData({ processViewVisible: false })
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
