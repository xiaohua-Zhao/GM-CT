<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="960px" destroy-on-close append-to-body>
    <div v-loading="loading">
      <el-table :data="items" border size="small" empty-text="暂无结算明细">
        <el-table-column prop="seqNo" label="行号" width="60" />
        <el-table-column prop="batchNo" label="缸号/批号" width="100" />
        <el-table-column prop="itemName" label="品名" min-width="120" show-overflow-tooltip />
        <el-table-column prop="styleNo" label="款号" width="120" show-overflow-tooltip />
        <el-table-column prop="colorName" label="颜色" width="90" />
        <el-table-column prop="qty" label="数量" width="80" align="right" />
        <el-table-column prop="unit" label="单位" width="60" />
        <el-table-column label="毛坯重量" width="95" align="right">
          <template #default="{ row }">{{ num(row.grossWeight) }}</template>
        </el-table-column>
        <el-table-column label="单价" width="90" align="right">
          <template #default="{ row }">{{ num(row.price) }}</template>
        </el-table-column>
        <el-table-column label="金额" width="110" align="right">
          <template #default="{ row }">{{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="运费" width="90" align="right">
          <template #default="{ row }">{{ money(row.freightAmount) }}</template>
        </el-table-column>
        <el-table-column label="差异" width="90" align="right">
          <template #default="{ row }">{{ money(row.diffAmount) }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
      </el-table>
      <div class="fin-settle-total">
        明细合计：{{ money(total) }}（{{ items.length }} 行）
      </div>
    </div>
    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  target: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const loading = ref(false)
const items = ref([])
const dialogTitle = computed(() => `结算明细 · ${props.target?.settleNo || ''}`)
const total = computed(() => items.value.reduce((sum, row) => sum + Number(row.amount || 0), 0))

watch(() => props.modelValue, async open => {
  if (!open || !props.target?.id) return
  loading.value = true
  items.value = []
  try {
    const response = await http.get(`/fin/settles/${props.target.id}/items`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询结算明细失败')
    items.value = response.data?.data || []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询结算明细失败')
  } finally {
    loading.value = false
  }
})

function money(value) {
  return '¥' + Number(value || 0).toFixed(2)
}
function num(value) {
  return Number(value || 0)
}
</script>

<style scoped>
.fin-settle-total{margin-top:10px;text-align:right;color:var(--el-text-color-regular);font-size:13px}
</style>
