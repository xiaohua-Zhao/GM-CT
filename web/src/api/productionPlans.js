import http from './http'
import { createOne, deleteOne, getPage, updateOne } from './crud'

// 分页查询生产计划。
export const getPlanPage = params => getPage('/pl/plans', params)
// 查询可创建生产计划的订单。
export const getEligibleOrders = params => http.get('/pl/plans/eligible-orders', { params })
// 新增生产计划选择订单后加载订单明细（权限由生产计划新增控制），可按生产工序返回已下发/剩余数量。
export const getEligibleOrderDetail = (orderId, prodProcess) =>
  http.get('/pl/plans/eligible-orders/' + orderId + '/detail', { params: prodProcess ? { prodProcess } : {} })
// 生产计划归属部门选项：只返回生产部下面的启用子部门。
export const getPlanDeptOptions = companyId =>
  http.get('/pl/plans/dept-options', { params: companyId ? { companyId } : {} })
// 查询生产计划下的工序任务。
export const getPlanTasks = prodPlanId => http.get('/pl/tasks/by-plan/' + prodPlanId)
// 工序任务编辑详情（任务 + 计划工序 + 小工序及工序说明）。
export const getTaskDetail = taskId => http.get('/pl/tasks/' + taskId + '/detail')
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
// 组长/生产主管确认领料：生成领料出库单并扣库存；allowShortage=true 时库存不足部分登记欠料。
export const confirmPickMaterialReq = (prodPlanId, reqNo, allowShortage = false) =>
  http.post('/pl/plans/' + prodPlanId + '/material-reqs/confirm-pick', null, { params: { reqNo, allowShortage } })
// 继续领料：复制原领料单物料生成新领料单，数量自己填写。
export const continueMaterialReq = (prodPlanId, reqNo) =>
  http.post('/pl/plans/' + prodPlanId + '/material-reqs/continue', null, { params: { reqNo } })
// 补发欠料：按领料明细行补发出库并核销欠料。
export const issueMaterialShortage = (prodPlanId, materialReqId, qty) =>
  http.post('/pl/plans/' + prodPlanId + '/material-shortages/' + materialReqId + '/issue', null, { params: { qty } })
// 核销/关闭欠料。
export const closeMaterialShortage = (prodPlanId, materialReqId, remark) =>
  http.post('/pl/plans/' + prodPlanId + '/material-shortages/' + materialReqId + '/close', null, { params: { remark } })
// 生产退料：按领料明细行退料入库。
export const returnMaterialReq = (prodPlanId, materialReqId, qty, remark) =>
  http.post('/pl/plans/' + prodPlanId + '/material-reqs/' + materialReqId + '/return', null, { params: { qty, remark } })
// 工序组长批量确认领料：每张都必须已出库，任一张不合格整批回滚。
export const confirmPickBatch = (prodPlanId, reqNos) =>
  http.post('/pl/plans/' + prodPlanId + '/material-reqs/batch-confirm', reqNos)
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
