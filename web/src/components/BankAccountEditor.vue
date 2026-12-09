<template>
  <section class="bank-editor" v-loading="loading">
    <div class="bank-editor-head">
      <div>
        <strong>银行账户</strong>
        <span>可新增多个账户，并设置一个默认账户</span>
      </div>
      <div class="bank-editor-actions">
        <el-button type="primary" plain @click="addRow">新增银行账户</el-button>
        <el-button type="primary" :loading="saving" :disabled="saveDisabled" @click="handleSave">保存银行账户</el-button>
      </div>
    </div>

    <el-table :data="rows" border size="small" empty-text="暂未维护银行账户">
      <el-table-column label="默认" width="72" align="center">
        <template #default="{ row, $index }"><el-switch :model-value="Number(row.isDefault) === 1" @change="setDefault($index, $event)" /></template>
      </el-table-column>
      <el-table-column label="开户行" min-width="150"><template #default="{ row }"><el-input v-model="row.bankName" maxlength="60" placeholder="开户行" /></template></el-table-column>
      <el-table-column label="开户支行" min-width="150"><template #default="{ row }"><el-input v-model="row.branchName" maxlength="80" placeholder="开户支行" /></template></el-table-column>
      <el-table-column label="账户名称" min-width="150"><template #default="{ row }"><el-input v-model="row.accountName" maxlength="80" placeholder="账户名称" /></template></el-table-column>
      <el-table-column label="银行账号" min-width="170"><template #default="{ row }"><el-input v-model="row.accountNo" maxlength="40" placeholder="银行账号" /></template></el-table-column>
      <el-table-column label="账户类型" width="120">
        <template #default="{ row }"><el-select v-model="row.accountType" style="width:100%"><el-option v-for="item in accountTypeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></template>
      </el-table-column>
      <el-table-column label="状态" width="95">
        <template #default="{ row }"><el-select v-model="row.status" style="width:100%"><el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></template>
      </el-table-column>
      <el-table-column label="启用日期" width="145"><template #default="{ row }"><el-date-picker v-model="row.effDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></template></el-table-column>
      <el-table-column label="备注" min-width="130"><template #default="{ row }"><el-input v-model="row.remark" maxlength="200" placeholder="备注" /></template></el-table-column>
      <el-table-column label="操作" width="72" fixed="right" align="center"><template #default="{ $index }"><el-button link type="danger" @click="removeRow($index)">删除</el-button></template></el-table-column>
    </el-table>
  </section>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { dictOptions, enumOptions } from '../utils/options'

const props = defineProps({ modelValue: { type: Array, default: () => [] }, loading: { type: Boolean, default: false }, saving: { type: Boolean, default: false }, saveDisabled: { type: Boolean, default: false }, ownerName: { type: String, default: '' } })
const emit = defineEmits(['update:modelValue', 'save'])
const rows = ref([])
const accountTypeOptions = computed(() => dictOptions('ACCOUNT_TYPE'))
const statusOptions = computed(() => enumOptions('ENABLE_STATUS'))

watch(() => props.modelValue, value => {
  rows.value = (value || []).map(row => ({ ...row }))
}, { immediate: true, deep: true })

function emitRows() { emit('update:modelValue', rows.value.map(row => ({ ...row }))) }

function addRow() {
  rows.value.push({ id: null, bankName: '', branchName: '', accountName: props.ownerName || '', accountNo: '', accountType: 1, currency: 'CNY', isDefault: rows.value.length ? 0 : 1, status: 1, effDate: '', remark: '' })
  emitRows()
}
function removeRow(index) {
  const wasDefault = Number(rows.value[index]?.isDefault) === 1
  rows.value.splice(index, 1)
  if (wasDefault && rows.value.length) rows.value[0].isDefault = 1
  emitRows()
}
function setDefault(index, checked) {
  rows.value.forEach((row, rowIndex) => { row.isDefault = checked && rowIndex === index ? 1 : 0 })
  emitRows()
}
function validateAndGetRows() {
  const accountNos = new Set()
  rows.value.forEach((row, index) => {
    row.bankName = String(row.bankName || '').trim()
    row.branchName = String(row.branchName || '').trim()
    row.accountName = String(row.accountName || '').trim()
    // 银行卡号常按 4 位一组带空格录入，校验前去除全部空白并回写为纯数字。
    row.accountNo = String(row.accountNo || '').replace(/\s+/g, '')
    row.remark = String(row.remark || '').trim()
    if (!row.bankName) throw new Error(`第 ${index + 1} 个银行账户未填写开户行`)
    if (!row.accountName) throw new Error(`第 ${index + 1} 个银行账户未填写账户名称`)
    if (!row.accountNo) throw new Error(`第 ${index + 1} 个银行账户未填写银行账号`)
    if (!/^\d{11,25}$/.test(row.accountNo)) {
      throw new Error(`第 ${index + 1} 个银行账户的银行账号格式不正确：应为 11-25 位数字（个人银行卡一般为 16-19 位），可含空格，保存时自动去除`)
    }
    if (accountNos.has(row.accountNo)) throw new Error(`银行账号重复：${row.accountNo}`)
    accountNos.add(row.accountNo)
    row.accountType = Number(row.accountType || 1)
    row.currency = row.currency || 'CNY'
    row.status = Number(row.status ?? 1)
    row.isDefault = Number(row.isDefault) === 1 ? 1 : 0
  })
  if (rows.value.length && !rows.value.some(row => row.isDefault === 1)) rows.value[0].isDefault = 1
  let defaultFound = false
  rows.value.forEach(row => {
    if (row.isDefault === 1 && defaultFound) row.isDefault = 0
    if (row.isDefault === 1) defaultFound = true
  })
  return rows.value.map(row => ({ ...row }))
}

function handleSave() {
  try {
    emit('save', validateAndGetRows())
  } catch (error) {
    ElMessage.warning(error.message || '银行账户信息不完整')
  }
}

defineExpose({ validateAndGetRows })
</script>

<style scoped>
.bank-editor{margin-top:18px;padding:16px;border:1px solid #e8edf3;border-radius:8px;background:#f9fbfd}.bank-editor-head{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:12px}.bank-editor-actions{display:flex;gap:8px;flex-shrink:0}.bank-editor-head strong{display:block;color:#1f3a5f;font-size:14px}.bank-editor-head span{display:block;margin-top:3px;color:#98a2b3;font-size:12px}.bank-editor :deep(.el-table){background:#fff}.bank-editor :deep(.el-table .cell){padding:4px 6px}
</style>