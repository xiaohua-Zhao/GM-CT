<template>
  <el-dialog :model-value="modelValue" :title="title" width="920px" destroy-on-close @update:model-value="emit('update:modelValue', $event)">
    <div class="lookup-toolbar">
      <el-input v-for="filter in filters" :key="filter.prop" v-model="filterValues[filter.prop]"
                clearable :placeholder="filter.placeholder || (filter.label + '模糊查询')" style="width:220px" />
      <span class="lookup-tip">{{ filteredRows.length }} 条匹配</span>
    </div>
    <el-table :data="pagedRows" border height="380" highlight-current-row :row-key="rowKey"
              @current-change="currentRow = $event" @row-dblclick="confirmRow">
      <el-table-column v-for="column in columns" :key="column.prop" :label="column.label"
                       :width="column.width" :min-width="column.minWidth" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="column.render">{{ column.render(row) }}</span>
          <span v-else>{{ row[column.prop] ?? '—' }}</span>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="currentPage" v-model:page-size="pageSize" class="lookup-pager"
                   background layout="total, prev, pager, next" :total="filteredRows.length" />
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :disabled="!currentRow" @click="confirmRow()">确定选择</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '选择数据' },
  rows: { type: Array, default: () => [] },
  columns: { type: Array, default: () => [] },
  filters: { type: Array, default: () => [] },
  rowKey: { type: String, default: 'id' },
  selectedKey: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:modelValue', 'confirm'])
const filterValues = reactive({})
const currentPage = ref(1)
const pageSize = ref(10)
const currentRow = ref(null)

const filteredRows = computed(() => {
  const filters = props.filters.filter(item => String(filterValues[item.prop] || '').trim())
  if (!filters.length) return props.rows
  return props.rows.filter(row => filters.every(filter => {
    const expected = String(filterValues[filter.prop] || '').trim().toLowerCase()
    const actual = String(filter.accessor ? filter.accessor(row) : row[filter.prop] || '').toLowerCase()
    return actual.includes(expected)
  }))
})
const pagedRows = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredRows.value.slice(start, start + pageSize.value)
})
function resetFilters() {
  props.filters.forEach(filter => { filterValues[filter.prop] = '' })
  currentPage.value = 1
}
function confirmRow(row = currentRow.value) {
  if (!row) return
  emit('confirm', row)
  emit('update:modelValue', false)
}
watch(() => props.modelValue, visible => {
  if (!visible) return
  resetFilters()
  currentRow.value = props.rows.find(row => String(row[props.rowKey]) === String(props.selectedKey)) || null
})
watch(filteredRows, () => {
  currentPage.value = 1
  if (currentRow.value && !filteredRows.value.includes(currentRow.value)) currentRow.value = null
})
</script>

<style scoped>
.lookup-toolbar{display:flex;gap:10px;align-items:center;flex-wrap:wrap;margin-bottom:12px}
.lookup-tip{font-size:12px;color:#909399}
.lookup-pager{margin-top:14px;justify-content:flex-end}
</style>
