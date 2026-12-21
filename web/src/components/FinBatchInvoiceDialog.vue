<template>
  <el-dialog v-model="visible" title="生成发票信息" width="760px" destroy-on-close append-to-body>
    <el-alert
      v-if="targets.length"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom:12px"
      :title="`${partnerName} · 已选 ${targets.length} 笔${directionText} · 剩余可开票合计 ${money(totalRemain)}`"
    />
    <el-table :data="targets" border size="small" style="margin-bottom:14px" max-height="220">
      <el-table-column prop="flowNo" :label="directionText + '单号'" width="145" />
      <el-table-column prop="sourceNo" label="来源单号" width="140" show-overflow-tooltip />
      <el-table-column label="价税合计" width="110" align="right">
        <template #default="{ row }">{{ money(rowTotal(row)) }}</template>
      </el-table-column>
      <el-table-column label="已开票" width="105" align="right">
        <template #default="{ row }">{{ money(row.invoicedAmount) }}</template>
      </el-table-column>
      <el-table-column label="本次分摊" min-width="105" align="right">
        <template #default="{ row, $index }">{{ money(allocations[$index] || 0) }}</template>
      </el-table-column>
    </el-table>
    <el-form label-width="96px">
      <el-form-item label="发票号码" required>
        <el-input v-model="form.invoiceNo" maxlength="40" placeholder="填写发票号码" />
      </el-form-item>
      <el-form-item label="开票日期">
        <el-date-picker v-model="form.invoiceDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
      </el-form-item>
      <el-form-item label="开票金额" required>
        <el-input-number v-model="form.amount" :min="0.01" :max="totalRemain" :precision="2" :step="0.01" style="width:100%" />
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
      确认后生成 1 张发票，按勾选顺序把开票金额分摊回写各行已开票金额（价税合计口径，未税与税额自动拆分）。
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">确认生成</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  targets: { type: Array, default: () => [] }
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

const partnerName = computed(() => props.targets[0]?.partnerName || '—')
const directionText = computed(() => Number(props.targets[0]?.flowType) === 1 ? '应收' : '应付')
const totalRemain = computed(() => props.targets.reduce((sum, row) => sum + rowRemain(row), 0))

// 按勾选顺序预分摊本次开票金额，方便在表格中确认每行分摊结果。
const allocations = computed(() => {
  let left = Number(form.amount || 0)
  return props.targets.map(row => {
    const remain = rowRemain(row)
    const allocated = Math.min(Math.max(left, 0), remain)
    left = Number((left - allocated).toFixed(2))
    return Number(allocated.toFixed(2))
  })
})

function today() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}
function rowTotal(row) {
  return Number(row.taxInclusive ?? (Number(row.amount || 0) + Number(row.taxAmount || 0)))
}
function rowRemain(row) {
  return Math.max(0, Number((rowTotal(row) - Number(row.invoicedAmount || 0)).toFixed(2)))
}

watch(() => props.modelValue, open => {
  if (!open) return
  form.invoiceNo = ''
  form.invoiceDate = today()
  form.amount = Number(totalRemain.value.toFixed(2))
  form.invoiceKind = 1
  form.remark = ''
})

async function save() {
  if (!props.targets.length) return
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
    const response = await http.post('/fin/flows/batch-invoice', {
      flowIds: props.targets.map(row => row.id),
      invoiceNo: form.invoiceNo.trim(),
      invoiceDate: form.invoiceDate,
      amount: Number(form.amount),
      invoiceKind: form.invoiceKind,
      remark: form.remark
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '生成发票失败')
    ElMessage.success('发票已生成')
    emit('saved')
    visible.value = false
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '生成发票失败')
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
