const config = require('../../config/index')
const { request } = require('../../utils/request')
const { saveAuth, getToken } = require('../../utils/auth')

Page({
  data: { loginName: '', password: '', wxLoading: false, accountLoading: false, errorMessage: '' },

  onLoad() {
    if (getToken()) wx.reLaunch({ url: '/pages/home/home' })
  },

  onLoginNameInput(event) { this.setData({ loginName: event.detail.value }) },
  onPasswordInput(event) { this.setData({ password: event.detail.value }) },

  handleWechatLogin() {
    if (this.data.wxLoading) return
    this.setData({ wxLoading: true, errorMessage: '' })
    wx.login({
      success: async (result) => {
        if (!result.code) {
          this.setData({ wxLoading: false, errorMessage: '微信登录未取得临时凭证' })
          return
        }
        try {
          const loginData = await request({ url: config.wechatLoginPath, method: 'POST', data: { code: result.code }, auth: false })
          saveAuth(loginData)
          wx.reLaunch({ url: '/pages/home/home' })
        } catch (error) {
          this.setData({ errorMessage: error.message })
        } finally {
          this.setData({ wxLoading: false })
        }
      },
      fail: () => this.setData({ wxLoading: false, errorMessage: '无法调用微信登录' })
    })
  },

  async handleAccountLogin() {
    if (this.data.accountLoading) return
    const loginName = String(this.data.loginName || '').trim()
    const password = String(this.data.password || '')
    if (!loginName || !password) {
      this.setData({ errorMessage: '请输入登录名和密码' })
      return
    }
    this.setData({ accountLoading: true, errorMessage: '' })
    try {
      const loginData = await request({ url: '/auth/login', method: 'POST', data: { loginName, password }, auth: false })
      saveAuth(loginData)
      wx.reLaunch({ url: '/pages/home/home' })
    } catch (error) {
      this.setData({ errorMessage: error.message })
    } finally {
      this.setData({ accountLoading: false })
    }
  }
})