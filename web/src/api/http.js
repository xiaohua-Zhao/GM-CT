import axios from 'axios'
import { clearAuth, getStoredUser, getToken } from '../utils/auth'
import { getCompanyHeaderValue } from '../utils/company'

const REQUEST_ID_KEY = 'ct_last_request_id'

// 生成前端请求追踪 ID，用于关联后端访问日志。
function createRequestId() {
  if (window.crypto?.randomUUID) return window.crypto.randomUUID().replace(/-/g, '')
  return 'req-' + Date.now() + '-' + Math.random().toString(16).slice(2, 10)
}

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000
})

http.interceptors.request.use(config => {
  const token = getToken()
  const requestId = createRequestId()
  config.headers = config.headers || {}
  config.headers['X-Request-Id'] = requestId
  window.sessionStorage.setItem(REQUEST_ID_KEY, requestId)
  if (token) config.headers.Authorization = 'Bearer ' + token
  // 跨公司用户统一带上当前选择的公司（0=全部公司）；普通用户不携带，由后端按所属公司处理。
  const companyHeader = getCompanyHeaderValue(getStoredUser())
  if (companyHeader !== null) config.headers['X-Company-Id'] = companyHeader
  return config
})

http.interceptors.response.use(
  response => {
    const requestId = response.headers?.['x-request-id']
    if (requestId) window.sessionStorage.setItem(REQUEST_ID_KEY, requestId)
    return response
  },
  error => {
    const requestId = error.response?.headers?.['x-request-id']
    if (requestId) window.sessionStorage.setItem(REQUEST_ID_KEY, requestId)
    error.requestId = requestId || window.sessionStorage.getItem(REQUEST_ID_KEY)
    const publicPage = window.location.pathname === '/login' || window.location.pathname === '/register'
    if (error.response?.status === 401 && !publicPage) {
      clearAuth()
      const redirect = window.location.pathname + window.location.search
      window.location.replace('/login?redirect=' + encodeURIComponent(redirect))
    }
    // 403 可能是后台刚调整了权限：通知应用刷新一次权限，菜单/页签/按钮随后自动更新。
    if (error.response?.status === 403) {
      window.dispatchEvent(new Event('ct-permission-changed'))
    }
    return Promise.reject(error)
  }
)

export default http
