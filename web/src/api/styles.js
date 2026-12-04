import http from './http'

// 款式详情：按主键读取款式主档。
export function getStyle(id) {
  return http.get(`/sys/styles/${id}`)
}
// 款式新增：款号为空时后端按 STYLE 编码规则自动生成。
export function createStyle(data) {
  return http.post('/sys/styles', data)
}
// 款式修改：按主键覆盖主档字段。
export function updateStyle(id, data) {
  return http.put(`/sys/styles/${id}`, data)
}
// 按款式读取全部工序行，供详情页一次性维护。
export function listStyleProcesses(styleId) {
  return http.get(`/sys/style-processes/byStyle/${styleId}`)
}
// 按款式读取全部用料行，供详情页一次性维护。
export function listStyleMaterials(styleId) {
  return http.get(`/sys/style-materials/byStyle/${styleId}`)
}
// 款式复制：后台以源款式为模板新建一条款式（含工序、所需物料），返回新记录主键与款号。
export function copyStyles(id) {
  return http.post('/sys/styles/copyStyles', null, { params: { id } })
}
