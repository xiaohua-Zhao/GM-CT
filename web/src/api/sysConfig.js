import http from './http'

export function getSysConfigDefines(params) {
  return http.get('/sys/config-defines/page', { params })
}

export function createSysConfigDefine(data) {
  return http.post('/sys/config-defines', data)
}

export function updateSysConfigDefine(id, data) {
  return http.put('/sys/config-defines/' + id, data)
}

export function deleteSysConfigDefine(id) {
  return http.delete('/sys/config-defines/' + id)
}

export function getSysConfigValues(params) {
  return http.get('/sys/config-values/page', { params })
}

export function createSysConfigValue(data) {
  return http.post('/sys/config-values', data)
}

export function updateSysConfigValue(id, data) {
  return http.put('/sys/config-values/' + id, data)
}

export function deleteSysConfigValue(id) {
  return http.delete('/sys/config-values/' + id)
}
