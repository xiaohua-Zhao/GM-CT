const ORDER_STATUS_TEXT = {
  10: '初始',
  15: '待复议',
  20: '已审核',
  30: '样衣生成中',
  40: '样衣已完成',
  50: '待生产',
  60: '生产中',
  70: '生产完成',
  80: '已关闭',
  85: '暂停',
  90: '部分发货',
  95: '已完成',
  96: '延期'
}

const ORDER_REVIEW_TEXT = {
  0: '未评审',
  1: '可做',
  2: '不可做'
}

/** 订单状态对应的标签配色 */
const ORDER_STATUS_CLASS = {
  10: 'tag-muted',
  15: 'tag-warn',
  20: 'tag-done',
  30: 'tag-pending',
  40: 'tag-pending',
  50: 'tag-pending',
  60: 'tag-active',
  70: 'tag-done',
  80: 'tag-muted',
  85: 'tag-warn',
  90: 'tag-pending',
  95: 'tag-active',
  96: 'tag-rejected'
}

/** 报工流水状态（BizEnums.PieceReportStatus） */
const PIECE_REPORT_STATUS_TEXT = {
  1: '待确认',
  2: '已确认',
  3: '已结算',
  4: '已退回'
}

/** 报工角色（MyReportContext.role） */
const REPORT_ROLE_TEXT = {
  PROD: '生产部负责人',
  LEADER: '组长',
  WORKER: '工人'
}

/** 生产计划状态（BizEnums.ProdPlanStatus） */
const PLAN_STATUS_TEXT = {
  1: '待下达',
  2: '已下达',
  3: '生产中',
  4: '已完工',
  5: '暂停',
  6: '取消',
  7: '已驳回'
}

const PLAN_STATUS_CLASS = {
  1: 'tag-pending',
  2: 'tag-active',
  3: 'tag-active',
  4: 'tag-done',
  5: 'tag-warn',
  6: 'tag-muted',
  7: 'tag-rejected'
}

/** 生产工序阶段（BizEnums.ProcessStage） */
const PROCESS_STAGE_TEXT = {
  1: '裁剪',
  2: '缝制',
  3: '剪线',
  4: '整烫',
  5: '包装',
  6: '质检'
}

/** 设备状态（BizEnums.DeviceStatus） */
const DEVICE_STATUS_TEXT = {
  1: '在用',
  2: '闲置',
  3: '维修',
  4: '借出',
  5: '报废'
}

const DEVICE_STATUS_CLASS = {
  1: 'tag-active',
  2: 'tag-muted',
  3: 'tag-warn',
  4: 'tag-pending',
  5: 'tag-muted'
}

/** 设备保养维修状态（BizEnums.DeviceLogStatus） */
const DEVICE_LOG_STATUS_TEXT = {
  1: '完成',
  2: '处理中',
  3: '作废'
}

/** 设备类型兜底（字典 DEVICE_TYPE） */
const DEVICE_TYPE_TEXT = {
  1: '缝纫机',
  2: '裁剪设备',
  3: '整烫设备',
  4: '锁钉/包缝',
  5: '特种机',
  6: '检测设备',
  7: '其他',
  8: '消防设备'
}

/** 设备维修记录类型兜底（字典 DEVICE_LOG_TYPE），实际优先取 /sys/options */
const DEVICE_LOG_TYPE_TEXT = {
  1: '点检',
  2: '保养',
  3: '维修',
  4: '借调',
  5: '报废'
}

/** 报账单状态（BizEnums.ReimburseStatus） */
const REIMBURSE_STATUS_TEXT = {
  10: '初始',
  20: '审批中',
  25: '已驳回',
  30: '待财务审核',
  40: '审核通过',
  50: '已报销'
}

const REIMBURSE_STATUS_CLASS = {
  10: 'tag-muted',
  20: 'tag-pending',
  25: 'tag-rejected',
  30: 'tag-pending',
  40: 'tag-done',
  50: 'tag-active'
}

/** 报销类型兜底（字典 REIMBURSE_TYPE），实际优先取 /sys/options */
const REIMBURSE_TYPE_TEXT = {
  1: '差旅费',
  2: '业务招待费',
  3: '办公费',
  4: '运输费',
  5: '采购垫付',
  6: '其他'
}

/** 付款方式兜底（字典 PAY_METHOD），实际优先取 /sys/options */
const PAY_METHOD_TEXT = {
  1: '银行转账',
  2: '现金',
  3: '微信/支付宝',
  4: '承兑',
  5: '其他'
}

/** 审批节点状态（BizEnums.ApprovalNodeStatus） */
const APPROVAL_NODE_STATUS_TEXT = {
  0: '待审批',
  1: '已通过',
  2: '已驳回',
  3: '已终止'
}

const APPROVAL_NODE_STATUS_CLASS = {
  0: 'tag-pending',
  1: 'tag-done',
  2: 'tag-rejected',
  3: 'tag-muted'
}

module.exports = {
  ORDER_STATUS_TEXT,
  ORDER_REVIEW_TEXT,
  ORDER_STATUS_CLASS,
  PIECE_REPORT_STATUS_TEXT,
  REPORT_ROLE_TEXT,
  PLAN_STATUS_TEXT,
  PLAN_STATUS_CLASS,
  PROCESS_STAGE_TEXT,
  DEVICE_STATUS_TEXT,
  DEVICE_STATUS_CLASS,
  DEVICE_LOG_STATUS_TEXT,
  DEVICE_TYPE_TEXT,
  DEVICE_LOG_TYPE_TEXT,
  REIMBURSE_STATUS_TEXT,
  REIMBURSE_STATUS_CLASS,
  REIMBURSE_TYPE_TEXT,
  PAY_METHOD_TEXT,
  APPROVAL_NODE_STATUS_TEXT,
  APPROVAL_NODE_STATUS_CLASS
}
