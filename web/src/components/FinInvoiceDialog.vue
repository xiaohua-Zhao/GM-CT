<template>
  <el-dialog v-model="visible" title="登记开票" width="520px" destroy-on-close append-to-body>
    <el-alert
      v-if="target"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom:12px"
      :title="`${target.partnerName || '—'} · ${target.flowNo || ''} · 价税合计 ${money(total)} · 已开票 ${money(invoiced)}`"
    />
    <el-form label-width="96px">
      <el-form-item label="发票号码" required>
        <el-input v-model="form.invoiceNo" maxlength="40" placeholder="填写发票号码" />
      </el-form-item>
      <el-form-item label="开票日期">
        <el-date-picker v-model="form.invoiceDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
      </el-form-item>
      <el-form-item label="开票金额" required>
        <el-input-number v-model="form.amount" :min="0.01" :precision="2" :step="0.01" style="width:100%" />
      </el-form-item>
      <el-form-item label="发票种类">
        <el-select v-model="form.invoiceKind" style="width:100%">
          <el-option v-for="item in kinds" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="100" placeholder="选填" />
      </el-form-item>
    </el-form>
    <div class="fin-after-tip">
      开票后已开票金额：{{ money(invoiced + Number(form.amount || 0)) }}（按价税合计口径，未税与税额自动拆分）
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">确认开票</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  target: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const saving = ref(false)
const kinds = [
  { value: 1, label: '增值税专用发票' },
  { value: 2, label: '普通发票' },
  { value: 3, label: '电子发票' },
  { value: 4, label: '收据' }
]
const form = reactive({ invoiceNo: '', invoiceDate: today(), amount: 0, invoiceKind: 1, remark: '' })

const total = computed(() => Number(props.target?.taxInclusive ?? 0))
const invoiced = computed(() => Number(props.target?.invoicedAmount ?? 0))

function today() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

watch(() => props.modelValue, open => {
  if (!open) return
  form.invoiceNo = ''
  form.invoiceDate = today()
  form.amount = Math.max(0, Number((total.value - invoiced.value).toFixed(2)))
  form.invoiceKind = 1
  form.remark = ''
})

async function save() {
  if (!props.target?.id) return
  if (!form.invoiceNo || !form.invoiceNo.trim()) {
    ElMessage.warning('请填写发票号码')
    return
  }
  if (!(Number(form.amount) > 0)) {
    ElMessage.warning('开票金额必须大于 0')
    return
  }
  saving.value = true
  try {
    const response = await http.post(`/fin/flows/${props.target.id}/invoice`, {
      invoiceNo: form.invoiceNo.trim(),
      invoiceDate: form.invoiceDate,
      amount: Number(form.amount),
      invoiceKind: form.invoiceKind,
      remark: form.remark
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '开票失败')
    ElMessage.success('开票已登记')
    emit('saved')
    visible.value = false
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '开票失败')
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
</style>
