import http from './http'

// 裁剪报工页初始化：本人/本组信息、可裁计划、规格字典。
export const getCutReportContext = () => http.get('/pl/cut/report-context')
// 提交裁剪报工（多行规格），保存同时生成裁片包与二维码。
export const submitCutReport = data => http.post('/pl/cut/reports', data)

// 裁片包分页。
export const getCutPackagePage = params => http.get('/pl/cut-packages/page', { params })
// 裁片包详情。
export const getCutPackageDetail = id => http.get(`/pl/cut-packages/${id}`)
// 拆分裁片包：mode=AVG 平均拆，mode=CUSTOM 自定义拆。
export const splitCutPackages = data => http.post('/pl/cut-packages/split', data)
// 扫码领料。
export const issueCutPackage = data => http.post('/pl/cut-packages/issue', data)
// 包完工。
export const finishCutPackage = data => http.post('/pl/cut-packages/finish', data)
// 批量取标签数据。
export const getCutPackageLabels = ids => http.get('/pl/cut-packages/labels', { params: { ids: ids.join(',') } })
// 扫码解析包信息（支持整段 URL 或纯包号）。
export const getCutPackageByCode = code => http.get('/pl/cut-packages/by-code', { params: { code } })
// 规格字典。
export const getPackageSizes = () => http.get('/pl/cut-packages/sizes')
// 新增规格（输入即新增）。
export const addPackageSize = sizeCode => http.post('/pl/cut-packages/sizes', { sizeCode })