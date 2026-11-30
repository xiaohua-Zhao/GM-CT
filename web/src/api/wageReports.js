import http from './http'

// 每日报工录入上下文：组长可选订单、计划、工序任务与小工序进度。
export const getReportEntryContext = params => http.get('/wg/reports/entry-context', { params })
// 提交一批每日工作量：服务端自动取价、按计划创建顺序分配件数并回写工序进度。
export const submitReportBatch = data => http.post('/wg/reports/batch', data)
// 按月上汇总已审核报工：为每人新建或累计当月计件工资单，已发放的不覆盖。
export const generateWageBills = (period, deptId) =>
  http.post('/wg/bills/generate', null, { params: deptId ? { period, deptId } : { period } })
