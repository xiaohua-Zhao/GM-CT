import http from './http'

// 审批流配置分页查询。
export function getApprovalFlows(params) {
  return http.get('/sys/approval-flows/page', { params })
}

// 审批流配置下拉数据：启用角色（含角色下人员）与在职人员。
export function getApprovalFlowOptions() {
  return http.get('/sys/approval-flows/options')
}

export function getApprovalFlowDetail(id) {
  return http.get('/sys/approval-flows/' + id)
}

export function createApprovalFlow(data) {
  return http.post('/sys/approval-flows', data)
}

export function updateApprovalFlow(id, data) {
  return http.put('/sys/approval-flows/' + id, data)
}

export function deleteApprovalFlow(id) {
  return http.delete('/sys/approval-flows/' + id)
}

// 启动/启用审批流。
export function enableApprovalFlow(id) {
  return http.post('/sys/approval-flows/' + id + '/enable')
}

// 停用审批流。
export function disableApprovalFlow(id) {
  return http.post('/sys/approval-flows/' + id + '/disable')
}
