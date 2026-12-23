import http from './http'

// 查询公司内部账户列表（含实时余额、管理人员、当月/上月收支统计）。
export function getCompanyAccounts() {
  return http.get('/fin/company-accounts')
}

// 查询启用的公司内部账户下拉选项。
export function getCompanyAccountOptions() {
  return http.get('/fin/company-accounts/options')
}

// 查询公共账户账户管理人员候选项（在职/试用员工，权限跟随公共账户页面）。
export function getCompanyAccountManagerOptions() {
  return http.get('/fin/company-accounts/manager-options')
}

// 新增公司内部账户。
export function createCompanyAccount(data) {
  return http.post('/fin/company-accounts', data)
}

// 编辑公司内部账户。
export function updateCompanyAccount(id, data) {
  return http.put('/fin/company-accounts/' + id, data)
}

// 删除公司内部账户（已有流水时后端拦截，提示改为停用）。
export function deleteCompanyAccount(id) {
  return http.delete('/fin/company-accounts/' + id)
}

// 分页查询账户流水。
export function getCompanyAccountFlows(id, params) {
  return http.get(`/fin/company-accounts/${id}/flows`, { params })
}

// 提交账户资金调度申请（按所选审批流审批，审批通过后再生成调度流水）。
export function createAccountTransfer(data) {
  return http.post('/fin/company-accounts/transfers', data)
}

// 公共账户调度可选审批流（已启用、使用类型为公共账户）。
export function getTransferFlowOptions() {
  return http.get('/fin/company-accounts/transfer-flow-options')
}

// 分页查询资金调度申请记录（scope：全部 / mine 我的申请 / todo 待我审批）。
export function getAccountTransfers(params) {
  return http.get('/fin/company-accounts/transfers', { params })
}

// 查询调度申请详情（含审批节点进度）。
export function getAccountTransferDetail(id) {
  return http.get('/fin/company-accounts/transfers/' + id)
}

// 审批通过当前节点。
export function approveAccountTransfer(id) {
  return http.post(`/fin/company-accounts/transfers/${id}/approve`)
}

// 驳回调度申请。
export function rejectAccountTransfer(id, data) {
  return http.post(`/fin/company-accounts/transfers/${id}/reject`, data)
}

// 申请人重新提交已驳回的调度申请。
export function resubmitAccountTransfer(id, data) {
  return http.post(`/fin/company-accounts/transfers/${id}/resubmit`, data)
}

// 管理员改派调度申请当前审批节点审批人。
export function reassignAccountTransfer(id, data) {
  return http.post(`/fin/company-accounts/transfers/${id}/reassign`, data)
}

// 申请人撤回审批中的调度申请。
export function cancelAccountTransfer(id) {
  return http.post(`/fin/company-accounts/transfers/${id}/cancel`)
}
