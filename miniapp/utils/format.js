/** 日期与数字格式化工具（小程序端只做展示与预估，最终金额以服务端为准）。 */

function pad2(value) {
  return value < 10 ? `0${value}` : `${value}`
}

function formatDate(date) {
  return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())}`
}

/** 今天 yyyy-MM-dd */
function todayStr() {
  return formatDate(new Date())
}

/** 当前月份 yyyy-MM */
function currentMonthStr() {
  const now = new Date()
  return `${now.getFullYear()}-${pad2(now.getMonth() + 1)}`
}

/** 相对当月偏移 offset 个月的起止日期，如 monthRange(-1) 为上个月 */
function monthRange(offset = 0) {
  const now = new Date()
  const first = new Date(now.getFullYear(), now.getMonth() + offset, 1)
  const last = new Date(now.getFullYear(), now.getMonth() + offset + 1, 0)
  return {
    from: formatDate(first),
    to: formatDate(last),
    month: `${first.getFullYear()}-${pad2(first.getMonth() + 1)}`
  }
}

/** 指定月份 yyyy-MM 的起止日期 */
function monthRangeOf(monthStr) {
  const parts = String(monthStr || '').split('-')
  const year = Number(parts[0])
  const month = Number(parts[1])
  if (!year || !month) return monthRange(0)
  const last = new Date(year, month, 0)
  return { from: `${year}-${pad2(month)}-01`, to: formatDate(last) }
}

/** 指定月份偏移 offset 个月后的 yyyy-MM */
function shiftMonth(monthStr, offset) {
  const parts = String(monthStr || '').split('-')
  const base = new Date(Number(parts[0]) || new Date().getFullYear(), (Number(parts[1]) || 1) - 1 + offset, 1)
  return `${base.getFullYear()}-${pad2(base.getMonth() + 1)}`
}

/** 金额两位小数 */
function money(value) {
  const num = Number(value)
  return Number.isFinite(num) ? num.toFixed(2) : '0.00'
}

/** 数量展示：去掉无意义的尾零 */
function plain(value) {
  const num = Number(value)
  if (!Number.isFinite(num)) return '0'
  return String(Math.round(num * 1000) / 1000)
}

module.exports = {
  todayStr,
  currentMonthStr,
  monthRange,
  monthRangeOf,
  shiftMonth,
  money,
  plain
}
