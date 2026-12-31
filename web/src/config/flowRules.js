/**
 * 单据流程规则 —— 前端「状态 → 动作 / 颜色 / 文案」的唯一来源。
 *
 * 为什么有这个文件：原先每个页面各写一份 statusType() 映射，操作按钮的
 * v-if="row.status === 2" 又散在模板里，同一状态在 4 个文件里各写一遍，
 * 改流程时必然漏改。现在页面只查这张表，新增状态只改这一处。
 *
 * 约定：
 * 1. 状态码与中文文案一律来自后端枚举（/api/sys/options → enums），本文件只放交互规则；
 * 2. actions[].key 对应页面里的 handler 表，页面不再关心「什么时候显示」；
 * 3. only / hide / disable 里写状态码数组，语义分别是「只在」「隐藏于」「在这些状态置灰」。
 */

export const FLOWS = {
  // 订单：审核与可做性评审合并为一个动作(1,9) → 制作样衣(2) → 样衣生成中(30) → 样衣已完成(40) → 生产计划 → 关闭
  ORDER: {
    enumKey: 'ORDER_STATUS',
    tag: { [ORDER_STATUS.INITIAL]: 'info', [ORDER_STATUS.REAUDIT]: 'warning', [ORDER_STATUS.AUDITED]: 'warning', [ORDER_STATUS.SAMPLE_GENERATING]: 'primary', [ORDER_STATUS.SAMPLE_COMPLETED]: 'success', [ORDER_STATUS.WAIT_PRODUCING]: 'warning', [ORDER_STATUS.PRODUCING]: 'primary', [ORDER_STATUS.PRODUCTION_COMPLETED]: 'success', [ORDER_STATUS.CLOSED]: 'danger', [ORDER_STATUS.PAUSED]: 'warning', [ORDER_STATUS.PART_DELIVERED]: 'warning', [ORDER_STATUS.DONE]: 'success', [ORDER_STATUS.DELAYED]: 'danger' },
    actions: [
      { key: 'audit', btn: 'warning', only: [ORDER_STATUS.INITIAL, ORDER_STATUS.REAUDIT], text: row => (Number(row.status) === ORDER_STATUS.REAUDIT ? '重新评审' : '订单评审') },
      { key: 'samples', btn: 'primary', only: [ORDER_STATUS.AUDITED], label: '制作样衣' },
      { key: 'plan', btn: 'primary', only: [ORDER_STATUS.SAMPLE_COMPLETED], label: '下发计划' },
      { key: 'close', btn: 'danger', only: [ORDER_STATUS.INITIAL, ORDER_STATUS.REAUDIT], label: '关闭订单' },
      { key: 'delete', btn: 'danger', only: [ORDER_STATUS.INITIAL, ORDER_STATUS.REAUDIT, ORDER_STATUS.CLOSED], label: '删除' }
    ]
  },

  // 样衣：制作中(1) → 已寄出(2) → 客户确认中(3) → 通过(4) / 不通过(5) → 作废(6)
  SAMPLE: {
    enumKey: 'SAMPLE_STATUS',
    tag: { 1: 'info', 2: 'warning', 3: 'warning', 4: 'success', 5: 'danger', 6: 'info' },
    actions: [
      { key: 'view', btn: 'primary', only: [SAMPLE_STATUS.PASSED, SAMPLE_STATUS.VOID], label: '查看' },
      { key: 'edit', btn: 'primary', only: [SAMPLE_STATUS.MAKING, SAMPLE_STATUS.SENT, SAMPLE_STATUS.CONFIRMING, SAMPLE_STATUS.REJECTED], label: '编辑' },
      { key: 'attachments', btn: 'primary', label: '附件管理' },
      { key: 'made', btn: 'success', only: [SAMPLE_STATUS.MAKING, SAMPLE_STATUS.REJECTED], label: '样衣已制作' },
      { key: 'confirm', btn: 'success', only: [SAMPLE_STATUS.SENT, SAMPLE_STATUS.CONFIRMING], label: '客户确认' },
      { key: 'remove', btn: 'danger', disableWhen: row => Number(row.attachCount || 0) > 0, label: '删除' }
    ]
  },

  // 生产计划：待下达(1) → 已下达(2) → 生产中(3) → 已完工(4)；不再提供新驳回操作
  PLAN: {
    enumKey: 'PROD_PLAN_STATUS',
    tag: { 1: 'info', 2: 'warning', 3: 'primary', 4: 'success', 5: 'warning', 6: 'danger', 7: 'danger' },
    actions: [
      { key: 'view', btn: 'primary', label: '查看' },
      { key: 'viewProcess', btn: 'primary', label: '查看工序' },
      { key: 'edit', btn: 'primary', label: '编辑', disableWhen: row => Number(row.status) !== PLAN_STATUS.DRAFT },
      { key: 'req', btn: 'warning', label: '领料' },
      { key: 'release', btn: 'success', only: [PLAN_STATUS.DRAFT], label: '下发生产' },
      { key: 'remove', btn: 'danger', hide: [PLAN_STATUS.DONE], label: '删除' }
    ]
  },

  // 领料单：新建(1) → 待出库(2) → 已出库(3) → 已领料(4)；作废(5)
  // ctx.planEditable：所属生产计划是否仍可编辑（计划已下达后领料单只读），由页面传入。
  MATERIAL_REQ: {
    enumKey: 'MATERIAL_REQ_STATUS',
    tag: { 1: 'info', 2: 'warning', 3: 'primary', 4: 'success', 5: 'danger' },
    actions: [
      { key: 'edit', btn: 'primary', only: [MATERIAL_REQ_STATUS.NEW], label: '编辑明细', link: true, when: (row, ctx) => ctx?.planEditable !== false },
      { key: 'void', btn: 'danger', only: [MATERIAL_REQ_STATUS.NEW], label: '作废', disableWhen: (row, ctx) => ctx?.planEditable === false },
      { key: 'confirmOut', btn: 'primary', only: [MATERIAL_REQ_STATUS.WAIT_OUT], label: '去流水页确认出库' },
      { key: 'pick', btn: 'success', only: [MATERIAL_REQ_STATUS.OUT], label: '组长确认领料' }
    ]
  },

  // 工序任务：待下发(1) → 已下发(2) → 组长已领取(3) → 生产中(4) → 已完成(5)；不再提供驳回
  // 裁剪/缝制/剪线/整烫/包装五个工序页（ctx.stage 1~5）：领完料才显示开工，开工后才显示完工。
  TASK: {
    enumKey: 'PROD_TASK_STATUS',
    tag: { 1: 'info', 2: 'warning', 3: 'primary', 4: 'warning', 5: 'success', 6: 'info', 7: 'info', 8: 'danger' },
    actions: [
      { key: 'viewProcess', btn: 'primary', label: '查看工序' },
      { key: 'material', btn: 'warning', label: '领料' },
      { key: 'pickup', btn: 'primary', only: [TASK_STATUS.DRAFT],
        when: (row, ctx) => !isMaterialGatedTask(ctx) || Number(row.materialPicked) === 1, label: '领取' },
      { key: 'start', btn: 'primary', only: [TASK_STATUS.DRAFT, TASK_STATUS.CLAIMED],
        when: (row, ctx) => !isMaterialGatedTask(ctx) || Number(row.materialPicked) === 1, label: '开工' },
      { key: 'finish', btn: 'success',
        when: (row, ctx) => isMaterialGatedTask(ctx)
          ? Number(row.status) === TASK_STATUS.PRODUCING
          : [TASK_STATUS.CLAIMED, TASK_STATUS.PRODUCING].includes(Number(row.status)),
        label: '完工' }
    ]
  },

  // 采购订单：待审(1) → 已审(2) → 部分到货(3) → 已到货(4) → 已入库(5)；取消(6)
  PURCHASE: {
    enumKey: 'PURCHASE_STATUS',
    tag: { 10: 'info', 15: 'danger', 20: 'primary', 30: 'warning', 40: 'warning', 50: 'success', 90: 'info' },
    actions: []
  }
}

function isMaterialGatedTask(ctx) {
  const stage = Number(ctx?.stage || 0)
  return stage >= 1 && stage <= 5
}

/** 状态标签颜色，未定义时回退 info。 */
export function tagTypeOf(flowKey, status) {
  const flow = FLOWS[flowKey]
  const type = flow?.tag?.[Number(status)]
  return type || 'info'
}

/**
 * 取某行可执行的动作（已过滤显示条件、算好文案与置灰态）。
 * 返回 [] 表示该行没有可执行动作，页面据此显示占位符「—」。
 */
export function actionsOf(flowKey, row, ctx) {
  const flow = FLOWS[flowKey]
  if (!flow || !row) return []
  const status = Number(row.status)
  return flow.actions
    .filter(action => {
      if (action.only && !action.only.includes(status)) return false
      if (action.hide && action.hide.includes(status)) return false
      if (action.when && !action.when(row, ctx)) return false
      return true
    })
    .map(action => ({
      key: action.key,
      btn: action.btn,
      link: !!action.link,
      text: action.text ? action.text(row) : action.label,
      disabled: action.disableWhen ? !!action.disableWhen(row, ctx) : false
    }))
}

/** 某状态是否允许编辑（页面表单/行内编辑入口用）。 */
export function isEditable(flowKey, row) {
  const flow = FLOWS[flowKey]
  if (!flow || !row) return false
  const action = flow.actions.find(item => item.key === 'edit')
  if (!action) return false
  const status = Number(row.status)
  if (action.only && !action.only.includes(status)) return false
  if (action.hide && action.hide.includes(status)) return false
  if (action.disableWhen && action.disableWhen(row)) return false
  return true
}
import { MATERIAL_REQ_STATUS, ORDER_STATUS, PLAN_STATUS, SAMPLE_STATUS, TASK_STATUS } from '../constants/business'
