import http from './http'

export function getDispatchPage(params) {
  return http.get('/dv/dispatches/page', { params })
}
export function createDispatch(data) {
  return http.post('/dv/dispatches', data)
}
export function getDispatchTargetOptions() {
  return http.get('/dv/dispatches/target-options')
}
export function dispatchAction(id, action, data) {
  return http.post(`/dv/dispatches/${id}/${action}`, data || {})
}

export function getRepairPage(params) {
  return http.get('/dv/repairs/page', { params })
}
export function createRepair(data) {
  return http.post('/dv/repairs', data)
}
export function repairAction(id, action, data) {
  return http.post(`/dv/repairs/${id}/${action}`, data || {})
}