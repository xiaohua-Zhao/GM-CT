// 前后端共享的业务状态值与协议字符串，必须与后端 BizEnums.java 保持同步。
// 状态中文名称仍由后端 /api/sys/options 返回，前端只保留稳定数值和动作值。
export const AUDIT_RESULT = Object.freeze({ PASS: 'pass', REJECT: 'reject' })

export const PERMISSION_ACTION = Object.freeze({
  VIEW: 'view', ADD: 'add', EDIT: 'edit', DELETE: 'delete', APPROVE: 'approve', ALL: '*'
})

export const PROGRESS_STATE = Object.freeze({
  DONE: 'done', CURRENT: 'current', PENDING: 'pending', CLOSED: 'closed'
})

export const ORDER_STATUS = Object.freeze({
  INITIAL: 10, REAUDIT: 15, AUDITED: 20, SAMPLE_GENERATING: 30, SAMPLE_COMPLETED: 40,
  WAIT_PRODUCING: 50, PRODUCING: 60, PRODUCTION_COMPLETED: 70,
  CLOSED: 80, PAUSED: 85, PART_DELIVERED: 90, DONE: 95, DELAYED: 96
})

export const ORDER_REVIEW = Object.freeze({ NONE: 0, PRODUCIBLE: 1, NOT_PRODUCIBLE: 2 })
export const SAMPLE_STATUS = Object.freeze({ MAKING: 1, SENT: 2, CONFIRMING: 3, PASSED: 4, REJECTED: 5, VOID: 6 })
export const PLAN_STATUS = Object.freeze({ DRAFT: 1, RELEASED: 2, PRODUCING: 3, DONE: 4, PAUSED: 5, CANCELED: 6, REJECTED: 7 })
export const RECEIPT_STATUS = Object.freeze({ WAIT_CHECK: 10, PART_PASS: 20, STORED: 30, VOID: 90 })
export const PURCHASE_STATUS = Object.freeze({ WAIT_AUDIT: 10, RE_AUDIT: 15, AUDITED: 20, PART_ARRIVED: 30, ARRIVED: 40, STORED: 50, CLOSED: 90 })
export const PURCHASE_REVIEW_MODE = Object.freeze({ SUBMIT_REVIEW: 1, SELF_APPROVE: 2 })
export const PURCHASE_ARRIVE_FINISH_MODE = Object.freeze({ AUTO_FULL: 1, MANUAL_CONFIRM: 2 })
export const TASK_STATUS = Object.freeze({ DRAFT: 1, ISSUED: 2, CLAIMED: 3, PRODUCING: 4, DONE: 5, PAUSED: 6, CANCELED: 7, REJECTED: 8 })
export const MATERIAL_REQ_STATUS = Object.freeze({ NEW: 1, WAIT_OUT: 2, OUT: 3, PICKED: 4, VOID: 5 })
export const MATERIAL_REQ_TYPE = Object.freeze({ MAIN: 1, AUXILIARY: 2, SUPPLEMENT: 3 })
export const FIN_PLAN_STATUS = Object.freeze({ UNPAID: 0, PART: 1, SETTLED: 2, OVERDUE: 3 })
export const DELIVERY_STATUS = Object.freeze({ DRAFT: 1, OUT: 2, SENT: 3, SIGNED: 4, ABNORMAL: 5, VOID: 6 })
export const DELIVERY_SIGN_STATUS = Object.freeze({ UNSIGNED: 0, SIGNED: 1, ABNORMAL: 2 })
export const QC_RECORD_STATUS = Object.freeze({ DRAFT: 1, SUBMITTED: 2, VOID: 3 })
export const QC_INSPECTION_RESULT = Object.freeze({ PASSED: 1, FAILED: 2 })
export const REPAIR_STATUS = Object.freeze({ WAIT_REPAIR: 1, REPAIRING: 2, DONE: 3, SCRAPPED: 4 })
export const QC_RECHECK_STATUS = Object.freeze({ WAIT: 0, PASSED: 1, FAILED: 2 })
export const PROCESS_STAGE = Object.freeze({ CUTTING: 1, SEWING: 2, THREAD: 3, IRONING: 4, PACKING: 5, QC: 6 })
export const PAYMENT_STATUS = Object.freeze({ UNPAID: 0, PARTIAL: 1, SETTLED: 2, OVERDUE: 3 })
export const FIN_FLOW_TYPE = Object.freeze({ RECEIVABLE: 1, PAYABLE: 2, RECEIPT: 3, PAYMENT: 4, EXPENSE: 5, OTHER_INCOME: 6 })
export const FIN_FLOW_STATUS = Object.freeze({ WAIT_AUDIT: 1, AUDITED: 2, VOID: 3 })
export const FIN_FLOW_SETTLE_STATUS = Object.freeze({ UNSETTLED: 0, PART: 1, SETTLED: 2, OVERDUE: 3 })
export const REIMBURSE_ATTACH_CATEGORIES = Object.freeze(['报账附件', '发票', '账单/对账单', '付款凭证', '其他'])
