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

module.exports = { ORDER_STATUS_TEXT, ORDER_REVIEW_TEXT }