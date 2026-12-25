const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { ACTION, RESOURCE, hasPermission, guardPage, goHome } = require('../../utils/permissions')
const { REPORT_ROLE_TEXT } = require('../../utils/constants')
const { todayStr, money, plain } = require('../../utils/format')

Page({
  data: {
    denied: false,
    deniedMessage: '',
    canSubmit: false,
    loading: false,
    ready: false,
    context: null,
    roleText: '',
    plans: [],
    planLabels: [],
    planIndex: 0,
    plan: null,
    processIndex: -1,
    process: null,
    workDate: todayStr(),
    maxDate: todayStr(),
    qty: '',
    qtyReject: '',
    remark: '',
    estimateText: '0.00',
    submitting: false
  },

  goHome,

  async onShow() {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (!(await guardPage(this, RESOURCE.WAGE_REPORT))) return
    // 提交报工属于写操作，需要编辑动作权限；只有查看权限时隐藏填写区
    this.setData({ canSubmit: hasPermission(RESOURCE.WAGE_REPORT, ACTION.EDIT) })
    this.loadContext()
  },

  async loadContext() {
    if (this.data.loading) return
    this.setData({ loading: true })
    try {
      const context = await request({ url: '/wg/reports/my-context' })
      const plans = (context.plans || []).map(plan => ({
        ...plan,
        prodQtyText: plain(plan.prodQty),
        orderTitle: plan.orderName || plan.orderNo || `计划 #${plan.prodPlanId}`,
        processes: (plan.processes || []).map(process => {
          const remain = Number(process.remainQty || 0)
          return {
            ...process,
            remainNum: remain,
            priceNum: Number(process.price || 0),
            qtyPlanText: plain(process.qtyPlan),
            qtyDoneText: plain(process.qtyDone),
            qtyPendingText: plain(process.qtyPending),
            remainText: plain(process.remainQty),
            priceText: money(process.price),
            disabled: remain <= 0
          }
        })
      }))
      const planLabels = plans.map(plan => `${plan.stageName || ''} ${plan.orderTitle}`.trim())
      const previousPlanId = this.data.plan ? this.data.plan.prodPlanId : null
      const previousProcessId = this.data.process ? this.data.process.planProcessId : null
      let planIndex = plans.findIndex(plan => plan.prodPlanId === previousPlanId)
      if (planIndex < 0) planIndex = plans.length ? 0 : -1
      const plan = planIndex >= 0 ? plans[planIndex] : null
      let processIndex = -1
      if (plan && previousProcessId != null) {
        processIndex = plan.processes.findIndex(process => process.planProcessId === previousProcessId)
      }
      const process = processIndex >= 0 ? plan.processes[processIndex] : null
      this.setData({
        context,
        roleText: REPORT_ROLE_TEXT[context.role] || '员工',
        plans,
        planLabels,
        planIndex,
        plan,
        processIndex,
        process,
        ready: true
      })
      this.refreshEstimate()
    } catch (error) {
      wx.showToast({ title: error.message || '报工信息加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  onPullDownRefresh() {
    this.loadContext()
  },

  onPlanChange(event) {
    const planIndex = Number(event.detail.value)
    const plan = this.data.plans[planIndex] || null
    this.setData({ planIndex, plan, processIndex: -1, process: null })
    this.refreshEstimate()
  },

  selectProcess(event) {
    const index = Number(event.currentTarget.dataset.index)
    const plan = this.data.plan
    if (!plan) return
    const process = plan.processes[index]
    if (!process) return
    if (process.disabled) {
      wx.showToast({ title: '该工序可报余量为 0', icon: 'none' })
      return
    }
    this.setData({ processIndex: index, process })
    this.refreshEstimate()
  },

  onDateChange(event) {
    this.setData({ workDate: event.detail.value })
  },

  onQtyInput(event) {
    this.setData({ qty: event.detail.value })
    this.refreshEstimate()
  },

  onRejectInput(event) {
    this.setData({ qtyReject: event.detail.value })
    this.refreshEstimate()
  },

  onRemarkInput(event) {
    this.setData({ remark: event.detail.value })
  },

  refreshEstimate() {
    const process = this.data.process
    const qty = Number(this.data.qty || 0)
    const reject = Number(this.data.qtyReject || 0)
    const price = process ? process.priceNum : 0
    const good = Math.max(qty - (reject > 0 ? reject : 0), 0)
    this.setData({ estimateText: money(good * price) })
  },

  async submitReport() {
    if (this.data.submitting) return
    if (!hasPermission(RESOURCE.WAGE_REPORT, ACTION.EDIT)) {
      wx.showToast({ title: '当前账号无提交报工权限', icon: 'none' })
      return
    }
    const { plan, process, workDate, remark } = this.data
    if (!plan) {
      wx.showToast({ title: '请先选择生产计划', icon: 'none' })
      return
    }
    if (!process) {
      wx.showToast({ title: '请选择要报工的工序', icon: 'none' })
      return
    }
    const qty = Number(this.data.qty || 0)
    const reject = Number(this.data.qtyReject || 0)
    if (!(qty > 0)) {
      wx.showToast({ title: '请填写完成件数', icon: 'none' })
      return
    }
    if (reject < 0 || reject > qty) {
      wx.showToast({ title: '不合格件数不能大于完成件数', icon: 'none' })
      return
    }
    if (qty > process.remainNum) {
      wx.showToast({ title: `该工序最多可报 ${process.remainText} 件`, icon: 'none' })
      return
    }
    this.setData({ submitting: true })
    try {
      await request({
        url: '/wg/reports/my-submit',
        method: 'POST',
        data: {
          prodPlanId: plan.prodPlanId,
          planProcessId: process.planProcessId,
          workDate,
          qty,
          qtyReject: reject,
          remark: remark || undefined
        }
      })
      wx.showToast({ title: '已提交，等待确认', icon: 'success' })
      this.setData({ qty: '', qtyReject: '', remark: '' })
      await this.loadContext()
    } catch (error) {
      wx.showToast({ title: error.message || '提交失败', icon: 'none' })
    } finally {
      this.setData({ submitting: false })
    }
  },

  goHistory() {
    wx.navigateTo({ url: '/pages/report-history/report-history' })
  },

  goWage() {
    wx.switchTab({ url: '/pages/wage/wage' })
  }
})
