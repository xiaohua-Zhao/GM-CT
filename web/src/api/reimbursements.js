import http from './http'

export function getReimbursements(params) {
  return http.get('/fin/reimbursements/page', { params })
}

export function getReimbursementInit() {
  return http.get('/fin/reimbursements/init')
}

export function getReimbursementDetail(id) {
  return http.get('/fin/reimbursements/' + id)
}

export function createReimbursement(data) {
  return http.post('/fin/reimbursements', data)
}

export function updateReimbursement(id, data) {
  return http.put('/fin/reimbursements/' + id, data)
}

export function deleteReimbursement(id) {
  return http.delete('/fin/reimbursements/' + id)
}

export function submitReimbursement(id) {
  return http.post('/fin/reimbursements/' + id + '/submit')
}

export function approveReimbursement(id) {
  return http.post('/fin/reimbursements/' + id + '/approve')
}

export function rejectReimbursement(id, data) {
  return http.post('/fin/reimbursements/' + id + '/reject', data)
}

// 管理员改派报账单当前审批节点审批人。
export function reassignReimbursement(id, data) {
  return http.post('/fin/reimbursements/' + id + '/reassign', data)
}

export function confirmReimbursement(id, data) {
  return http.post('/fin/reimbursements/' + id + '/reimburse', data)
}

export function getReimbursementAttachments(id) {
  return http.get('/fin/reimbursements/' + id + '/attachments')
}

export function saveReimbursementAttachments(id, data) {
  return http.post('/fin/reimbursements/' + id + '/attachments', data)
}

export function deleteReimbursementAttachment(id, attachId) {
  return http.delete('/fin/reimbursements/' + id + '/attachments/' + attachId)
}

export function getReimbursementLogs(id) {
  return http.get('/fin/reimbursements/' + id + '/logs')
}

export function getReimbursementRelationOptions(params) {
  return http.get('/fin/reimbursements/relation-options', { params })
}

// 报账单可选审批流：仅已启动的报账类型审批流及其节点。
export function getReimbursementFlowOptions() {
  return http.get('/fin/reimbursements/flow-options')
}
