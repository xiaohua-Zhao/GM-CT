<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="760px" destroy-on-close append-to-body>
    <el-form label-width="100px">
      <el-form-item :label="sourceLabel" required>
        <el-input
          :model-value="sourceDisplay"
          readonly
          class="source-trigger"
          :placeholder="'点击选择' + sourceLabel"
          @click="openPicker"
        >
          <template #append>
            <el-button @click="openPicker">选择{{ sourceLabel }}</el-button>
          </template>
        </el-input>
      </el-form-item>
      <el-form-item :label="partnerLabel">
        <el-input v-model="form.partnerName" disabled :placeholder="'选择' + sourceLabel + '后自动带出'" />
      </el-form-item>
      <el-form-item label="联系人">
        <el-input v-model="form.contactName" maxlength="30" placeholder="默认取客户/供应商档案联系人" />
      </el-form-item>
      <el-form-item label="联系方式">
        <el-input v-model="form.contactPhone" maxlength="20" placeholder="默认取客户/供应商档案电话" />
      </el-form-item>
      <el-form-item label="银行账户">
        <el-select
          v-model="form.bankId"
          clearable
          filterable
          :placeholder="bankOptions.length ? '默认取客户/供应商默认银行账户' : '档案未维护银行账户'"
          style="width:100%"
        >
          <el-option
            v-for="bank in bankOptions"
            :key="bank.id"
            :label="bankLabel(bank)"
            :value="bank.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="categoryLabel">
        <el-select v-model="form.flowCategory" style="width:100%">
          <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="款项类型">
        <el-select v-model="form.nodeType" clearable placeholder="选填，如定金/进度款/尾款" style="width:100%">
          <el-option v-for="item in nodeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="未税金额" required>
        <el-input-number v-model="form.amount" :min="0.01" :precision="2" :step="100" style="width:100%" />
      </el-form-item>
      <el-form-item label="税率">
        <el-select v-model="form.taxRate" style="width:100%">
          <el-option v-for="item in taxRateOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="业务日期">
        <el-date-picker
          v-model="form.bizDate"
          type="date"
          value-format="YYYY-MM-DD"
          style="width:100%"
          @change="onBizDateChange"
        />
      </el-form-item>
      <el-form-item label="到期日期">
        <el-date-picker v-model="form.dueDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
      </el-form-item>
      <el-form-item label="关联结算单">
        <el-select
          v-model="form.finSettleId"
          clearable
          filterable
          :disabled="!form.sourceId"
          :placeholder="settleOptions.length ? '选填，可关联同一往来对象名下已有结算单' : '该往来对象暂无未作废的结算单'"
          style="width:100%"
        >
          <el-option
            v-for="item in settleOptions"
            :key="item.id"
            :label="settleLabel(item)"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="收付款计划">
        <div class="plan-box">
          <el-table
            v-if="planOptions.length"
            :data="planOptions"
            row-key="id"
            size="small"
            border
            max-height="190"
            @selection-change="onPlanSelectionChange"
          >
            <el-table-column type="selection" width="42" />
            <el-table-column prop="planNo" label="计划单号" width="140" />
            <el-table-column label="款项类型" width="110">
              <template #default="{ row }">{{ nodeTypeLabel(row.nodeType) }}</template>
            </el-table-column>
            <el-table-column prop="planDate" label="计划日期" width="100" />
            <el-table-column label="计划金额" width="100" align="right">
              <template #default="{ row }">¥{{ money(row.planAmount) }}</template>
            </el-table-column>
            <el-table-column label="本次分配" width="135">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.allocatedAmount"
                  :min="0.01"
                  :precision="2"
                  :step="100"
                  :disabled="!selectedPlanIds.includes(row.id)"
                  size="small"
                  controls-position="right"
                  style="width:112px"
                />
              </template>
            </el-table-column>
          </el-table>
          <span v-else class="plan-empty">
            {{ form.sourceId ? '该' + sourceLabel + '暂无' + (isReceivable ? '收' : '付') + '款计划，可先到“收付款计划”维护' : '选择' + sourceLabel + '后可勾选其名下收付款计划并填分配金额（可选）' }}
          </span>
        </div>
      </el-form-item>
      <el-form-item label="描述">
        <el-input v-model="form.description" type="textarea" :rows="2" maxlength="200" placeholder="选填，如：首付款、月底结清尾款" />
      </el-form-item>
    </el-form>
    <div class="fin-after-tip">
      价税合计：¥{{ money(taxTotal) }}（未税 ¥{{ money(form.amount) }} + 税额 ¥{{ money(taxAmount) }}）
      <span v-if="creditDays"> · 账期 {{ creditDays }} 天</span>
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" :disabled="partnerLoading" @click="save">确认新增</el-button>
    </template>
  </el-dialog>
  <FinSourcePickerDialog
    v-model="pickerVisible"
    :flow-type="flowType"
    :selected-id="selectedSource ? selectedSource.id : null"
    @select="onSourcePicked"
  />
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { dictOptions } from '../utils/options'
import FinSourcePickerDialog from './FinSourcePickerDialog.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  flowType: { type: Number, default: 1 } // 1 应收 / 2 应付
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const saving = ref(false)
const partnerLoading = ref(false)
const pickerVisible = ref(false)
const selectedSource = ref(null)
const bankOptions = ref([])
const settleOptions = ref([])
const planOptions = ref([])
const selectedPlanIds = ref([])
const creditDays = ref(30)

const receivableCategories = [
  { value: 1, label: '货款' },
  { value: 2, label: '加工费' },
  { value: 3, label: '其他收入' }
]
const payableCategories = [
  { value: 1, label: '面料' },
  { value: 2, label: '辅料' },
  { value: 3, label: '委外加工' },
  { value: 4, label: '工资' },
  { value: 5, label: '费用' },
  { value: 6, label: '其他' }
]
// 款项类型兜底（与公共字典 FIN_PLAN_NODE 一致），字典加载后以字典为准
const fallbackNodeTypes = [
  { value: 1, label: '定金/预付' },
  { value: 2, label: '进度款/到货款' },
  { value: 3, label: '尾款' },
  { value: 4, label: '补款' },
  { value: 5, label: '质保金' },
  { value: 6, label: '检查/服务费' },
  { value: 7, label: '首款' },
  { value: 8, label: '中间款' },
  { value: 9, label: '物料费用' }
]
const baseTaxRates = [0, 0.01, 0.03, 0.06, 0.07, 0.09, 0.13]
const settleStatusTexts = { 1: '待确认', 2: '已确认', 3: '部分收付', 4: '已结清' }

const form = reactive({
  sourceId: null, partnerName: '', contactName: '', contactPhone: '', bankId: null,
  flowCategory: 1, nodeType: null, amount: 0, taxRate: 0,
  bizDate: today(), dueDate: addDays(today(), 30),
  finSettleId: null, description: ''
})

const isReceivable = computed(() => props.flowType === 1)
const dialogTitle = computed(() => isReceivable.value ? '新增应收' : '新增应付')
const sourceLabel = computed(() => isReceivable.value ? '关联订单' : '关联采购单')
const sourceShortLabel = computed(() => isReceivable.value ? '订单' : '采购单')
const partnerLabel = computed(() => isReceivable.value ? '客户' : '供应商')
const categoryLabel = computed(() => isReceivable.value ? '应收类别' : '应付类别')
const categoryOptions = computed(() => isReceivable.value ? receivableCategories : payableCategories)
const nodeTypeOptions = computed(() => {
  const dict = dictOptions('FIN_PLAN_NODE')
  return dict.length ? dict : fallbackNodeTypes
})
const taxRateOptions = computed(() => {
  const rates = [...baseTaxRates]
  const current = Number(form.taxRate || 0)
  if (!rates.includes(current)) rates.push(current)
  rates.sort((a, b) => a - b)
  return rates.map(v => ({ value: v, label: v === 0 ? '0%（不开票/免税）' : (v * 100) + '%' }))
})
const taxAmount = computed(() => Number((Number(form.amount || 0) * Number(form.taxRate || 0)).toFixed(2)))
const taxTotal = computed(() => Number((Number(form.amount || 0) + taxAmount.value).toFixed(2)))

function today() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}
function addDays(dateStr, days) {
  const [y, m, d] = String(dateStr || today()).split('-').map(Number)
  const date = new Date(y, (m || 1) - 1, (d || 1) + Number(days || 0))
  const mm = String(date.getMonth() + 1).padStart(2, '0')
  const dd = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${mm}-${dd}`
}
function onBizDateChange(value) {
  if (value) form.dueDate = addDays(value, creditDays.value || 30)
}
function nodeTypeLabel(value) {
  if (value === null || value === undefined || value === '') return '—'
  return nodeTypeOptions.value.find(item => Number(item.value) === Number(value))?.label || '—'
}
function settleLabel(item) {
  const status = settleStatusTexts[Number(item.status)] || '—'
  return [item.settleNo, item.settleDate, '¥' + money(item.settleAmount), status].filter(Boolean).join(' · ')
}
const sourceDisplay = computed(() => {
  if (!selectedSource.value) return ''
  const row = selectedSource.value
  const partner = form.partnerName || row.partnerName || ''
  const count = Number(row.ledgerCount || 0)
  return [row.sourceNo, partner, count > 0 ? `已有 ${count} 笔${isReceivable.value ? '应收' : '应付'}` : '']
    .filter(Boolean).join(' · ')
})

function openPicker() {
  pickerVisible.value = true
}

async function onSourcePicked(row) {
  selectedSource.value = row
  form.sourceId = row.id
  await applySource(row)
}

function bankLabel(bank) {
  const tail = bank.accountNo ? ' · ' + String(bank.accountNo).slice(-4) : ''
  return (bank.bankName || bank.accountName || '账户') + tail + (Number(bank.isDefault) === 1 ? '（默认）' : '')
}

function onPlanSelectionChange(rows) {
  selectedPlanIds.value = rows.map(row => row.id)
}

// 关联单据名下可选的收付款计划（应收取收款计划、应付取付款计划）
async function loadPlans(sourceId) {
  planOptions.value = []
  selectedPlanIds.value = []
  if (!sourceId) return
  try {
    const url = isReceivable.value ? `/fin/plans/by-order/${sourceId}` : `/fin/plans/by-purchase/${sourceId}`
    const response = await http.get(url)
    const direction = isReceivable.value ? 1 : 2
    planOptions.value = (response.data?.data || [])
      .filter(plan => Number(plan.direction) === direction)
      .map(plan => ({ ...plan, allocatedAmount: Number(plan.planAmount || 0) }))
  } catch {
    planOptions.value = []
  }
}

// 同一往来对象名下未作废的结算单
async function loadSettlements(partnerId) {
  settleOptions.value = []
  if (!partnerId) return
  try {
    const response = await http.get('/fin/ledger-settlements', {
      params: { type: props.flowType, partnerId }
    })
    settleOptions.value = response.data?.data || []
  } catch {
    settleOptions.value = []
  }
}

// 选定订单/采购单后，带出往来对象、类别、金额、税率、账期、联系人、默认银行账户、收付款计划与结算单
async function applySource(source) {
  form.partnerName = source.partnerName || ''
  form.contactName = ''
  form.contactPhone = ''
  form.bankId = null
  form.finSettleId = null
  bankOptions.value = []
  settleOptions.value = []
  planOptions.value = []
  selectedPlanIds.value = []
  creditDays.value = 30
  if (!source) return
  partnerLoading.value = true
  try {
    let partnerId = null
    if (isReceivable.value) {
      form.flowCategory = Number(source.bizType) === 2 ? 2 : 1
      form.amount = Number(source.amount || 0)
      form.taxRate = Number(source.taxRate || 0)
      partnerId = source.partnerId
    } else {
      form.flowCategory = payableCategory(source.bizType)
      form.amount = Number(source.amount || 0)
      form.taxRate = Number(source.taxRate || 0)
      partnerId = source.partnerId
    }
    if (!partnerId) {
      ElMessage.warning((isReceivable.value ? '订单' : '采购单') + '未关联往来档案')
      return
    }
    const partnerApi = isReceivable.value ? '/sys/units/' : '/sys/suppliers/'
    const [partnerRes, bankRes] = await Promise.all([
      http.get(partnerApi + partnerId),
      http.get(partnerApi + partnerId + '/bank-accounts')
    ])
    const partner = partnerRes.data?.data || {}
    const banks = (bankRes.data?.data || []).filter(b => Number(b.status ?? 1) === 1)
    form.partnerName = isReceivable.value ? (partner.unitName || '') : (partner.supName || '')
    form.contactName = partner.contact || ''
    form.contactPhone = partner.phone || ''
    creditDays.value = Number(partner.creditDays || 0) > 0 ? Number(partner.creditDays) : 30
    bankOptions.value = banks
    const defaultBank = banks.find(b => Number(b.isDefault) === 1) || banks[0]
    form.bankId = defaultBank ? defaultBank.id : null
    form.dueDate = addDays(form.bizDate, creditDays.value)
    await Promise.all([loadPlans(source.id), loadSettlements(partnerId)])
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '带出客户档案失败')
  } finally {
    partnerLoading.value = false
  }
}
function payableCategory(poType) {
  const t = Number(poType)
  if (t === 1) return 1
  if (t === 2 || t === 3) return 2
  if (t === 4) return 3
  return 6
}

watch(() => props.modelValue, async open => {
  if (!open) return
  selectedSource.value = null
  form.sourceId = null
  form.partnerName = ''
  form.contactName = ''
  form.contactPhone = ''
  form.bankId = null
  form.flowCategory = isReceivable.value ? 1 : 6
  form.nodeType = null
  form.amount = 0
  form.taxRate = 0
  form.bizDate = today()
  form.dueDate = addDays(form.bizDate, 30)
  form.finSettleId = null
  form.description = ''
  bankOptions.value = []
  settleOptions.value = []
  planOptions.value = []
  selectedPlanIds.value = []
  creditDays.value = 30
})

async function save() {
  if (!form.sourceId) {
    ElMessage.warning('请选择' + sourceLabel.value)
    return
  }
  if (!(Number(form.amount) > 0)) {
    ElMessage.warning('未税金额必须大于 0')
    return
  }
  const selectedPlans = planOptions.value.filter(plan => selectedPlanIds.value.includes(plan.id))
  const invalidPlan = selectedPlans.find(plan => !(Number(plan.allocatedAmount) > 0))
  if (invalidPlan) {
    ElMessage.warning(`计划「${invalidPlan.planNo}」的本次分配金额必须大于 0`)
    return
  }
  const bank = bankOptions.value.find(b => Number(b.id) === Number(form.bankId))
  saving.value = true
  try {
    const api = isReceivable.value ? '/fin/receivables' : '/fin/payables'
    const response = await http.post(api, {
      sourceId: form.sourceId,
      flowCategory: form.flowCategory,
      nodeType: form.nodeType || null,
      amount: Number(form.amount),
      taxRate: Number(form.taxRate || 0),
      bizDate: form.bizDate,
      dueDate: form.dueDate || null,
      contactName: form.contactName || '',
      contactPhone: form.contactPhone || '',
      bankName: bank ? (bank.bankName || '') : '',
      bankAccount: bank ? (bank.accountNo || '') : '',
      description: form.description || '',
      finSettleId: form.finSettleId || null,
      planAllocations: selectedPlans.map(plan => ({
        finPlanId: plan.id,
        allocatedAmount: Number(plan.allocatedAmount)
      }))
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '新增失败')
    ElMessage.success(isReceivable.value ? '应收已新增' : '应付已新增')
    emit('saved')
    visible.value = false
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '新增失败')
  } finally {
    saving.value = false
  }
}

function money(value) {
  return Number(value || 0).toFixed(2)
}
</script>

<style scoped>
.fin-after-tip{margin:0 0 4px 100px;color:#52657c;font-size:13px}
.source-trigger :deep(.el-input__wrapper){cursor:pointer}
.source-trigger :deep(.el-input__inner){cursor:pointer}
.plan-box{width:100%}
.plan-empty{display:block;color:#909399;font-size:12px;line-height:22px}
</style>
