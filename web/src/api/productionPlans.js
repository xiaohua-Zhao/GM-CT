import http from './http'
import { createOne, deleteOne, getPage, updateOne } from './crud'

// 分页查询生产计划。
export const getPlanPage = params => getPage('/pl/plans', params)
// 查询可创建生产计划的订单。
export const getEligibleOrders = params => http.get('/pl/plans/eligible-orders', { params })
// 查询生产计划下的工序任务。
export const getPlanTasks = prodPlanId => http.get('/pl/tasks/by-plan/' + prodPlanId)
// 任务状态推进：领取（待下发→组长已领取）、开工（→生产中）、完工（→已完成）。
export const pickupTask = taskId => http.post('/pl/tasks/' + taskId + '/pickup')
export const startTask = taskId => http.post('/pl/tasks/' + taskId + '/start')
export const finishTask = taskId => http.post('/pl/tasks/' + taskId + '/finish')
// 查询生产计划下的领料单（同一 req_no 的多行明细聚合成一张单）。
export const getMaterialReqs = prodPlanId => http.get('/pl/plans/' + prodPlanId + '/material-reqs')
// 按订单款式用料生成领料明细模板。
export const getMaterialReqTemplate = prodPlanId => http.get('/pl/plans/' + prodPlanId + '/material-req/template')
// 保存领料单（新增生成单号，覆盖复用原单号）。
export const saveMaterialReq = (prodPlanId, data) => http.post('/pl/plans/' + prodPlanId + '/material-req', data)
// 组长确认领料（已出库 → 已领料）。
export const confirmPickMaterialReq = (prodPlanId, reqNo) =>
  http.post('/pl/plans/' + prodPlanId + '/material-reqs/confirm-pick', null, { params: { reqNo } })
// 工序组长批量确认领料：每张都必须已出库，任一张不合格整批回滚。
export const confirmPickBatch = (prodPlanId, reqNos) =>
  http.post('/pl/plans/' + prodPlanId + '/material-reqs/batch-confirm', reqNos)
// 工序组长驳回生产计划：计划与当前工序同步置驳回，原因必填。
export const rejectPlan = (prodPlanId, data) =>
  http.post('/pl/plans/' + prodPlanId + '/reject', data)
// 撤销驳回：计划回到驳回前的状态（未下发回到待下发，已下发回到已下发待生产），驳回的工序与任务一并恢复。
export const reopenPlan = prodPlanId => http.post('/pl/plans/' + prodPlanId + '/reopen')
// 作废领料单。
export const voidMaterialReq = (prodPlanId, reqNo) =>
  http.post('/pl/plans/' + prodPlanId + '/material-reqs/void', null, { params: { reqNo } })
// 下发生产：生成待确认的出入库流水（出库单），不校验、不扣库存；库存在流水页确认出库时校验。
export const releasePlan = prodPlanId => http.post('/pl/plans/' + prodPlanId + '/release')
// 新建生产计划。
export const createPlan = data => createOne('/pl/plans', data)
// 修改生产计划。
export const updatePlan = (id, data) => updateOne('/pl/plans', id, data)
// 删除生产计划。
export const deletePlan = id => deleteOne('/pl/plans', id)
// 查询生产计划下的工序清单（t_pl_plan_process）。
export const getPlanProcesses = prodPlanId => http.get('/pl/plans/' + prodPlanId + '/processes')
// 保存生产计划的工序清单（整体覆盖，有报工进度的工序不允许调整）。
export const savePlanProcesses = (prodPlanId, rows) => http.post('/pl/plans/' + prodPlanId + '/processes', rows)
// 批量查询生产计划进度（总完成率 + 每道工序/小工序累计完成量）。
export const getPlanProgressBatch = prodPlanIds => http.post('/pl/plans/progress-batch', prodPlanIds)
