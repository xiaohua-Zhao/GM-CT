import http from './http'

// 财务工资单总览：双月周期、管理人员工资（基础工资+绩效）与工人计件工资单。
export const getFinanceWageOverview = cycleStart =>
  http.get('/wg/finance-wages/overview', { params: cycleStart ? { cycleStart } : {} })
// 保存管理人员本期绩效工资（没有工资单自动新建草稿）。
export const saveFinanceWagePerformance = data => http.post('/wg/finance-wages/management/save', data)
// 财务核对确认工资单（草稿管理工资单 / 待财务核对的计件工资单 → 待发放）。
export const confirmFinanceWageBills = billIds => http.post('/wg/finance-wages/confirm', { billIds })
// 确认发放工资单（待发放 → 已发放）。
export const payFinanceWageBills = billIds => http.post('/wg/finance-wages/pay', { billIds })
// 工人计件工资单明细：工资单信息 + 工资流水（报工明细）+ 发放记录。
export const getFinanceWageWorkerDetail = billId => http.get(`/wg/finance-wages/worker/${billId}/detail`)
