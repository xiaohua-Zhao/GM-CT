import http from './http'

// 调用后端登录接口，提交账号密码并返回 JWT 登录结果。
export function login(data) {
  return http.post('/auth/login', data)
}

// 员工自助注册账号，注册后为未启用状态，需管理员在人员管理中绑定部门和角色。
export function registerAccount(data) {
  return http.post('/auth/register', data)
}

// 注册登录名默认值：根据姓名返回拼音。
export function previewRegisterLoginName(name) {
  return http.get('/auth/register/pinyin', { params: { name } })
}

// 调用后端接口获取当前 JWT 对应的登录用户信息。
export function getCurrentUser() {
  return http.get('/auth/me')
}

// 调用后端退出登录接口，结束当前会话。
export function logout() {
  return http.post('/auth/logout')
}

// 当前员工修改自己的登录密码。
export function changePassword(data) {
  return http.put('/auth/password', data)
}
