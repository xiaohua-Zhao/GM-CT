import http from './http'

// 每日报工录入上下文：组长可选订单、计划、工序任务与小工序进度。
export const getReportEntryContext = params => http.get('/wg/reports/entry-context', { params })
// 提交一批每日工作量：落「待确认」，不推进进度、不生成工资单。
export const submitReportBatch = data => http.post('/wg/reports/batch', data)
// 按月上汇总已确认报工：为每人新建或累计当月计件工资单，已发放的不覆盖。
export const generateWageBills = (period, deptId) =>
  http.post('/wg/bills/generate', null, { params: deptId ? { period, deptId } : { period } })

// 我的报工上下文：本人身份、组别与本组在产计划工序。
export const getMyReportContext = () => http.get('/wg/reports/my-context')
// 工人自助报工，单条提交，落「待确认」。
export const submitMyReport = data => http.post('/wg/reports/my-submit', data)
// 本人历史报工记录。
export const getMyReportHistory = params => http.get('/wg/reports/my-history', { params })
// 确认报工（组长/生产部负责人）。
export const confirmReports = data => http.post('/wg/reports/confirm', data)
// 退回报工，必须填原因。
export const rejectReports = data => http.post('/wg/reports/reject', data)
// 撤销确认，回退进度。
export const revokeConfirmReports = data => http.post('/wg/reports/revoke-confirm', data)
// 报工流水汇总。
export const getReportSummary = params => http.get('/wg/reports/summary', { params })
// 按订单生成工资单。
export const generateBillsByOrder = data => http.post('/wg/bills/generate-by-order', data)
// 按订单生成工资单的候选已完工/已关闭订单（权限跟随工资单页面）。
export const getBillEligibleOrders = () => http.get('/wg/bills/eligible-orders')
// 工资单提交财务。
export const submitBillsToFinance = data => http.post('/wg/bills/submit-finance', data)