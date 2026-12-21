<template>
  <el-dialog
    :model-value="modelValue"
    :title="title"
    width="620px"
    destroy-on-close
    append-to-body
    @update:model-value="emit('update:modelValue', $event)"
  >
    <p class="form-hint">{{ hint }}</p>
    <div class="picker-toolbar">
      <el-input v-model="keyword" clearable :placeholder="searchPlaceholder" class="picker-search" />
      <el-button link type="primary" :disabled="!filteredOptions.length" @click="selectFiltered">全选</el-button>
      <el-button link type="primary" :disabled="!checkedIds.length" @click="checkedIds = []">清空</el-button>
    </div>
    <el-checkbox-group v-if="filteredOptions.length" v-model="checkedIds" class="option-grid">
      <el-checkbox v-for="item in filteredOptions" :key="item.id" :value="Number(item.id)" class="option-item">
        <span>{{ item.label }}</span>
        <small v-if="item.sub">{{ item.sub }}</small>
      </el-checkbox>
    </el-checkbox-group>
    <el-empty v-else :image-size="60" description="没有匹配的数据" />
    <template #footer>
      <div class="dialog-footer">
        <span class="selected-count">已选 {{ checkedIds.length }} 项</span>
        <el-button @click="emit('update:modelValue', false)">取消</el-button>
        <el-button type="primary" @click="confirm">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  modelValue: Boolean,
  title: { type: String, default: '选择数据' },
  hint: { type: String, default: '' },
  searchPlaceholder: { type: String, default: '输入关键字筛选' },
  options: { type: Array, default: () => [] },
  selected: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:modelValue', 'confirm'])
const keyword = ref('')
const checkedIds = ref([])

// 按名称、编码等展示文案过滤可选项。
const filteredOptions = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  if (!text) return props.options
  return props.options.filter(item =>
    [item.label, item.sub, item.keywords].filter(Boolean).join(' ').toLowerCase().includes(text)
  )
})

watch(() => props.modelValue, visible => {
  if (!visible) return
  keyword.value = ''
  checkedIds.value = (props.selected || []).map(Number).filter(Number.isFinite)
})

// 全选当前筛选结果，不影响已勾选但被筛选隐藏的项。
function selectFiltered() {
  const merged = new Set(checkedIds.value)
  filteredOptions.value.forEach(item => merged.add(Number(item.id)))
  checkedIds.value = [...merged]
}

// 确认选择，把勾选的 ID 数组回传给表单。
function confirm() {
  emit('confirm', [...checkedIds.value])
  emit('update:modelValue', false)
}
</script>

<style scoped>
.picker-toolbar { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.picker-search { flex: 1; }
.option-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; max-height: 48vh; overflow-y: auto; }
.option-item { width: 100%; height: auto; margin: 0; padding: 11px 12px; border: 1px solid #e4e7ed; border-radius: 7px; align-items: flex-start; }
.option-item :deep(.el-checkbox__label) { display: flex; flex-direction: column; gap: 4px; color: #334155; font-size: 13px; }
.option-item small { color: #98a2b3; font-size: 11px; }
.dialog-footer { display: flex; align-items: center; justify-content: flex-end; gap: 8px; }
.selected-count { margin-right: auto; color: #98a2b3; font-size: 12px; }
@media (max-width: 620px) { .option-grid { grid-template-columns: 1fr; } }
</style>
