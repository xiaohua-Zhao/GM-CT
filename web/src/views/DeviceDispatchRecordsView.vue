<template>
  <section class="content-panel">
    <div class="panel-heading">
      <div>
        <h3>调度记录</h3>
        <p>记录设备跨厂调度、拉货送达以及随车维修处理进度</p>
      </div>
    </div>

    <div class="table-toolbar">
      <el-input v-model="query.keyword" class="search-input" clearable placeholder="搜索调度单号、设备编号、设备名称、司机" @keyup.enter="search" @clear="search" />
      <el-select v-if="companyOptions.length > 1" v-model="query.companyId" clearable placeholder="所属公司" style="width: 140px" @change="search">
        <el-option v-for="item in companyOptions" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <el-select v-model="query.deliveryStatus" clearable placeholder="调度进度" style="width: 130px" @change="search">
        <el-option label="待拉货" :value="10" />
        <el-option label="调度中" :value="20" />
        <el-option label="已送达" :value="30" />
      </el-select>
      <el-select v-model="query.repairStatus" clearable placeholder="处理进度" style="width: 130px" @change="search">
        <el-option label="待领取" :value="10" />
        <el-option label="待维修" :value="20" />
        <el-option label="已完成" :value="30" />
      </el-select>
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
      <div class="table-toolbar-actions"><span class="record-count">共 {{ total }} 条</span></div>
    </div>

    <el-table v-loading="loading" :data="rows" row-key="id" border stripe :empty-text="emptyText">
      <el-table-column prop="dispatchNo" label="调度单号" width="155" />
      <el-table-column prop="companyName" label="所属公司" width="110" />
      <el-table-column label="设备" min-width="155" show-overflow-tooltip>
        <template #default="{ row }">{{ [row.deviceNo, row.deviceName].filter(Boolean).join(' · ') }}</template>
      </el-table-column>
      <el-table-column label="调度地方" min-width="230">
        <template #default="{ row }">
          <div class="place-line">{{ [row.sourceFactoryName, row.sourceDeptName, row.sourceLocation].filter(Boolean).join(' / ') || '—' }}</div>
          <div class="place-line place-to">→ {{ [row.toFactoryName, row.toDeptName, row.toLocation].filter(Boolean).join(' / ') || '—' }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="driverName" label="司机/送货人" width="105">
        <template #default="{ row }">{{ row.driverName || row.senderName || '—' }}</template>
      </el-table-column>
      <el-table-column prop="expectDispatchDate" label="预计调度" width="105" />
      <el-table-column prop="actualDispatchDate" label="实际调度" width="105">
        <template #default="{ row }">{{ row.actualDispatchDate || '—' }}</template>
      </el-table-column>
      <el-table-column prop="repairerName" label="维修师傅" width="95">
        <template #default="{ row }">{{ row.repairerName || '—' }}</template>
      </el-table-column>
      <el-table-column label="调度进度" width="95" align="center">
        <template #default="{ row }">
          <el-tag :type="deliveryTag(row.deliveryStatus)" effect="light">{{ deliveryText(row.deliveryStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="处理进度" width="95" align="center">
        <template #default="{ row }">
          <el-tag :type="repairTag(effectiveRepairStatus(row))" effect="light">{{ repairText(effectiveRepairStatus(row)) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="130" show-overflow-tooltip>
        <template #default="{ row }">{{ row.remark || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="300" align="center">
        <template #default="{ row }">
          <template v-if="canEdit">
            <el-button v-if="row.deliveryStatus !== 30 && row.repairStatus === 10" link type="warning" @click="claim(row)">领取</el-button>
            <el-button v-if="row.deliveryStatus !== 30 && row.repairStatus !== 30" link type="primary" @click="openTransfer(row)">转派</el-button>
            <el-button v-if="canApprove && row.deliveryStatus === 10" link type="success" @click="confirmPickup(row)">确认拉货</el-button>
            <el-button v-if="row.deliveryStatus === 20" link type="success" @click="confirmDeliver(row)">确认送达</el-button>
            <el-button v-if="row.deliveryStatus === 30 && row.repairStatus === 20" link type="success" @click="openComplete(row)">完成</el-button>
            <span v-if="effectiveRepairStatus(row) === 30 || (row.deliveryStatus === 30 && row.repairStatus !== 20)" class="muted-text">已结束</span>
          </template>
          <span v-else class="muted-text">—</span>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
      layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50]" :total="total"
      @current-change="load" @size-change="search" />

    <el-dialog v-model="transferVisible" title="转派维修师傅" width="420px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="设备">
          <span>{{ transferRow?.deviceNo }} · {{ transferRow?.deviceName }}</span>
        </el-form-item>
        <el-form-item label="维修师傅" required>
          <el-select v-model="transferRepairerId" filterable placeholder="请选择新的维修师傅" style="width: 100%">
            <el-option v-for="item in staffOptions" :key="item.id" :label="staffLabel(item)" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="submitTransfer">确认转派</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="completeVisible" title="完成调度单" width="540px" destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="设备">
          <span>{{ completeRow?.deviceNo }} · {{ completeRow?.deviceName }}</span>
        </el-form-item>
        <el-form-item label="完成日期">
          <el-date-picker v-model="completeForm.completeDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="处理结果">
          <el-input v-model="completeForm.completeResult" type="textarea" :rows="3" maxlength="500" placeholder="请填写维修/处理结果" />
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
import { getDispatchPage, dispatchAction } from '../api/deviceOps'

const resource = '/equipment?tab=device-dispatches'
const canEdit = computed(() => hasPermission(resource, PERMISSION_ACTION.EDIT))
const canApprove = computed(() => hasPermission(resource, PERMISSION_ACTION.APPROVE))
const loading = ref(false)
const acting = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(20)
const query = reactive({ keyword: '', companyId: null, deliveryStatus: null, repairStatus: null })
const companyOptions = computed(() => getSelectableCompanies(getStoredUser()))
const emptyText = computed(() => (String(query.keyword || '').trim() || query.companyId != null || query.deliveryStatus != null || query.repairStatus != null)
  ? '没有符合条件的调度记录，可调整筛选或点击「重置」'
  : '暂无调度记录，可在设备台账操作列点击“调度”创建')
const staffOptions = ref([])

const transferVisible = ref(false)
const transferRow = ref(null)
const transferRepairerId = ref(null)
const completeVisible = ref(false)
const completeRow = ref(null)
const completeForm = reactive({ completeDate: '', completeResult: '', completeCost: null, completeRemark: '' })

function today() { return new Date().toLocaleDateString('sv-SE') }
function staffLabel(item) { return item.staffName + (item.staffCode ? '（' + item.staffCode + '）' : '') }
function deliveryText(value) { return ({ 10: '待拉货', 20: '调度中', 30: '已送达' })[Number(value)] || '—' }
function deliveryTag(value) { return ({ 10: 'info', 20: 'warning', 30: 'success' })[Number(value)] || 'info' }
function repairText(value) { return ({ 10: '待领取', 20: '待维修', 30: '已完成' })[Number(value)] || '—' }
function repairTag(value) { return ({ 10: 'warning', 20: 'primary', 30: 'success' })[Number(value)] || 'info' }
function effectiveRepairStatus(row) {
  return Number(row.deliveryStatus) === 30 && Number(row.repairStatus) === 10 ? 30 : row.repairStatus
}

async function load() {
  loading.value = true
  try {
    const response = await getDispatchPage({
      current: current.value, size: size.value, keyword: query.keyword?.trim() || undefined,
      companyId: query.companyId ?? undefined,
      deliveryStatus: query.deliveryStatus ?? undefined, repairStatus: query.repairStatus ?? undefined
    })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '调度记录查询失败')
    rows.value = payload?.data?.records || []
    total.value = payload?.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '调度记录查询失败')
  } finally {
    loading.value = false
  }
}
function search() { current.value = 1; load() }
function resetSearch() { query.keyword = ''; query.companyId = null; query.deliveryStatus = null; query.repairStatus = null; search() }

async function claim(row) {
  acting.value = true
  try {
    const response = await dispatchAction(row.id, 'claim')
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
  if (!transferRepairerId.value) { ElMessage.warning('请选择维修师傅'); return }
  acting.value = true
  try {
    const response = await dispatchAction(transferRow.value.id, 'transfer', { repairerId: transferRepairerId.value })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '转派失败')
    ElMessage.success('已转派')
    transferVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '转派失败')
  } finally { acting.value = false }
}
async function confirmPickup(row) {
  try {
    await ElMessageBox.confirm('确认已拉货吗？实际调度日期将自动填写为今天，设备状态更新为“调度中”。', '确认拉货', { type: 'warning' })
  } catch { return }
  await runAction(row, 'pickup', '已确认拉货')
}
async function confirmDeliver(row) {
  try {
    await ElMessageBox.confirm('确认设备已送达吗？送达后将更新设备的归属分厂、归属部门、存放位置和设备管理人。', '确认送达', { type: 'warning' })
  } catch { return }
  await runAction(row, 'deliver', '已确认送达')
}
async function runAction(row, action, successText) {
  acting.value = true
  try {
    const response = await dispatchAction(row.id, action)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '操作失败')
    ElMessage.success(successText)
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '操作失败')
  } finally { acting.value = false }
}
function openComplete(row) {
  completeRow.value = row
  Object.assign(completeForm, { completeDate: today(), completeResult: '', completeCost: null, completeRemark: '' })
  completeVisible.value = true
}
async function submitComplete() {
  acting.value = true
  try {
    const response = await dispatchAction(completeRow.value.id, 'complete', {
      completeDate: completeForm.completeDate, completeResult: completeForm.completeResult?.trim() || null,
      completeCost: completeForm.completeCost, completeRemark: completeForm.completeRemark?.trim() || null
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '完成失败')
    ElMessage.success('调度单已完成')
    completeVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '完成失败')
  } finally { acting.value = false }
}

onMounted(async () => {
  load()
  const staffs = await loadLookupData('staffs').catch(() => [])
  staffOptions.value = (staffs || []).filter(item => isEmployedStaffStatus(item.status ?? 1))
})
</script>

<style scoped>
.place-line { line-height: 1.5; color: #4b5563; }
.place-to { color: #2563eb; }
.muted-text { color: #9ca3af; }
</style>