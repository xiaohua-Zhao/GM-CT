<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="540px" destroy-on-close append-to-body>
    <el-form label-width="104px">
      <el-form-item v-if="canLink" label="核销应收/应付">
        <el-select
          v-model="form.sourceFlowId"
          clearable
          filterable
          :placeholder="'选择要核销的' + (flowType === 3 ? '应收' : '应付') + '（可选，不选则为独立流水）'"
          style="width:100%"
          @change="onLinkChange"
        >
          <el-option
            v-for="item in linkOptions"
            :key="item.id"
            :label="`${item.flowNo} · ${item.partnerName || ''} · 未结 ${money(item.balance)}`"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item :label="partnerLabel">
        <el-input v-model="form.partnerName" maxlength="80" :placeholder="'填写' + partnerLabel" />
      </el-form-item>
      <el-form-item :label="amountLabel" required>
        <el-input-number v-model="form.amount" :min="0.01" :precision="2" :step="0.01" style="width:100%" />
      </el-form-item>
      <el-form-item label="业务日期">
        <el-date-picker v-model="form.bizDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
      </el-form-item>
      <el-form-item v-if="flowType !== 5" :label="flowType === 3 ? '收款方式' : '付款方式'">
        <el-select v-model="form.payMethod" style="width:100%">
          <el-option v-for="item in payMethods" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="flowType === 3 ? '收款账户' : '付款账户'" required>
        <el-select v-model="form.accountId" filterable placeholder="请选择公共账户" style="width:100%">
          <el-option v-for="bank in banks" :key="bank.id" :label="bankLabel(bank)" :value="bank.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="100" placeholder="选填" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">确认登记</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { getPage } from '../api/crud'
import { getCompanyAccountOptions } from '../api/companyAccounts'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  flowType: { type: Number, default: 3 } // 3 收款 / 4 付款 / 5 费用支出
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const saving = ref(false)
const banks = ref([])
const linkOptions = ref([])
const payMethods = [
  { value: 1, label: '银行转账' },
  { value: 2, label: '现金' },
  { value: 3, label: '微信/支付宝' },
  { value: 4, label: '承兑汇票' },
  { value: 5, label: '其他' }
]
const form = reactive({
  sourceFlowId: null, partnerType: null, partnerId: null, partnerName: '',
  amount: 0, bizDate: today(), payMethod: 1, accountId: null, remark: ''
})

const canLink = computed(() => props.flowType === 3 || props.flowType === 4)
const dialogTitle = computed(() => props.flowType === 3 ? '登记收款' : (props.flowType === 4 ? '登记付款' : '登记费用'))
const partnerLabel = computed(() => props.flowType === 3 ? '客户' : (props.flowType === 4 ? '供应商' : '费用对象'))
const amountLabel = computed(() => props.flowType === 3 ? '收款金额' : (props.flowType === 4 ? '付款金额' : '费用金额'))

function today() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

watch(() => props.modelValue, async open => {
  if (!open) return
  form.sourceFlowId = null
  form.partnerType = props.flowType === 3 ? 1 : (props.flowType === 4 ? 2 : 4)
  form.partnerId = null
  form.partnerName = ''
  form.amount = 0
  form.bizDate = today()
  form.payMethod = 1
  form.accountId = null
  form.remark = ''
  if (!banks.value.length) await loadBanks()
  if (!form.accountId) form.accountId = defaultAccountId()
  if (canLink.value) await loadLinkOptions()
  else linkOptions.value = []
})

// 默认选中启用的默认公共账户，减少手选和选错
function defaultAccountId() {
  const list = banks.value || []
  const hit = list.find(item => Number(item.isDefault) === 1) || list[0]
  return hit ? hit.id : null
}

async function loadBanks() {
  try {
    // 账户下拉统一使用启用的公司内部账户，不再混用客户/供应商账户
    const response = await getCompanyAccountOptions()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载内部账户失败')
    banks.value = response.data?.data || []
  } catch {
    banks.value = []
  }
}

async function loadLinkOptions() {
  try {
    const api = props.flowType === 3 ? '/fin/receivables' : '/fin/payables'
    const response = await getPage(api, { current: 1, size: 200 })
    const records = response.data?.data?.records || []
    linkOptions.value = records.filter(row => Number(row.settleStatus) !== 2)
  } catch {
    linkOptions.value = []
  }
}

function onLinkChange(id) {
  const row = linkOptions.value.find(item => Number(item.id) === Number(id))
  if (!row) {
    form.partnerId = null
    return
  }
  form.partnerType = row.partnerType
  form.partnerId = row.partnerId
  form.partnerName = row.partnerName || ''
  form.amount = Number(row.balance || 0)
}

function bankLabel(bank) {
  return (bank.accountName || '账户') + (bank.accountNo ? ' · ' + String(bank.accountNo).slice(-4) : '') + (Number(bank.isDefault) === 1 ? '（默认）' : '')
}

async function save() {
  if (!(Number(form.amount) > 0)) {
    ElMessage.warning('金额必须大于 0')
    return
  }
  if (!form.partnerName || !form.partnerName.trim()) {
    ElMessage.warning('请填写' + partnerLabel.value)
    return
  }
  if (!form.accountId) {
    ElMessage.warning('请选择公共账户')
    return
  }
  saving.value = true
  try {
    const response = await http.post('/fin/flows/quick-record', {
      flowType: props.flowType,
      partnerType: form.partnerType,
      partnerId: form.partnerId,
      partnerName: form.partnerName.trim(),
      amount: Number(form.amount),
      bizDate: form.bizDate,
      payMethod: form.payMethod,
      accountId: form.accountId || null,
      sourceFlowId: form.sourceFlowId || null,
      remark: form.remark
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '登记失败')
    ElMessage.success(form.sourceFlowId ? '已登记并核销对应单据' : '流水已登记')
    emit('saved')
    visible.value = false
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '登记失败')
  } finally {
    saving.value = false
  }
}

function money(value) {
  return '¥' + Number(value || 0).toFixed(2)
}
</script>
