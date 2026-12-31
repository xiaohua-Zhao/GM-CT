/**
 * 微信小程序环境配置。
 * 生产接口统一走已备案的 HTTPS 域名（与 Web 端同一套 /api）。
 * 若需连本地后端调试，把 apiBaseUrl 改为 'http://127.0.0.1:8080/api' 并在开发者工具关闭合法域名校验。
 * 正式发布前需在微信公众平台「开发设置 - 服务器域名」把 https://www.17335796788.top 加入 request 合法域名。
 */
module.exports = {
  // 当前配置为生产服务器地址，用于体验版/正式版演示；本地调试时可临时改回 http://127.0.0.1:8080/api
  apiBaseUrl: 'https://www.17335796788.top/api',
  requestTimeout: 15000,
  wechatLoginPath: '/auth/wechat-login'
}