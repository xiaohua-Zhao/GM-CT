/**
 * 微信小程序环境配置。
 * 本地开发使用开发者工具关闭合法域名校验。
 * 正式发布前必须替换为已备案的 HTTPS 域名，并在微信公众平台配置合法域名。
 */
module.exports = {
  apiBaseUrl: 'http://127.0.0.1:8080/api',
  requestTimeout: 15000,
  wechatLoginPath: '/auth/wechat-login'
}