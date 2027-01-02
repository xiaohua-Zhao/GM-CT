<template>
  <section class="content-panel">
    <div class="panel-heading">
      <div>
        <h3>设备维保</h3>
        <p>统一管理设备报修与保养记录，支持领取/转派、完成处理，保养发现故障可转报修</p>
      </div>
    </div>

    <div class="table-toolbar">
      <el-radio-group v-model="activeBizType" @change="onBizTypeChange">
        <el-radio-button value="all">全部</el-radio-button>
        <el-radio-button value="1">报修</el-radio-button>
        <el-radio-button value="2">保养</el-radio-button>
      </el-radio-group>
      <el-input v-model="query.keyword" class="search-input" clearable placeholder="搜索单号、设备编号、设备名称、问题描述/保养内容" @keyup.enter="search" @clear="search" />
      <el-select v-if="companyOptions.length > 1" v-model="query.companyId" clearable placeholder="所属公司" style="width: 140px" @change="search">
        <el-option v-for="item in companyOptions" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.repairStatus" clearable placeholder="处理进度" style="width: 140px" @change="search">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
      <div class="table-toolbar-actions"><span class="record-count">共 {{ total }} 条</span></div>
    </div>

    <el-table v-loading="loading" :data="rows" row-key="id" border stripe :empty-text="emptyText">
      <el-table-column prop="repairNo" label="维保单号" width="155" />
      <el-table-column prop="companyName" label="所属公司" width="110" />
      <el-table-column label="设备" min-width="155" show-overflow-tooltip>
        <template #default="{ row }">{{ [row.deviceNo, row.deviceName].filter(Boolean).join(' · ') }}</template>
      </el-table-column>
      <el-table-column label="所在位置" min-width="140" show-overflow-tooltip>
        <template #default="{ row }">{{ [row.factoryName, row.location].filter(Boolean).join(' / ') || '—' }}</template>
      </el-table-column>
      <el-table-column label="业务类型" width="85" align="center">
        <template #default="{ row }">
          <el-tag :type="Number(row.bizType) === 2 ? 'success' : 'warning'" effect="light">{{ Number(row.bizType) === 2 ? '保养' : '报修' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="reportDate" label="维保日期" width="105" />
      <el-table-column label="报修/保养人" width="105">
        <template #default="{ row }">{{ (Number(row.bizType) === 2 ? row.repairerName : row.reporterName) || '—' }}</template>
      </el-table-column>
      <el-table-column label="保养类型" width="95">
        <template #default="{ row }">{{ Number(row.bizType) === 2 ? (row.maintainType || '—') : '—' }}</template>
      </el-table-column>
      <el-table-column label="问题描述/保养内容" min-width="210" show-overflow-tooltip>
        <template #default="{ row }">{{ (Number(row.bizType) === 2 ? row.maintainContent : row.problemDesc) || '—' }}</template>
      </el-table-column>
      <el-table-column label="处理人" width="95">
        <template #default="{ row }">{{ row.repairerName || '—' }}</template>
      </el-table-column>
      <el-table-column label="下次保养日期" width="110">
        <template #default="{ row }">{{ Number(row.bizType) === 2 ? (row.nextMaintainDate || '—') : '—' }}</template>
      </el-table-column>
      <el-table-column label="处理进度" width="95" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTag(row)" effect="light">{{ statusText(row) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="completeDate" label="完成日期" width="105">
        <template #default="{ row }">{{ row.completeDate || '—' }}</template>
      </el-table-column>
      <el-table-column label="处理结果" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">{{ row.completeResult || '—' }}</template>
      </el-table-column>
      <el-table-column prop="completeCost" label="费用" width="90" align="right">
        <template #default="{ row }">{{ row.completeCost ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="260" align="center">
        <template #default="{ row }">
          <template v-if="canEdit">
            <el-button v-if="row.repairStatus === 10" link type="warning" @click="claim(row)">领取</el-button>
            <el-button v-if="row.repairStatus !== 30" link type="primary" @click="openTransfer(row)">{{ Number(row.bizType) === 2 ? '改派' : '转派' }}</el-button>
            <el-button v-if="row.repairStatus === 20" link type="success" @click="openComplete(row)">完成</el-button>
            <el-button v-if="Number(row.bizType) === 2" link type="danger" @click="convertToRepair(row)">转报修</el-button>
            <span v-if="row.repairStatus === 30" class="muted-text">已完成</span>
          </template>
          <span v-else class="muted-text">—</span>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
      layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50]" :total="total"
      @current-change="load" @size-change="search" />

    <el-dialog v-model="transferVisible" :title="transferTitle" width="420px" destroy-on-close>
      <el-form label-width="95px">
        <el-form-item label="设备">
          <span>{{ transferRow?.deviceNo }} · {{ transferRow?.deviceName }}</span>
        </el-form-item>
        <el-form-item :label="transferLabel" required>
          <el-select v-model="transferRepairerId" filterable placeholder="请选择人员" style="width: 100%">
            <el-option v-for="item in staffOptions" :key="item.id" :label="staffLabel(item)" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="submitTransfer">确认{{ transferLabel }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="completeVisible" :title="completeTitle" width="560px" destroy-on-close>
      <el-form label-width="105px">
        <el-form-item label="设备">
          <span>{{ completeRow?.deviceNo }} · {{ completeRow?.deviceName }}</span>
        </el-form-item>
        <el-form-item label="完成日期">
          <el-date-picker v-model="completeForm.completeDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="completeResultLabel">
          <el-input v-model="completeForm.completeResult" type="textarea" :rows="3" maxlength="500" :placeholder="completeResultPlaceholder" />
        </el-form-item>
        <el-form-item v-if="Number(completeRow?.bizType) === 2" label="下次保养日期">
          <el-date-picker v-model="completeForm.nextMaintainDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" placeholder="选填" />
        </el-form-item>
        <el-form-item label="费用">
          <el-input-number v-model="completeForm.completeCost" :min="0" :precision="2" :controls="false" style="width: 100%" placeholder="选填，单位：元" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="completeForm.completeRemark" type="textarea" :rows="2" maxlength="300" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="completeVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="submitComplete">确认完成</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getStoredUser, hasPermission } from '../utils/auth'
import { getSelectableCompanies } from '../utils/company'
import { PERMISSION_ACTION, isEmployedStaffStatus } from '../constants/business'
import { loadLookupData } from '../api/lookups'
import { createRepair, getRepairPage, repairAction } from '../api/deviceOps'

const resource = '/equipment?tab=device-repairs'
const canEdit = computed(() => hasPermission(resource, PERMISSION_ACTION.EDIT))
const loading = ref(false)
const acting = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(20)
const activeBizType = ref('all')
const query = reactive({ keyword: '', companyId: null, repairStatus: null })
const companyOptions = computed(() => getSelectableCompanies(getStoredUser()))
const emptyText = computed(() => (String(query.keyword || '').trim() || query.companyId != null || query.repairStatus != null || activeBizType.value !== 'all')
  ? '没有符合条件的维保记录，可调整筛选或点击「重置」'
  : '暂无维保记录，可在设备台账操作列点击“报修”或“保养”创建')

const statusOptions = computed(() => {
  if (activeBizType.value === '2') {
    return [
      { label: '待分配', value: 10 },
      { label: '待保养', value: 20 },
      { label: '已完成', value: 30 }
    ]
  }
  if (activeBizType.value === '1') {
    return [
      { label: '待领取', value: 10 },
      { label: '待维修', value: 20 },
      { label: '已完成', value: 30 }
    ]
  }
  return [
    { label: '待领取/待分配', value: 10 },
    { label: '待维修/待保养', value: 20 },
    { label: '已完成', value: 30 }
  ]
})

const staffOptions = ref([])

const transferVisible = ref(false)
const transferRow = ref(null)
const transferRepairerId = ref(null)
const transferTitle = computed(() => Number(transferRow.value?.bizType) === 2 ? '改派保养人' : '转派维修师傅')
const transferLabel = computed(() => Number(transferRow.value?.bizType) === 2 ? '保养人' : '维修师傅')

const completeVisible = ref(false)
const completeRow = ref(null)
const completeTitle = computed(() => Number(completeRow.value?.bizType) === 2 ? '完成保养' : '完成报修')
const completeResultLabel = computed(() => Number(completeRow.value?.bizType) === 2 ? '保养结果' : '处理结果')
const completeResultPlaceholder = computed(() => Number(completeRow.value?.bizType) === 2 ? '请填写保养结果或发现的问题' : '请填写维修/处理结果')
const completeForm = reactive({ completeDate: '', completeResult: '', completeCost: null, completeRemark: '', nextMaintainDate: '' })

function today() { return new Date().toLocaleDateString('sv-SE') }
function staffLabel(item) { return item.staffName + (item.staffCode ? '（' + item.staffCode + '）' : '') }
function statusText(row) {
  if (Number(row.bizType) === 2) return ({ 10: '待分配', 20: '待保养', 30: '已完成' })[Number(row.repairStatus)] || '—'
  return ({ 10: '待领取', 20: '待维修', 30: '已完成' })[Number(row.repairStatus)] || '—'
}
function statusTag(row) {
  return ({ 10: 'warning', 20: 'primary', 30: 'success' })[Number(row.repairStatus)] || 'info'
}

async function load() {
  loading.value = true
  try {
    const response = await getRepairPage({
      current: current.value, size: size.value, keyword: query.keyword?.trim() || undefined,
      companyId: query.companyId ?? undefined, repairStatus: query.repairStatus ?? undefined,
      bizType: activeBizType.value === 'all' ? undefined : Number(activeBizType.value)
    })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '维保记录查询失败')
    rows.value = payload?.data?.records || []
    total.value = payload?.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '维保记录查询失败')
  } finally {
    loading.value = false
  }
}
function search() { current.value = 1; load() }
function onBizTypeChange() { query.repairStatus = null; search() }
function resetSearch() { query.keyword = ''; query.companyId = null; query.repairStatus = null; search() }

async function claim(row) {
  acting.value = true
  try {
    const response = await repairAction(row.id, 'claim')
    if (response.data?.code !== 0) throw new Error(response.data?.message || '领取失败')
    ElMessage.success('已领取')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '领取失败')
  } finally { acting.value = false }
}
function openTransfer(row) {
  transferRow.value = row
  transferRepairerId.value = row.repairerId || null
  transferVisible.value = true
}
async function submitTransfer() {
  if (!transferRepairerId.value) { ElMessage.warning(`请选择${transferLabel.value}`); return }
  acting.value = true
  try {
    const response = await repairAction(transferRow.value.id, 'transfer', { repairerId: transferRepairerId.value })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '操作失败')
    ElMessage.success(Number(transferRow.value?.bizType) === 2 ? '已改派保养人' : '已转派维修师傅')
    transferVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '操作失败')
  } finally { acting.value = false }
}
function openComplete(row) {
  completeRow.value = row
  Object.assign(completeForm, {
    completeDate: today(), completeResult: '', completeCost: null, completeRemark: '',
    nextMaintainDate: row.nextMaintainDate || ''
  })
  completeVisible.value = true
}
async function submitComplete() {
  acting.value = true
  try {
    const payload = {
      completeDate: completeForm.completeDate,
      completeResult: completeForm.completeResult?.trim() || null,
      completeCost: completeForm.completeCost,
      completeRemark: completeForm.completeRemark?.trim() || null
    }
    if (Number(completeRow.value?.bizType) === 2) payload.nextMaintainDate = completeForm.nextMaintainDate || null
    const response = await repairAction(completeRow.value.id, 'complete', payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '完成失败')
    ElMessage.success(Number(completeRow.value?.bizType) === 2 ? '保养已完成' : '报修已完成')
    completeVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '完成失败')
  } finally { acting.value = false }
}
async function convertToRepair(row) {
  try {
    const { value } = await ElMessageBox.prompt('请填写保养发现的设备故障描述，将生成一条新的报修记录', `转报修 - ${row.deviceName || row.deviceNo}`, {
      inputType: 'textarea',
      inputPlaceholder: '请填写故障或异常情况',
      confirmButtonText: '确认转报修',
      cancelButtonText: '取消',
      inputValidator: value => String(value || '').trim() ? true : '请填写故障描述'
    })
    const response = await createRepair({
      deviceId: row.deviceId,
      bizType: 1,
      problemDesc: String(value).trim(),
      remark: `由保养单 ${row.repairNo || ''} 转入`
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '转报修失败')
    ElMessage.success('已生成报修记录')
    await load()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    ElMessage.error(error?.response?.data?.message || error.message || '转报修失败')
  }
}

onMounted(async () => {
  load()
  const staffs = await loadLookupData('staffs').catch(() => [])
  staffOptions.value = (staffs || []).filter(item => isEmployedStaffStatus(item.status ?? 1))
})
</script>

<style scoped>
.muted-text { color: #9ca3af; }
</style>
