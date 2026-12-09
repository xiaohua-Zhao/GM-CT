const config = require('../config/index')
const { clearAuth, getToken } = require('./auth')

function redirectToLogin() {
  clearAuth()
  const pages = getCurrentPages()
  const current = pages.length ? pages[pages.length - 1].route : ''
  if (current !== 'pages/login/login') {
    wx.reLaunch({ url: '/pages/login/login' })
  }
}

function request(options) {
  const {
    url,
    method = 'GET',
    data,
    auth = true,
    showLoading = false,
    loadingText = '加载中'
  } = options || {}

  if (showLoading) wx.showLoading({ title: loadingText, mask: true })

  return new Promise((resolve, reject) => {
    const headers = { 'Content-Type': 'application/json' }
    const token = getToken()
    if (auth && token) headers.Authorization = `Bearer ${token}`

    wx.request({
      url: `${config.apiBaseUrl}${url}`,
      method,
      data,
      header: headers,
      timeout: config.requestTimeout,
      success(response) {
        const body = response.data || {}
        if (response.statusCode === 401 || body.code === 401) {
          redirectToLogin()
          reject(new Error(body.message || '登录已过期，请重新登录'))
          return
        }
        if (response.statusCode < 200 || response.statusCode >= 300 || body.code !== 0) {
          reject(new Error(body.message || `请求失败（${response.statusCode}）`))
          return
        }
        resolve(body.data)
      },
      fail(error) {
        reject(new Error(error.errMsg || '网络请求失败'))
      },
      complete() {
        if (showLoading) wx.hideLoading()
      }
    })
  })
}

function uploadFile(options) {
  const { url, filePath, name = 'file', formData = {}, showLoading = true } = options || {}
  if (showLoading) wx.showLoading({ title: '上传中', mask: true })

  return new Promise((resolve, reject) => {
    const token = getToken()
    wx.uploadFile({
      url: `${config.apiBaseUrl}${url}`,
      filePath,
      name,
      formData,
      header: token ? { Authorization: `Bearer ${token}` } : {},
      success(response) {
        let body = response.data
        try {
          body = typeof body === 'string' ? JSON.parse(body) : body
        } catch (error) {
          reject(new Error('上传响应格式不正确'))
          return
        }
        if (response.statusCode === 401 || body?.code === 401) {
          redirectToLogin()
          reject(new Error(body?.message || '登录已过期，请重新登录'))
          return
        }
        if (response.statusCode < 200 || response.statusCode >= 300 || body?.code !== 0) {
          reject(new Error(body?.message || '上传失败'))
          return
        }
        resolve(body.data)
      },
      fail(error) {
        reject(new Error(error.errMsg || '上传失败'))
      },
      complete() {
        if (showLoading) wx.hideLoading()
      }
    })
  })
}

module.exports = { request, uploadFile, redirectToLogin }