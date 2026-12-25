const { request } = require('./request')

/** 统一选项缓存：/api/sys/options 返回 { enums: {...}, dicts: {...} }，登录后加载一次即可复用。 */
let cached = null
let pending = null

function loadOptions() {
  if (cached) return Promise.resolve(cached)
  if (!pending) {
    pending = request({ url: '/sys/options' })
      .then(data => {
        cached = data && typeof data === 'object' ? data : { enums: {}, dicts: {} }
        return cached
      })
      .catch(() => ({ enums: {}, dicts: {} }))
      .then(result => {
        pending = null
        return result
      })
  }
  return pending
}

function clearOptionsCache() {
  cached = null
  pending = null
}

function findLabel(list, value) {
  if (!Array.isArray(list) || value === null || value === undefined) return ''
  const hit = list.find(item => String(item.value) === String(value))
  return hit ? hit.label : ''
}

/** 枚举文案：优先取后端枚举注册表，取不到用页面兜底文案，再退化为原值。 */
function enumText(opts, key, value, fallbackMap) {
  const label = findLabel(opts && opts.enums ? opts.enums[key] : null, value)
  if (label) return label
  if (fallbackMap && value !== null && value !== undefined && fallbackMap[value] !== undefined) {
    return fallbackMap[value]
  }
  return value === null || value === undefined || value === '' ? '—' : String(value)
}

/** 字典文案：优先取 t_sys_common 字典，取不到用页面兜底文案。 */
function dictText(opts, key, value, fallbackMap) {
  const label = findLabel(opts && opts.dicts ? opts.dicts[key] : null, value)
  if (label) return label
  if (fallbackMap && value !== null && value !== undefined && fallbackMap[value] !== undefined) {
    return fallbackMap[value]
  }
  return value === null || value === undefined || value === '' ? '—' : String(value)
}

module.exports = { loadOptions, clearOptionsCache, enumText, dictText }
