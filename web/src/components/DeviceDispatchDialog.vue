<template>
  <el-dialog v-model="visible" title="设备调度" width="860px" destroy-on-close>
    <p class="form-hint">带 * 的字段为必填项；确认拉货后自动填写实际调度日期，确认送达后更新设备归属、存放位置和管理人。</p>
    <div class="device-summary">
      <span><b>设备：</b>{{ device.deviceNo }} · {{ device.deviceName }}</span>
      <span><b>当前归属：</b>{{ sourceFactoryName || '—' }} / {{ sourceDeptName || '—' }}</span>
      <span><b>当前位置：</b>{{ device.location || '—' }}</span>
      <span><b>当前保管人：</b>{{ sourceKeeperName || '—' }}</span>
    </div>
    <el-form :model="form" label-width="100px">
      <el-row :gutter="18">
        <el-col :span="12">
          <el-form-item label="目标分厂" required>
            <el-select v-model="form.toFactoryId" filterable placeholder="请选择目标分厂" style="width: 100%" @change="onFactoryChange">
              <el-option v-for="item in factoryOptions" :key="item.id" :label="item.deptName" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="目标部门">
            <div class="picker-field">
              <el-input :model-value="targetDeptDisplay" readonly placeholder="请选择目标部门/组" />
              <el-button v-if="form.toDeptId" @click="clearTargetDept">清空</el-button>
              <el-button @click="deptDialogVisible = true">选择</el-button>
            </div>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="具体地点">
            <el-input v-model="form.toLocation" maxlength="100" placeholder="例如：车缝二组车间B区" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="司机" required>
            <el-select v-model="form.driverId" filterable placeholder="请选择司机" no-data-text="暂无已授予“司机”角色的在职人员" style="width: 100%">
              <el-option v-for="item in driverOptions" :key="item.id" :label="staffLabel(item)" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="预计调度日期" required>
            <el-date-picker v-model="form.expectDispatchDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择预计调度日期" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="实际调度日期">
            <el-input v-model="form.actualDispatchDate" disabled placeholder="确认拉货后自动填写" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="维修师傅">
            <el-select v-model="form.repairerId" filterable clearable placeholder="可选，指定后状态为待维修" style="width: 100%">
              <el-option v-for="item in staffOptions" :key="item.id" :label="staffLabel(item)" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="设备管理人">
            <el-select v-model="form.toKeeperId" filterable clearable placeholder="可选，不选则保留原管理人" style="width: 100%">
              <el-option v-for="item in staffOptions" :key="item.id" :label="staffLabel(item)" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="备注">
            <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="300" placeholder="选填" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存调度</el-button>
    </template>
  </el-dialog>

  <LookupPickerDialog
    v-model="deptDialogVisible"
    title="选择目标部门"
    :rows="targetDeptPickerRows"
    :columns="targetDeptColumns"
    :filters="targetDeptFilters"
    :selected-key="form.toDeptId"
    @confirm="confirmTargetDept"
  />
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { loadLookupData } from '../api/lookups'
import { createDispatch, getDispatchTargetOptions } from '../api/deviceOps'
import { isEmployedStaffStatus } from '../constants/business'
import LookupPickerDialog from './LookupPickerDialog.vue'

const emit = defineEmits(['saved'])
const visible = ref(false)
const saving = ref(false)
const depts = ref([])
const targetCompanies = ref([])
const targetDepts = ref([])
const deptDialogVisible = ref(false)
const staffOptions = ref([])
const driverOptions = ref([])
const loaded = ref(false)
const sourceFactoryName = ref('')
const sourceDeptName = ref('')
const sourceKeeperName = ref('')
const device = reactive({ id: null, deviceNo: '', deviceName: '', location: '' })
const form = reactive({
  toFactoryId: null, toDeptId: null, toLocation: '', driverId: null,
  expectDispatchDate: '', actualDispatchDate: '',
  repairerId: null, toKeeperId: null, remark: ''
})

const factoryOptions = computed(() => targetCompanies.value.length
  ? targetCompanies.value
  : depts.value.filter(item => Number(item.deptType) === 2))
const deptMap = computed(() => new Map(depts.value.map(item => [Number(item.id), item])))
const knownDeptMap = computed(() => {
  const map = new Map()
  for (const item of [...depts.value, ...targetCompanies.value, ...targetDepts.value]) {
    if (item?.id != null) map.set(Number(item.id), item)
  }
  return map
})
const companyNameMap = computed(() => new Map(factoryOptions.value.map(item => [Number(item.id), item.deptName])))
const targetDeptDisplay = computed(() => {
  const dept = knownDeptMap.value.get(Number(form.toDeptId))
  if (!dept) return ''
  const companyName = companyNameMap.value.get(Number(dept.companyId)) || ''
  return [companyName, dept.deptCode, dept.deptName].filter(Boolean).join(' / ')
})
const targetDeptPickerRows = computed(() => targetDepts.value.map(item => ({
  ...item,
  companyName: companyNameMap.value.get(Number(item.companyId)) || ''
})))
const targetDeptColumns = [
  { prop: 'deptCode', label: '部门编码', width: 140 },
  { prop: 'deptName', label: '部门名称', minWidth: 180 },
  { prop: 'companyName', label: '所属公司', width: 160 }
]
const targetDeptFilters = computed(() => [
  {
    prop: 'companyId', label: '公司', type: 'select', placeholder: '全部公司',
    options: factoryOptions.value.map(item => ({ value: item.id, label: item.deptName }))
  },
  { prop: 'deptCode', label: '部门编码', placeholder: '请输入部门编码模糊查询' },
  { prop: 'deptName', label: '部门名称', placeholder: '请输入部门名称模糊查询' }
])

function staffLabel(item) {
  return item.staffName + (item.staffCode ? '（' + item.staffCode + '）' : '')
}
function deptName(id) {
  const item = deptMap.value.get(Number(id))
  return item ? item.deptName : ''
}
function findRootFactory(deptId) {
  let current = deptMap.value.get(Number(deptId))
  let guard = 0
  while (current && guard++ < 10) {
    if (Number(current.deptType) === 2) return current.id
    current = deptMap.value.get(Number(current.parentId))
  }
  return null
}

async function ensureLookups() {
  if (loaded.value) return
  const [deptRows, staffRows, driverRows, targetResponse] = await Promise.all([
    loadLookupData('depts').catch(() => []),
    loadLookupData('staffs').catch(() => []),
    loadLookupData('staffs', { roleCode: 'DRIVER' }).catch(() => []),
    getDispatchTargetOptions().catch(() => null)
  ])
  depts.value = deptRows || []
  const targetData = targetResponse?.data?.code === 0 ? targetResponse.data.data : null
  if (targetData) {
    targetCompanies.value = targetData.companies || []
    targetDepts.value = targetData.depts || []
  } else {
    // 兼容旧接口：至少保留当前公司下的公司和部门，避免弹框完全不可用。
    targetCompanies.value = depts.value.filter(item => Number(item.deptType) === 2)
    targetDepts.value = depts.value.filter(item => [3, 4].includes(Number(item.deptType)))
  }
  // 后端员工下拉已按当前公司过滤；员工可选状态统一为 1 试用 + 2 在职，避免只筛某一种状态。
  staffOptions.value = (staffRows || []).filter(item => isEmployedStaffStatus(item.status ?? 1))
  driverOptions.value = (driverRows || []).filter(item => isEmployedStaffStatus(item.status ?? 1))
  loaded.value = true
}

async function open(row) {
  Object.assign(device, { id: row.id, deviceNo: row.deviceNo, deviceName: row.deviceName, location: row.location })
  sourceFactoryName.value = ''
  sourceDeptName.value = ''
  sourceKeeperName.value = ''
  Object.assign(form, {
    toFactoryId: null, toDeptId: null, toLocation: '', driverId: null,
    expectDispatchDate: '', actualDispatchDate: '',
    repairerId: null, toKeeperId: null, remark: ''
  })
  visible.value = true
  await ensureLookups()
  sourceFactoryName.value = deptName(row.factoryId) || deptName(findRootFactory(row.deptId))
  sourceDeptName.value = deptName(row.deptId)
  const keeper = staffOptions.value.find(item => Number(item.id) === Number(row.keeperId))
  sourceKeeperName.value = keeper ? keeper.staffName : ''
  form.toFactoryId = row.factoryId || findRootFactory(row.deptId) || null
}

function onFactoryChange() {
  if (!form.toDeptId) return
  const dept = knownDeptMap.value.get(Number(form.toDeptId))
  if (!dept || Number(dept.companyId) !== Number(form.toFactoryId)) form.toDeptId = null
}
function clearTargetDept() {
  form.toDeptId = null
}
function confirmTargetDept(row) {
  form.toDeptId = row.id
  if (row.companyId) form.toFactoryId = row.companyId
  deptDialogVisible.value = false
}

async function submit() {
  const selectedDept = knownDeptMap.value.get(Number(form.toDeptId))
  if (selectedDept?.companyId) form.toFactoryId = selectedDept.companyId
  if (!form.toFactoryId && !form.toDeptId && !form.toLocation?.trim()) {
    ElMessage.warning('请填写调度地方')
    return
  }
  if (!form.driverId) { ElMessage.warning('请选择司机'); return }
  if (!form.expectDispatchDate) { ElMessage.warning('请选择预计调度日期'); return }
  saving.value = true
  try {
    const response = await createDispatch({
      deviceId: device.id,
      toFactoryId: form.toFactoryId,
      toDeptId: form.toDeptId,
      toLocation: form.toLocation?.trim() || null,
      driverId: form.driverId,
      expectDispatchDate: form.expectDispatchDate,
      repairerId: form.repairerId,
      toKeeperId: form.toKeeperId,
      remark: form.remark?.trim() || null
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存调度失败')
    ElMessage.success('设备调度单已生成')
    visible.value = false
    emit('saved')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存调度失败')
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
.picker-field {
  display: flex;
  gap: 6px;
  width: 100%;
}
.picker-field :deep(.el-input) {
  flex: 1;
  min-width: 0;
}
</style>