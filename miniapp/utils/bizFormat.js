const { enumText, dictText } = require('./options')

function isEmpty(value) {
  return value === null || value === undefined || value === ''
}

function moneyText(value) {
  const num = Number(value)
  if (!Number.isFinite(num)) return String(value)
  return `¥${num.toFixed(2)}`
}

// 按字段配置格式化单个值；缺失统一显示为 —
function formatField(row, field, opts) {
  const raw = row ? row[field.p] : null
  if (isEmpty(raw)) return '—'
  switch (field.t) {
    case 'm':
      return moneyText(raw)
    case 'e':
      return enumText(opts, field.k, raw)
    case 'd':
      return dictText(opts, field.k, raw)
    case 'yn':
      return String(raw) === '1' ? '是' : (String(raw) === '0' ? '否' : String(raw))
    case 'dt':
      return String(raw).replace('T', ' ').slice(0, 16)
    default:
      return String(raw)
  }
}

// 状态文案：支持枚举(e)、字典(d)、自定义映射(map)、本身是文案的字段(text)
function resolveStatus(row, mod, opts) {
  const cfg = mod && mod.status
  if (!cfg || !row) return null
  const raw = row[cfg.field]
  if (isEmpty(raw)) return null
  let text = ''
  if (cfg.map) text = cfg.map[String(raw)] || String(raw)
  else if (cfg.type === 'e') text = enumText(opts, cfg.key, raw)
  else if (cfg.type === 'd') text = dictText(opts, cfg.key, raw)
  else text = String(raw)
  text = String(text || '').trim()
  if (!text || text === '—') return null
  return { text, cls: toneOf(text) }
}

// 按文案关键字给出标签配色（后端枚举文案一般为中文）
function toneOf(text) {
  if (/驳回|作废|取消|不合格|异常|逾期|停用|冻结|无效|失败|未通过|报废|超期/.test(text)) return 'tag-rejected'
  if (/完成|合格|通过|已收|已付|结清|已发放|已签收|启用|正常|已入库|已出库|已接单|已交付|已回货/.test(text)) return 'tag-active'
  if (/待|审核中|进行中|生产中|部分|审批|草稿|处理中|加工中|草稿|未开始/.test(text)) return 'tag-pending'
  return 'tag-done'
}

function buildCard(row, mod, opts) {
  const idField = mod.idField || 'id'
  const id = row ? row[idField] : null
  const titleRaw = row ? row[mod.titleProp] : null
  const subtitle = (mod.subtitleFields || [])
    .map(field => formatField(row, field, opts))
    .filter(value => value && value !== '—')
    .join(' · ')
  const status = resolveStatus(row, mod, opts)
  const cells = (mod.fields || [])
    .slice(0, mod.cardFieldLimit || 4)
    .map(field => ({ label: field.l, value: formatField(row, field, opts) }))
    .filter(cell => cell.value !== '—')
  return {
    id,
    title: isEmpty(titleRaw) ? `#${id || ''}` : String(titleRaw),
    subtitle,
    statusText: status ? status.text : '',
    statusClass: status ? status.cls : '',
    cells,
    row
  }
}

function buildDetailRows(row, mod, opts) {
  const fields = (mod && mod.detailFields) || (mod && mod.fields) || []
  return fields
    .map(field => ({ label: field.l, value: formatField(row, field, opts) }))
    .filter(item => item.value !== '—')
}

module.exports = { formatField, resolveStatus, buildCard, buildDetailRows, moneyText, toneOf }
