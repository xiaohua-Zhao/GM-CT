const config = require('./config/index')
const { getToken } = require('./utils/auth')

App({
  globalData: {
    user: null,
    apiBaseUrl: config.apiBaseUrl
  },

  onLaunch() {
    if (getToken()) {
      wx.reLaunch({ url: '/pages/home/home' })
    }
  }
})