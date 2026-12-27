const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { RESOURCE, guardPage, goHome, goBack } = require('../../utils/permissions')
const {
  DEVICE_STATUS_TEXT,
  DEVICE_STATUS_CLASS,
  DEVICE_TYPE_TEXT
} = require('../../utils/constants')
const { loadOptions, enumText, dictText } = require('../../utils/options')
const { money } = require('../../utils/format')

Page({
  data: {
    denied: false,
    deniedMessage: '',
    id: null,
    device: null,
    loading: true
  },

  goHome,
  goBack,

  async onLoad(options) {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({ id: options.id })
    if (!(await guardPage(this, RESOURCE.EQUIPMENT_DEVICES))) return
    this.loadDetail()
  },

  onPullDownRefresh() { this.loadDetail() },

  async loadDetail() {
    if (!this.data.id) return
    this.setData({ loading: true })
    try {
      const opts = await loadOptions()
      const device = await request({ url: `/dv/devices/${this.data.id}` })
      this.setData({
        device: {
          ...device,
          statusText: enumText(opts, 'DEVICE_STATUS', device.status, DEVICE_STATUS_TEXT),
          statusClass: DEVICE_STATUS_CLASS[device.status] || 'tag-muted',
          typeText: dictText(opts, 'DEVICE_TYPE', device.deviceType, DEVICE_TYPE_TEXT),
          priceText: device.price ? money(device.price) : '—',
          modelText: [device.brand, device.model].filter(Boolean).join(' / ') || '—'
        }
      })
    } catch (error) {
      wx.showToast({ title: error.message || '设备详情加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  }
})
