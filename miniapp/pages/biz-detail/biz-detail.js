const { getToken } = require('../../utils/auth')
const { goBack } = require('../../utils/permissions')
const { loadOptions } = require('../../utils/options')
const { getModule } = require('../../utils/bizRegistry')
const { buildDetailRows, resolveStatus } = require('../../utils/bizFormat')

Page({
  data: {
    moduleName: '',
    title: '',
    subtitle: '',
    statusText: '',
    statusClass: '',
    rows: [],
    missing: false
  },

  async onLoad(options) {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    const mod = getModule(options && options.key)
    if (!mod) {
      this.setData({ missing: true })
      return
    }
    wx.setNavigationBarTitle({ title: `${mod.name}详情` })
    const app = getApp()
    const detail = app.globalData.bizDetail
    if (!detail || detail.key !== mod.key || String(detail.id) !== String(options.id) || !detail.row) {
      this.setData({ moduleName: mod.name, missing: true })
      return
    }
    const opts = await loadOptions()
    const row = detail.row
    const status = resolveStatus(row, mod, opts)
    const titleRaw = row[mod.titleProp]
    const rows = buildDetailRows(row, mod, opts)
    this.setData({
      moduleName: mod.name,
      title: titleRaw === null || titleRaw === undefined || titleRaw === '' ? `#${detail.id}` : String(titleRaw),
      subtitle: (mod.subtitleFields || [])
        .map(field => {
          const value = row[field.p]
          return value === null || value === undefined || value === '' ? '' : String(value)
        })
        .filter(Boolean)
        .join(' · '),
      statusText: status ? status.text : '',
      statusClass: status ? status.cls : '',
      rows
    })
  },

  goBack
})
