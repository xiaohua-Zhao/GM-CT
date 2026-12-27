const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { ACTION, RESOURCE, hasPermission, guardPage, goHome, goBack } = require('../../utils/permissions')
const {
  DEVICE_STATUS_TEXT,
  DEVICE_STATUS_CLASS,
  DEVICE_LOG_STATUS_TEXT,
  DEVICE_TYPE_TEXT,
  DEVICE_LOG_TYPE_TEXT
} = require('../../utils/constants')
const { loadOptions, enumText, dictText } = require('../../utils/options')
const { money } = require('../../utils/format')

let deviceMap = null

async function ensureDeviceMap() {
  if (deviceMap) return deviceMap
  // 只有设备台账权限才允许查设备列表，仅保养维修权限时设备名称降级为「设备 #id」
  if (!hasPermission(RESOURCE.EQUIPMENT_DEVICES, ACTION.VIEW)) return {}
  try {
    const page = await request({ url: '/dv/devices/page', data: { current: 1, size: 200 } })
    const map = {}
    ;(page.records || []).forEach(item => {
      map[item.id] = [item.deviceNo, item.deviceName].filter(Boolean).join(' ')
    })
    deviceMap = map
  } catch (error) {
    deviceMap = {}
  }
  return deviceMap
}

Page({
  data: {
    denied: false,
    deniedMessage: '',
    canDevices: false,
    canLogs: false,
    tab: 'devices',
    keyword: '',
    records: [],
    logs: [],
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
    // 设备台账与保养维修是两个独立页签权限，任一有权限即可进入设备模块
    if (!(await guardPage(this, [RESOURCE.EQUIPMENT_DEVICES, RESOURCE.EQUIPMENT_LOGS]))) return
    const canDevices = hasPermission(RESOURCE.EQUIPMENT_DEVICES, ACTION.VIEW)
    const canLogs = hasPermission(RESOURCE.EQUIPMENT_LOGS, ACTION.VIEW)
    const patch = { canDevices, canLogs }
    if (this.data.tab === 'devices' && !canDevices && canLogs) {
      patch.tab = 'logs'
      patch.keyword = ''
    } else if (this.data.tab === 'logs' && !canLogs && canDevices) {
      patch.tab = 'devices'
      patch.keyword = ''
    }
    this.setData(patch)
    this.loadList(true)
  },

  onPullDownRefresh() { this.loadList(true) },

  switchTab(event) {
    const tab = event.currentTarget.dataset.tab
    if (!tab || tab === this.data.tab) return
    if (tab === 'devices' && !this.data.canDevices) return
    if (tab === 'logs' && !this.data.canLogs) return
    this.setData({ tab, keyword: '' })
    this.loadList(true)
  },

  onSearchInput(event) { this.setData({ keyword: event.detail.value }) },
  search() { this.loadList(true) },
  resetSearch() { this.setData({ keyword: '' }); this.loadList(true) },

  async loadList(reset = false) {
    if (this.data.loading) return
    if (reset) this.setData({ current: 1, records: [], logs: [], hasMore: true })
    this.setData({ loading: true })
    try {
      if (this.data.tab === 'devices') {
        await this.loadDevices(reset)
      } else {
        await this.loadLogs(reset)
      }
    } catch (error) {
      wx.showToast({ title: error.message || '设备数据加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  async loadDevices(reset) {
    const opts = await loadOptions()
    const params = { current: this.data.current, size: this.data.size }
    const keyword = (this.data.keyword || '').trim()
    if (keyword) params.keyword = keyword
    const page = await request({ url: '/dv/devices/page', data: params })
    const records = (page.records || []).map(item => ({
      ...item,
      statusText: enumText(opts, 'DEVICE_STATUS', item.status, DEVICE_STATUS_TEXT),
      statusClass: DEVICE_STATUS_CLASS[item.status] || 'tag-muted',
      typeText: dictText(opts, 'DEVICE_TYPE', item.deviceType, DEVICE_TYPE_TEXT),
      modelText: [item.brand, item.model].filter(Boolean).join(' / ') || '—',
      priceText: item.price ? '¥' + money(item.price) : '—'
    }))
    deviceMap = null
    this.finishPage(records, page, reset, 'records')
  },

  async loadLogs(reset) {
    const opts = await loadOptions()
    const params = { current: this.data.current, size: this.data.size }
    const keyword = (this.data.keyword || '').trim()
    if (keyword) params.keyword = keyword
    const page = await request({ url: '/dv/device-logs/page', data: params })
    const map = await ensureDeviceMap()
    const logs = (page.records || []).map(item => ({
      ...item,
      deviceName: map[item.deviceId] || (item.deviceId ? `设备 #${item.deviceId}` : '未关联设备'),
      typeText: dictText(opts, 'DEVICE_LOG_TYPE', item.logType, DEVICE_LOG_TYPE_TEXT),
      statusText: DEVICE_LOG_STATUS_TEXT[item.status] || '—',
      statusClass: item.status === 1 ? 'tag-done' : (item.status === 2 ? 'tag-pending' : 'tag-muted'),
      costText: money(item.costAmount)
    }))
    this.finishPage(logs, page, reset, 'logs')
  },

  finishPage(list, page, reset, key) {
    const previous = reset ? [] : (this.data[key] || [])
    const merged = previous.concat(list)
    const total = Number(page.total || 0)
    const patch = { total, current: Number(page.current || this.data.current), hasMore: merged.length < total }
    patch[key] = merged
    this.setData(patch)
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.setData({ current: this.data.current + 1 })
      this.loadList(false)
    }
  },

  openDevice(event) {
    const id = event.currentTarget.dataset.id
    if (id) wx.navigateTo({ url: `/pages/equipment-detail/equipment-detail?id=${id}` })
  }
})
