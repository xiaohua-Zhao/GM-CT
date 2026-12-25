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

module.exports = { ORDER_STATUS_TEXT, ORDER_REVIEW_TEXT, PIECE_REPORT_STATUS_TEXT, REPORT_ROLE_TEXT }