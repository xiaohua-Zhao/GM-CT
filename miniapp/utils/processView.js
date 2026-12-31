/**
 * 工序说明展示数据整理：生产计划进度与工序任务详情统一整理成卡片行，
 * 供小程序「查看工序」弹层使用，保证组长能清楚看到每道工序的作业说明。
 */
const { plain, money } = require('./format')

const TASK_PROCESS_STATUS_TEXT = { 1: '待生产', 2: '生产中', 3: '已完成', 4: '已驳回' }
const TASK_PROCESS_STATUS_CLASS = {
  1: 'pv-st-pending',
  2: 'pv-st-active',
  3: 'pv-st-done',
  4: 'pv-st-rejected'
}
const PROCESS_STAGE_TEXT = { 1: '裁剪', 2: '缝制', 3: '剪线', 4: '整烫', 5: '包装', 6: '质检' }

function hasValue(value) {
  return value !== null && value !== undefined && value !== ''
}

function descText(value) {
  return hasValue(value) ? String(value).replace(/\r\n/g, '\n').trim() : ''
}

function qtyText(value) {
  return hasValue(value) ? plain(value) : ''
}

function priceText(value) {
  return hasValue(value) ? `¥${money(value)}` : ''
}

/**
 * 生产计划工序行：取进度接口返回的计划工序（含工序说明快照）。
 */
function buildPlanProcessRows(processes, stageName) {
  return (processes || []).map((item, index) => ({
    key: item.planProcessId != null ? `p-${item.planProcessId}` : `p-${index}`,
    index: index + 1,
    name: item.processName || '工序',
    desc: descText(item.processDesc),
    stageText: stageName || PROCESS_STAGE_TEXT[Number(item.processStage)] || '',
    statusText: '',
    statusClass: '',
    qtyPlanText: qtyText(item.qtyPlan),
    qtyDoneText: qtyText(item.qtyDone),
    priceText: priceText(item.price)
  }))
}

/**
 * 工序任务详情行：整道工序拆了小工序时按小工序展示（每道小工序有自己的说明），
 * 没有小工序时展示该阶段的计划工序。
 */
function buildTaskProcessRows(detail) {
  const subs = (detail && detail.subTasks) || []
  const processes = (detail && detail.processes) || []
  const useSubs = subs.length > 0
  const source = useSubs ? subs : processes
  return source.map((item, index) => {
    const rawStatus = Number(item.status)
    const statusText = TASK_PROCESS_STATUS_TEXT[rawStatus] || ''
    return {
      key: (useSubs ? 's-' : 'p-') + (item.id != null ? item.id : index),
      index: index + 1,
      name: useSubs ? (item.subName || item.processName || '小工序') : (item.processName || '工序'),
      desc: descText(item.processDesc),
      stageText: '',
      statusText,
      statusClass: TASK_PROCESS_STATUS_CLASS[rawStatus] || '',
      qtyPlanText: qtyText(item.qtyPlan),
      qtyDoneText: qtyText(item.qtyDone),
      priceText: priceText(item.price)
    }
  })
}

/** 工序任务查看弹层副标题：任务号、计划、阶段、数量。 */
function buildTaskSubtitle(row, detail) {
  const task = (detail && detail.task) || {}
  const merged = { ...(row || {}), ...task }
  const stageText = PROCESS_STAGE_TEXT[Number(merged.processStage)] || ''
  return [
    merged.taskNo ? `任务 ${merged.taskNo}` : '',
    merged.prodPlanNo ? `计划 ${merged.prodPlanNo}` : '',
    stageText ? `阶段 ${stageText}` : '',
    hasValue(merged.qtyPlan) ? `计划 ${plain(merged.qtyPlan)} 件` : ''
  ].filter(Boolean).join(' · ')
}

module.exports = {
  PROCESS_STAGE_TEXT,
  buildPlanProcessRows,
  buildTaskProcessRows,
  buildTaskSubtitle
}
