<template>
  <el-dialog v-model="visible" title="调整应收应付金额" width="480px" destroy-on-close append-to-body>
    <el-alert
      v-if="target"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom:12px"
      :title="`${target.partnerName || '—'} · ${target.flowNo || ''} · 当前价税合计 ${money(currentTotal)}`"
    />
    <el-form label-width="96px">
      <el-form-item label="调整金额" required>
        <el-input-number v-model="form.adjustAmount" :precision="2" :step="100" style="width:100%" />
      </el-form-item>
      <el-form-item label="调整原因">
        <el-input v-model="form.reason" type="textarea" :rows="2" maxlength="100" placeholder="如：客户折让、数量核减、录错更正" />
      </el-form-item>
    </el-form>
    <div class="fin-after-tip">
      调整后价税合计：{{ money(afterTotal) }}（正数增加、负数减少，未税与税额按原税率自动重算）
    </div>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">确认调整</el-button>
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
const form = reactive({ adjustAmount: 0, reason: '' })

const currentTotal = computed(() => Number(props.target?.taxInclusive ?? 0))
const afterTotal = computed(() => Number((currentTotal.value + Number(form.adjustAmount || 0)).toFixed(2)))

watch(() => props.modelValue, open => {
  if (!open) return
  form.adjustAmount = 0
  form.reason = ''
})

async function save() {
  if (!props.target?.id) return
  if (!Number(form.adjustAmount)) {
    ElMessage.warning('调整金额不能为 0')
    return
  }
  if (afterTotal.value <= 0) {
    ElMessage.warning('调整后金额必须大于 0')
    return
  }
  saving.value = true
  try {
    const response = await http.post(`/fin/flows/${props.target.id}/adjust`, {
      adjustAmount: Number(form.adjustAmount),
      reason: form.reason
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '调整失败')
    ElMessage.success('金额已调整')
    emit('saved')
    visible.value = false
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '调整失败')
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
