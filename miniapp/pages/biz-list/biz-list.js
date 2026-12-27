const { request } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { guardPage, goHome, goBack } = require('../../utils/permissions')
const { loadOptions } = require('../../utils/options')
const { getModule } = require('../../utils/bizRegistry')
const { buildCard } = require('../../utils/bizFormat')

Page({
  data: {
    denied: false,
    deniedMessage: '',
    moduleName: '',
    keywordPlaceholder: '输入关键字搜索',
    chips: [],
    activeChip: '',
    chipParam: '',
    keyword: '',
    records: [],
    current: 1,
    size: 10,
    total: 0,
    loading: false,
    hasMore: true,
    listMode: 'page'
  },

  mod: null,
  goHome,
  goBack,

  onLoad(options) {
    const mod = getModule(options && options.key)
    if (!mod) {
      wx.showToast({ title: '未知业务页面', icon: 'none' })
      setTimeout(() => wx.navigateBack({ delta: 1 }), 600)
      return
    }
    this.mod = mod
    wx.setNavigationBarTitle({ title: mod.name })
    const chips = (mod.chips || []).map((item, index) => ({ ...item, active: index === 0 }))
    this.setData({
      moduleName: mod.name,
      keywordPlaceholder: mod.keywordPlaceholder || '输入关键字搜索',
      chips,
      activeChip: chips.length ? chips[0].value : '',
      chipParam: mod.chipParam || '',
      listMode: mod.listMode || 'page'
    })
  },

  async onShow() {
    if (!getToken()) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (!this.mod) return
    const allowed = await guardPage(this, this.mod.resources || this.mod.resource)
    if (!allowed) return
    if (this.data.denied) this.setData({ denied: false })
    this.loadList(true)
  },

  onSearchInput(event) { this.setData({ keyword: event.detail.value }) },
  search() { this.loadList(true) },
  resetSearch() { this.setData({ keyword: '' }); this.loadList(true) },

  onChipTap(event) {
    const value = event.currentTarget.dataset.value
    const chips = this.data.chips.map(item => ({ ...item, active: String(item.value) === String(value) }))
    this.setData({ chips, activeChip: value === undefined ? '' : value })
    this.loadList(true)
  },

  async loadList(reset = false) {
    if (!this.mod) return
    if (this.data.loading) return
    if (reset) this.setData({ current: 1, records: [], hasMore: true })
    this.setData({ loading: true })
    const mod = this.mod
    const opts = await loadOptions()
    const params = { ...(mod.fixedParams || {}) }
    const chipValue = this.data.activeChip
    if (mod.chipParam && chipValue !== '' && chipValue !== null && chipValue !== undefined) {
      params[mod.chipParam] = chipValue
    }
    const keyword = String(this.data.keyword || '').trim()
    if (keyword) params.keyword = keyword

    try {
      let rows = []
      let total = 0
      if (mod.listMode === 'array') {
        const data = await request({ url: mod.listPath || mod.api, data: params })
        let list = Array.isArray(data) ? data : ((data && data.records) || [])
        if (keyword) {
          const kw = keyword.toLowerCase()
          list = list.filter(row => JSON.stringify(row).toLowerCase().includes(kw))
        }
        rows = list
        total = list.length
      } else {
        params.current = this.data.current
        params.size = this.data.size
        const page = await request({ url: mod.listPath || `${mod.api}/page`, data: params })
        rows = (page && page.records) || []
        total = Number((page && page.total) || 0)
      }
      const cards = rows.map(row => buildCard(row, mod, opts))
      const merged = reset ? cards : this.data.records.concat(cards)
      this.setData({
        records: merged,
        total,
        current: this.data.current,
        hasMore: mod.listMode === 'array' ? false : merged.length < total
      })
    } catch (error) {
      wx.showToast({ title: error.message || '数据加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
      wx.stopPullDownRefresh()
    }
  },

  onPullDownRefresh() { this.loadList(true) },

  onReachBottom() {
    if (this.mod && this.mod.listMode === 'array') return
    if (this.data.hasMore && !this.data.loading) {
      this.setData({ current: this.data.current + 1 })
      this.loadList(false)
    }
  },

  openDetail(event) {
    const index = Number(event.currentTarget.dataset.index)
    const record = this.data.records[index]
    if (!record || record.id === null || record.id === undefined) return
    const app = getApp()
    app.globalData.bizDetail = { key: this.mod.key, id: record.id, row: record.row }
    wx.navigateTo({ url: `/pages/biz-detail/biz-detail?key=${this.mod.key}&id=${record.id}` })
  }
})
