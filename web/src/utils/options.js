import { reactive } from 'vue'
import { getAllOptions } from '../api/options'

// 全局选项缓存：业务状态来自后端枚举，业务选项来自公共信息管理字典。
const state = reactive({
  enums: {},
  dicts: {},
  loaded: false,
  loading: null
})

// 登录后加载一次，失败时允许后续重试。
export function loadOptions(force = false) {
  if (state.loaded && !force) return Promise.resolve(state)
  if (state.loading) return state.loading
  state.loading = getAllOptions()
    .then(response => {
      const data = response.data?.data || {}
      state.enums = data.enums || {}
      state.dicts = data.dicts || {}
      state.loaded = true
      return state
    })
    .catch(() => state)
    .finally(() => { state.loading = null })
  return state.loading
}

// 读取业务状态枚举选项，未加载时返回空数组。
export function enumOptions(key) {
  return (key && state.enums[key]) || []
}

// 读取公共信息字典选项，未加载时返回空数组。
export function dictOptions(dictType) {
  return (dictType && state.dicts[dictType]) || []
}

// 列出公共信息中已存在的字典类型，供「公共信息」维护时下拉选择、也可直接输入新类型。
export function dictTypeOptions() {
  const types = Object.keys(state.dicts || {})
  return types.sort().map(type => ({ value: type, label: type }))
}

// 解析配置项的下拉来源：
// options 为 'ENUM:XXX' 取业务状态枚举，'DICT:XXX' 取公共信息字典，
// 'DICT_TYPES' 取已存在的字典类型清单，数组视为旧写法兼容。
export function resolveOptions(item) {
  if (!item) return []
  const source = item.options
  if (Array.isArray(source)) return source
  if (typeof source === 'string') {
    if (source === 'DICT_TYPES') return dictTypeOptions()
    if (source.startsWith('ENUM:')) return enumOptions(source.slice(5))
    if (source.startsWith('DICT:')) return dictOptions(source.slice(5))
  }
  if (item.enumKey) return enumOptions(item.enumKey)
  if (item.optionsDict) return dictOptions(item.optionsDict)
  return []
}

// 按来源解析某个值的显示文案。
export function optionLabel(item, value) {
  const option = resolveOptions(item).find(entry => entry.value === value)
  return option ? option.label : ''
}

export const optionsState = state
