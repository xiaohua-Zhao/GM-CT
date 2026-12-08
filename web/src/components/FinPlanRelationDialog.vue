<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="980px" destroy-on-close append-to-body>
    <el-alert
      title="一个收付款计划可以关联多条应收/应付，一条应收/应付也可以关联多个计划；分配金额不得超过计划或应收/应付的可用金额。"
      type="info"
      show-icon
      :closable="false"
      style="margin-bottom:12px"
    />
    <div class="relation-toolbar">
      <el-input
        v-model="keyword"
        clearable
        :placeholder="targetType === 'plan' ? '按应收/应付单号、往来对象、来源单号模糊查询' : '按计划单号、来源单号、往来对象模糊查询'"
        style="width:430px"
        @keyup.enter="loadOptions"
      />
      <el-button type="primary" plain :loading="optionLoading" @click="loadOptions">查询</el-button>
      <span class="relation-summary">已关联 {{ rows.length }} 条，分配合计 {{ money(allocatedTotal) }}</span>
    </div>

    <div class="relation-subtitle">已关联</div>
    <el-table v-loading="loading" :data="rows" border size="small" empty-text="暂未建立关联">
      <el-table-column v-if="targetType === 'plan'" prop="flowNo" label="应收/应付单号" width="145" />
      <el-table-column v-else prop="planNo" label="计划单号" width="145" />
      <el-table-column v-if="targetType === 'plan'" prop="partnerName" label="往来对象" min-width="140" />
      <el-table-column v-if="targetType === 'flow'" label="款项类型" width="110">
        <template #default="{ row }">{{ optionText(nodeOptions, row.nodeType) }}</template>
      </el-table-column>
      <el-table-column v-if="targetType === 'flow'" prop="planDate" label="计划日期" width="105" />
      <el-table-column v-if="targetType === 'plan'" prop="bizDate" label="业务日期" width="105" />
      <el-table-column v-if="targetType === 'plan'" prop="sourceNo" label="来源单号" width="145" />
      <el-table-column v-if="targetType === 'flow'" label="计划金额" width="110">
        <template #default="{ row }">{{ money(row.planAmount) }}</template>
      </el-table-column>
      <el-table-column v-if="targetType === 'plan'" label="应收/应付金额" width="125">
        <template #default="{ row }">{{ money(row.flowAmount) }}</template>
      </el-table-column>
      <el-table-column label="分配金额" width="165">
        <template #default="{ row }">
          <el-input-number v-model="row.allocatedAmount" :min="0.01" :precision="2" :step="0.01" controls-position="right" style="width:100%" />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="80" align="center">
        <template #default="{ $index }">
          <el-button link type="danger" @click="removeRow($index)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="relation-subtitle" style="margin-top:16px">可关联数据</div>
    <el-table v-loading="optionLoading" :data="pagedOptions" border size="small" empty-text="没有可关联数据">
      <el-table-column v-if="targetType === 'plan'" prop="flowNo" label="应收/应付单号" width="145" />
      <el-table-column v-else prop="planNo" label="计划单号" width="145" />
      <el-table-column v-if="targetType === 'plan'" label="类型" width="95">
        <template #default="{ row }">{{ optionText(flowTypeOptions, row.flowType) }}</template>
      </el-table-column>
      <el-table-column v-if="targetType === 'flow'" label="款项类型" width="110">
        <template #default="{ row }">{{ optionText(nodeOptions, row.nodeType) }}</template>
      </el-table-column>
      <el-table-column prop="partnerName" label="往来对象" min-width="150" />
      <el-table-column prop="sourceNo" label="来源单号" width="145" />
      <el-table-column v-if="targetType === 'plan'" label="未核销金额" width="120">
        <template #default="{ row }">{{ money(Number(row.amount || 0) - Number(row.settledAmount || 0)) }}</template>
      </el-table-column>
      <el-table-column v-if="targetType === 'flow'" label="计划金额" width="115">
        <template #default="{ row }">{{ money(row.planAmount) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="85" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="addRow(row)">关联</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="optionPage"
      class="relation-pager"
      background
      layout="total, prev, pager, next"
      :page-size="optionPageSize"
      :total="availableOptions.length"
    />

    <template #footer>
      <span class="footer-summary">分配合计 {{ money(allocatedTotal) }} / 可用 {{ money(availableTotal) }}</span>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存关联</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { dictOptions } from '../utils/options'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  targetType: { type: String, default: 'plan' },
  target: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const loading = ref(false)
const saving = ref(false)
const optionLoading = ref(false)
const keyword = ref('')
const rows = ref([])
const options = ref([])
const optionPage = ref(1)
const optionPageSize = 8
const nodeOptions = computed(() => dictOptions('FIN_PLAN_NODE'))
const flowTypeOptions = computed(() => dictOptions('FIN_FLOW_TYPE'))

const dialogTitle = computed(() => props.targetType === 'plan'
  ? `计划关联应收/应付 · ${props.target?.planNo || ''}`
  : `应收/应付关联计划 · ${props.target?.flowNo || ''}`)
const targetId = computed(() => props.target?.id || null)
const relationApi = computed(() => props.targetType === 'plan'
  ? `/fin/plans/${targetId.value}/flow-relations`
  : `/fin/flows/${targetId.value}/plan-relations`)
const optionApi = computed(() => props.targetType === 'plan'
  ? `/fin/plans/${targetId.value}/flow-options`
  : `/fin/flows/${targetId.value}/plan-options`)
const linkedIds = computed(() => new Set(rows.value.map(row => Number(props.targetType === 'plan' ? row.finFlowId : row.finPlanId))))
const availableOptions = computed(() => options.value.filter(row => !linkedIds.value.has(Number(row.id))))
const pagedOptions = computed(() => {
  const start = (optionPage.value - 1) * optionPageSize
  return availableOptions.value.slice(start, start + optionPageSize)
})
const allocatedTotal = computed(() => rows.value.reduce((sum, row) => sum + Number(row.allocatedAmount || 0), 0))
const availableTotal = computed(() => props.targetType === 'plan'
  ? Number(props.target?.planAmount || 0)
  : Math.max(0, Number(props.target?.amount || 0) - Number(props.target?.settledAmount || 0)))

watch(() => [props.modelValue, targetId.value, props.targetType], async ([open]) => {
  if (!open || !targetId.value) return
  keyword.value = ''
  optionPage.value = 1
  await Promise.all([loadRelations(), loadOptions()])
}, { immediate: true })

async function loadRelations() {
  loading.value = true
  try {
    const response = await http.get(relationApi.value)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询关联失败')
    rows.value = (response.data?.data || []).map(row => ({ ...row, allocatedAmount: Number(row.allocatedAmount || 0) }))
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询关联失败')
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  optionLoading.value = true
  optionPage.value = 1
  try {
    const response = await http.get(optionApi.value, { params: { keyword: keyword.value || undefined } })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询可选数据失败')
    options.value = response.data?.data || []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询可选数据失败')
  } finally {
    optionLoading.value = false
  }
}

function addRow(option) {
  const defaultAmount = props.targetType === 'plan'
    ? Math.max(0, Number(option.amount || 0) - Number(option.settledAmount || 0))
    : Number(option.planAmount || 0)
  rows.value.push(props.targetType === 'plan'
    ? { ...option, finFlowId: option.id, flowAmount: option.amount, allocatedAmount: defaultAmount }
    : { ...option, finPlanId: option.id, allocatedAmount: defaultAmount })
}

function removeRow(index) { rows.value.splice(index, 1) }

async function save() {
  if (allocatedTotal.value > availableTotal.value) {
    ElMessage.warning(`分配金额合计不能超过可用金额 ${money(availableTotal.value)}`)
    return
  }
  saving.value = true
  try {
    const payload = rows.value.map(row => props.targetType === 'plan'
      ? { finFlowId: row.finFlowId, allocatedAmount: Number(row.allocatedAmount || 0) }
      : { finPlanId: row.finPlanId, allocatedAmount: Number(row.allocatedAmount || 0) })
    const response = await http.put(relationApi.value, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存关联失败')
    ElMessage.success(rows.value.length ? '关联已保存' : '关联已清空')
    emit('saved')
    visible.value = false
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存关联失败')
  } finally {
    saving.value = false
  }
}

function optionText(optionsValue, value) {
  return (Array.isArray(optionsValue) ? optionsValue : []).find(item => String(item.value) === String(value))?.label || value || '—'
}
function money(value) { return '¥' + Number(value || 0).toFixed(2) }
</script>

<style scoped>
.relation-toolbar{display:flex;align-items:center;gap:10px;margin-bottom:12px;flex-wrap:wrap}.relation-summary{margin-left:auto;color:#52657c;font-size:13px}.relation-subtitle{margin:0 0 8px;font-weight:700;color:#1f3a5f}.relation-pager{margin-top:12px;justify-content:flex-end}.footer-summary{margin-right:auto;color:#52657c;font-size:13px}
</style>