<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="520px" destroy-on-close append-to-body>
    <el-alert
      v-if="target"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom:12px"
      :title="`${target.partnerName || '—'} · ${target.flowNo || ''} · 未结余额 ${money(balance)}`"
    />
    <el-form label-width="96px">
      <el-form-item :label="mode === 'receipt' ? '本次收款金额' : '本次付款金额'" required>
        <el-input-number v-model="form.amount" :min="0.01" :precision="2" :step="0.01" style="width:100%" />
      </el-form-item>
      <el-form-item :label="mode === 'receipt' ? '收款日期' : '付款日期'">
        <el-date-picker v-model="form.bizDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
      </el-form-item>
      <el-form-item :label="mode === 'receipt' ? '收款方式' : '付款方式'">
        <el-select v-model="form.payMethod" style="width:100%">
          <el-option v-for="item in payMethods" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="mode === 'receipt' ? '收款账户' : '付款账户'" required>
        <el-select v-model="form.accountId" filterable placeholder="请选择公共账户" style="width:100%">
          <el-option v-for="bank in banks" :key="bank.id" :label="bankLabel(bank)" :value="bank.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="100" placeholder="选填，如：微信转账、客户月底付尾款" />
      </el-form-item>
    </el-form>
    <div v-if="target" class="fin-after-tip">
      {{ mode === 'receipt' ? '收款' : '付款' }}后未结余额：{{ money(Math.max(0, afterBalance)) }}
      <span v-if="afterBalance < 0" class="fin-after-warn">（超出 {{ money(-afterBalance) }}，超出部分记为{{ mode === 'receipt' ? '预收款' : '预付款' }}）</span>
      <span v-else-if="afterBalance === 0">（本笔结清）</span>
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">确认{{ mode === 'receipt' ? '收款' : '付款' }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { getCompanyAccountOptions } from '../api/companyAccounts'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  mode: { type: String, default: 'receipt' }, // receipt 收款 / payment 付款
  target: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const saving = ref(false)
const banks = ref([])
const payMethods = [
  { value: 1, label: '银行转账' },
  { value: 2, label: '现金' },
  { value: 3, label: '微信/支付宝' },
  { value: 4, label: '承兑汇票' },
  { value: 5, label: '其他' }
]
const form = reactive({ amount: 0, bizDate: today(), payMethod: 1, accountId: null, remark: '' })

const dialogTitle = computed(() => props.mode === 'receipt' ? '登记收款' : '登记付款')
const balance = computed(() => Math.max(0, Number(props.target?.balance ?? 0)))
const afterBalance = computed(() => Number((balance.value - Number(form.amount || 0)).toFixed(2)))

function today() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

watch(() => props.modelValue, async open => {
  if (!open) return
  form.amount = balance.value
  form.bizDate = today()
  form.payMethod = 1
  form.accountId = null
  form.remark = ''
  if (!banks.value.length) await loadBanks()
  if (!form.accountId) form.accountId = defaultAccountId()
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

function bankLabel(bank) {
  return (bank.accountName || '账户') + (bank.accountNo ? ' · ' + String(bank.accountNo).slice(-4) : '') + (Number(bank.isDefault) === 1 ? '（默认）' : '')
}

async function save() {
  if (!props.target?.id) return
  if (!(Number(form.amount) > 0)) {
    ElMessage.warning('请输入大于 0 的金额')
    return
  }
  if (!form.accountId) {
    ElMessage.warning('请选择公共账户')
    return
  }
  saving.value = true
  try {
    const url = props.mode === 'receipt'
      ? `/fin/receivables/${props.target.id}/receipt`
      : `/fin/payables/${props.target.id}/payment`
    const response = await http.post(url, {
      amount: Number(form.amount),
      bizDate: form.bizDate,
      payMethod: form.payMethod,
      accountId: form.accountId || null,
      remark: form.remark
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '登记失败')
    ElMessage.success(props.mode === 'receipt' ? '收款已登记并核销' : '付款已登记并核销')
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

<style scoped>
.fin-after-tip{margin:0 0 4px 96px;color:#52657c;font-size:13px}
.fin-after-warn{color:#e6a23c}
</style>
