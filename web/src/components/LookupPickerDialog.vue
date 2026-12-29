<template>
  <el-dialog :model-value="modelValue" :title="title" width="920px" destroy-on-close @update:model-value="emit('update:modelValue', $event)">
    <div class="lookup-toolbar">
      <template v-for="filter in filters" :key="filter.prop">
        <el-select v-if="filter.type === 'select'" v-model="filterValues[filter.prop]" clearable filterable
                   :placeholder="filter.placeholder || ('请选择' + filter.label)" style="width:200px">
          <el-option v-for="option in filter.options || []" :key="option.value" :label="option.label" :value="option.value" />
        </el-select>
        <el-input v-else v-model="filterValues[filter.prop]" clearable
                  :placeholder="filter.placeholder || (filter.label + '模糊查询')" style="width:220px"
                  @keyup.enter="applySearch" />
      </template>
      <el-button type="primary" @click="applySearch">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
      <span class="lookup-tip">{{ filteredRows.length }} 条匹配</span>
      <el-button class="show-all-btn" link type="primary" @click="toggleShowAll">
        {{ showAll ? '分页显示' : '显示全部数据' }}
      </el-button>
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
    <el-pagination v-if="!showAll" v-model:current-page="currentPage" v-model:page-size="pageSize" class="lookup-pager"
                   background layout="total, sizes, prev, pager, next" :page-sizes="[10, 20, 50, 100]" :total="filteredRows.length" />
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
const appliedFilters = reactive({})
const currentPage = ref(1)
const pageSize = ref(10)
const showAll = ref(false)
const currentRow = ref(null)

const filteredRows = computed(() => {
  const filters = props.filters.filter(item => String(appliedFilters[item.prop] ?? '').trim())
  if (!filters.length) return props.rows
  return props.rows.filter(row => filters.every(filter => {
    const rawValue = appliedFilters[filter.prop]
    const rowValue = filter.accessor ? filter.accessor(row) : row[filter.prop] ?? ''
    if (filter.type === 'select') return String(rawValue) === String(rowValue)
    const expected = String(rawValue).trim().toLowerCase()
    return String(rowValue).toLowerCase().includes(expected)
  }))
})
const pagedRows = computed(() => {
  if (showAll.value) return filteredRows.value
  const start = (currentPage.value - 1) * pageSize.value
  return filteredRows.value.slice(start, start + pageSize.value)
})
function clearFilters(target) {
  props.filters.forEach(filter => { target[filter.prop] = '' })
}
function resetFilterState() {
  clearFilters(filterValues)
  clearFilters(appliedFilters)
  currentPage.value = 1
}
// 点击查询或回车时，把输入框里的条件应用到列表。
function applySearch() {
  props.filters.forEach(filter => { appliedFilters[filter.prop] = filterValues[filter.prop] ?? '' })
  currentPage.value = 1
}
// 重置输入条件并恢复显示全部匹配数据。
function resetSearch() {
  resetFilterState()
  showAll.value = false
}
// 在分页显示与一次展示全部匹配数据之间切换。
function toggleShowAll() {
  showAll.value = !showAll.value
  if (!showAll.value) currentPage.value = 1
}
function confirmRow(row = currentRow.value) {
  if (!row) return
  emit('confirm', row)
  emit('update:modelValue', false)
}
watch(() => props.modelValue, visible => {
  if (!visible) return
  resetSearch()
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
.show-all-btn{margin-left:auto}
.lookup-pager{margin-top:14px;justify-content:flex-end}
</style>
