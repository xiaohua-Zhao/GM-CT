<template>
  <el-tag :type="tagType" effect="light" :size="size">{{ label }}</el-tag>
</template>

<script setup>
import { computed } from 'vue'
import { enumOptions } from '../utils/options'
import { FLOWS, tagTypeOf } from '../config/flowRules'

// 统一状态标签：文案取自后端枚举，颜色取自 flowRules 的 tag 表。
// 页面不再维护 statusType() 映射，换状态色只改 config/flowRules.js。
const props = defineProps({
  flow: { type: String, required: true },
  value: { type: [String, Number], default: null },
  size: { type: String, default: 'default' }
})

const enumKey = computed(() => FLOWS[props.flow]?.enumKey)
const label = computed(() => {
  const hit = enumOptions(enumKey.value).find(item => String(item.value) === String(props.value))
  return hit ? hit.label : '—'
})
const tagType = computed(() => tagTypeOf(props.flow, props.value))
</script>
