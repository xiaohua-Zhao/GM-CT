const config = require('../../config/index')
const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { ACTION, RESOURCE, hasPermission, guardPage, goHome } = require('../../utils/permissions')
const {
  REIMBURSE_STATUS_TEXT,
  REIMBURSE_STATUS_CLASS,
  REIMBURSE_TYPE_TEXT,
  PAY_METHOD_TEXT,
  APPROVAL_NODE_STATUS_TEXT,
  APPROVAL_NODE_STATUS_CLASS
} = require('../../utils/constants')
const { money } = require('../../utils/format')
const { loadOptions, enumText, dictText } = require('../../utils/options')

const IMAGE_EXTS = ['jpg', 'jpeg', 'png', 'gif', 'bmp', 'webp']
const DOC_EXTS = ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt']

function fileOrigin() {
  return String(config.apiBaseUrl || '').replace(/\/api\/?$/, '')
}

function formatSize(bytes) {
  const num = Number(bytes || 0)
  if (!Number.isFinite(num) || num <= 0) return '—'
  if (num < 1024) return `${num} B`
  if (num < 1024 * 1024) return `${(num / 1024).toFixed(0)} KB`
  return `${(num / 1024 / 1024).toFixed(1)} MB`
}

Page({
  data: {
    denied: false,
    deniedMessage: '',
    id: null,
    detail: null,
    attachments: [],
    approvals: [],
    logs: [],
    loading: true,
    acting: false,
    hasActions: false
  },

  goHome,

  async onLoad(options) {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ id: options.id })
    if (!(await guardPage(this, RESOURCE.REIMBURSE))) return
    this.loadDetail()
  },

  onPullDownRefresh() { this.loadDetail() },

  async loadDetail() {
    if (!this.data.id) return
    this.setData({ loading: true })
    try {
      const opts = await loadOptions()
      const detail = await request({ url: `/fin/reimbursements/${this.data.id}` })
      const attachments = (detail.attachments || []).map(row => ({
        ...row,
        sizeText: formatSize(row.fileSize)
      }))
      const approvals = (detail.approvals || []).map(row => ({
        ...row,
        statusText: enumText(opts, 'APPROVAL_NODE_STATUS', row.status, APPROVAL_NODE_STATUS_TEXT),
        statusClass: APPROVAL_NODE_STATUS_CLASS[row.status] || 'tag-muted'
      }))
      const logs = (detail.logs || [])
        .slice()
        .reverse()
        .map(row => ({
          ...row,
          timeText: row.actedAt || row.createdAt || ''
        }))
      // 操作按钮同时受流程节点（后端 canXxx）与角色动作权限约束
      const canApprove = hasPermission(RESOURCE.REIMBURSE, ACTION.APPROVE)
      const canEdit = hasPermission(RESOURCE.REIMBURSE, ACTION.EDIT)
      const allowApprove = Boolean(detail.canApprove) && canApprove
      const allowReject = Boolean(detail.canReject) && canApprove
      const allowSubmit = Boolean(detail.canSubmit) && canEdit
      const hasActions = allowApprove || allowReject || allowSubmit
      this.setData({
        detail: {
          ...detail,
          canApprove: allowApprove,
          canReject: allowReject,
          canSubmit: allowSubmit,
          statusText: enumText(opts, 'REIMBURSE_STATUS', detail.status, REIMBURSE_STATUS_TEXT),
          statusClass: REIMBURSE_STATUS_CLASS[detail.status] || 'tag-muted',
          typeText: dictText(opts, 'REIMBURSE_TYPE', detail.reimburseType, REIMBURSE_TYPE_TEXT),
          payMethodText: detail.payMethod
            ? dictText(opts, 'PAY_METHOD', detail.payMethod, PAY_METHOD_TEXT)
            : '—',
          amountText: money(detail.amount)
        },
        attachments,
        approvals,
        logs,
        hasActions
      })
    } catch (error) {
      wx.showToast({ title: error.message || '报账详情加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  approve() {
    if (this.data.acting) return
    wx.showModal({
      title: '审核通过',
      content: `确认通过该报账单（¥${this.data.detail.amountText}）？`,
      success: res => {
        if (!res.confirm) return
        this.runAction('/approve', {}, '审核通过')
      }
    })
  },

  reject() {
    if (this.data.acting) return
    wx.showModal({
      title: '驳回报账',
      editable: true,
      placeholderText: '请输入驳回原因（必填）',
      success: res => {
        if (!res.confirm) return
        const reason = String(res.content || '').trim()
        if (!reason) {
          wx.showToast({ title: '请填写驳回原因', icon: 'none' })
          return
        }
        this.runAction('/reject', { reason }, '已驳回')
      }
    })
  },

  submitBill() {
    if (this.data.acting) return
    wx.showModal({
      title: '递交审核',
      content: '递交后将进入审批流程，确认递交？',
      success: res => {
        if (!res.confirm) return
        this.runAction('/submit', {}, '已递交审核')
      }
    })
  },

  async runAction(path, data, successText) {
    this.setData({ acting: true })
    try {
      await request({ url: `/fin/reimbursements/${this.data.id}${path}`, method: 'POST', data })
      wx.showToast({ title: successText, icon: 'success' })
      this.loadDetail()
    } catch (error) {
      wx.showToast({ title: error.message || '操作失败', icon: 'none' })
    } finally {
      this.setData({ acting: false })
    }
  },

  openAttachment(event) {
    const index = Number(event.currentTarget.dataset.index)
    const item = this.data.attachments[index]
    if (!item || !item.fileUrl) return
    const url = /^https?:\/\//.test(item.fileUrl) ? item.fileUrl : `${fileOrigin()}${item.fileUrl}`
    const token = getToken()
    const ext = String(item.fileExt || '').toLowerCase()
    wx.showLoading({ title: '打开中', mask: true })
    wx.downloadFile({
      url,
      header: token ? { Authorization: `Bearer ${token}` } : {},
      success: res => {
        wx.hideLoading()
        if (res.statusCode !== 200) {
          wx.showToast({ title: '附件下载失败', icon: 'none' })
          return
        }
        if (IMAGE_EXTS.indexOf(ext) >= 0) {
          wx.previewImage({ urls: [res.tempFilePath] })
          return
        }
        wx.openDocument({
          filePath: res.tempFilePath,
          fileType: DOC_EXTS.indexOf(ext) >= 0 ? ext : undefined,
          showMenu: true,
          fail: () => wx.showToast({ title: '该类型附件无法在小程序预览', icon: 'none' })
        })
      },
      fail: () => {
        wx.hideLoading()
        wx.showToast({ title: '附件下载失败', icon: 'none' })
      }
    })
  }
})
