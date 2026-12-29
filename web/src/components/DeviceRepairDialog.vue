<template>
  <el-dialog v-model="visible" title="设备报修" width="680px" destroy-on-close>
    <p class="form-hint">报修日期自动填写当天；未指定维修师傅时状态为「待领取」，指定后为「待维修」。</p>
    <div class="device-summary">
      <span><b>设备：</b>{{ device.deviceNo }} · {{ device.deviceName }}</span>
      <span><b>所属部门：</b>{{ device.deptName || '—' }}</span>
      <span><b>当前位置：</b>{{ device.location || '—' }}</span>
      <span><b>当前状态：</b>{{ device.statusName || '—' }}</span>
    </div>
    <el-form :model="form" label-width="105px">
      <el-form-item label="报修日期">
        <el-input v-model="form.reportDate" disabled />
      </el-form-item>
      <el-form-item label="机器问题描述" required>
        <el-input v-model="form.problemDesc" type="textarea" :rows="4" maxlength="500" show-word-limit placeholder="请描述机器故障或异常情况" />
      </el-form-item>
      <el-form-item label="维修师傅">
        <el-select v-model="form.repairerId" filterable clearable placeholder="可选，不选则进入待领取" style="width: 100%">
          <el-option v-for="item in staffOptions" :key="item.id" :label="staffLabel(item)" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="300" placeholder="选填" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">提交报修</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { loadLookupData } from '../api/lookups'
import { createRepair } from '../api/deviceOps'
import { isEmployedStaffStatus } from '../constants/business'

const emit = defineEmits(['saved'])
const visible = ref(false)
const saving = ref(false)
const staffOptions = ref([])
const depts = ref([])
const loaded = ref(false)
const device = reactive({ id: null, deviceNo: '', deviceName: '', deptName: '', location: '', statusName: '' })
const form = reactive({ reportDate: '', problemDesc: '', repairerId: null, remark: '' })

function today() {
  return new Date().toLocaleDateString('sv-SE')
}
function staffLabel(item) {
  return item.staffName + (item.staffCode ? '（' + item.staffCode + '）' : '')
}
async function ensureLookups() {
  if (loaded.value) return
  const [staffRows, deptRows] = await Promise.all([
    loadLookupData('staffs').catch(() => []),
    loadLookupData('depts').catch(() => [])
  ])
  staffOptions.value = (staffRows || []).filter(item => isEmployedStaffStatus(item.status ?? 1))
  depts.value = deptRows || []
  loaded.value = true
}
async function open(row) {
  Object.assign(device, {
    id: row.id, deviceNo: row.deviceNo, deviceName: row.deviceName,
    deptName: '', location: row.location, statusName: ''
  })
  Object.assign(form, { reportDate: today(), problemDesc: '', repairerId: null, remark: '' })
  visible.value = true
  await ensureLookups()
  const dept = depts.value.find(item => Number(item.id) === Number(row.deptId))
  device.deptName = dept ? dept.deptName : ''
  const statusMap = { 1: '在用', 2: '闲置', 3: '维修', 4: '借出', 5: '报废', 6: '调度中', 7: '报修' }
  device.statusName = statusMap[Number(row.status)] || ''
}
async function submit() {
  if (!form.problemDesc?.trim()) { ElMessage.warning('请填写机器问题描述'); return }
  saving.value = true
  try {
    const response = await createRepair({
      deviceId: device.id,
      problemDesc: form.problemDesc.trim(),
      repairerId: form.repairerId,
      remark: form.remark?.trim() || null
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '提交报修失败')
    ElMessage.success('报修记录已生成')
    visible.value = false
    emit('saved')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '提交报修失败')
  } finally {
    saving.value = false
  }
}

defineExpose({ open })
</script>

<style scoped>
.device-summary {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 18px;
  padding: 12px 14px;
  margin-bottom: 16px;
  background: #f6f8fb;
  border: 1px solid #e5e9f0;
  border-radius: 6px;
  color: #4b5563;
  font-size: 13px;
}
</style>