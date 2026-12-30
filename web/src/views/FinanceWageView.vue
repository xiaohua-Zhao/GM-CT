<template>
  <section class="content-panel finance-wage-panel">
    <div class="panel-heading">
      <div>
        <h3>工资单</h3>
        <p>
          两个月发一次工资（1-2月、3-4月…11-12月）。管理人员工资 = 基础工资 + 绩效（绩效由财务手动填写）；
          工人计件工资在组长与生产部确认并提交财务后显示，点“查看详细”可看该单的工资流水（报工明细）。
        </p>
      </div>
      <div class="panel-heading-actions">
        <el-button :loading="loading" @click="load">刷新</el-button>
      </div>
    </div>

    <div class="table-toolbar">
      <span class="toolbar-label">发薪周期</span>
      <el-select v-model="cycleStart" style="width: 200px" placeholder="选择发薪周期" @change="load">
        <el-option v-for="item in cycles" :key="item.start"
                   :label="item.label + '（' + item.start + ' ~ ' + item.end + '）'" :value="item.start" />
      </el-select>
      <el-tag type="info" effect="plain">双月发薪</el-tag>
      <el-input v-model="filters.staffKeyword" class="search-input" clearable placeholder="搜索员工姓名 / 工号" style="width: 190px" />
      <el-input v-model="filters.orderNo" class="search-input" clearable placeholder="订单号（筛选工人计件工资单）" style="width: 230px" />
      <el-button @click="resetFilters">重置</el-button>
      <div class="table-toolbar-actions">
        <span class="record-count">本期应发 <b>¥{{ money(summary.totalPayable) }}</b> · 已发放 <b>¥{{ money(summary.totalPaid) }}</b></span>
      </div>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <span class="stat-label">管理人员（{{ summary.mgmtCount || 0 }} 人）</span>
        <b class="stat-value">¥{{ money(summary.mgmtPayableTotal) }}</b>
        <small>基础工资 ¥{{ money(summary.mgmtBaseTotal) }} + 绩效 ¥{{ money(summary.mgmtPerformanceTotal) }}</small>
      </div>
      <div class="stat-card">
        <span class="stat-label">工人计件（{{ summary.workerCount || 0 }} 单）</span>
        <b class="stat-value">¥{{ money(summary.workerPayableTotal) }}</b>
        <small>计件数量合计 {{ num(summary.workerQtyTotal) }} 件</small>
      </div>
      <div class="stat-card primary">
        <span class="stat-label">本期应发合计</span>
        <b class="stat-value">¥{{ money(summary.totalPayable) }}</b>
        <small>管理人员 + 工人计件</small>
      </div>
      <div class="stat-card success">
        <span class="stat-label">本期已发放</span>
        <b class="stat-value">¥{{ money(summary.totalPaid) }}</b>
        <small>待发放 ¥{{ money(Number(summary.totalPayable || 0) - Number(summary.totalPaid || 0)) }}</small>
      </div>
    </div>

    <el-card class="section-card" shadow="never">
      <div class="section-head">
        <div>
          <span class="section-title">管理人员工资单</span>
          <span class="section-sub">基础工资取自员工档案，绩效手动填写；点“保存绩效”自动生成本期工资单</span>
        </div>
        <el-button type="primary" :loading="saving" :disabled="!management.length || !canEditWage" @click="savePerformance">保存绩效</el-button>
      </div>
      <el-table v-loading="loading" :data="filteredManagement" row-key="staffId" border stripe
                show-summary :summary-method="mgmtSummary"
                :empty-text="hasActiveFilter ? '没有符合条件的工资单，可调整筛选或点击「重置」' : '暂无在职管理人员（员工档案中工资构成为“底薪+绩效”的人员）'">
        <el-table-column prop="staffCode" label="工号" width="90" />
        <el-table-column prop="staffName" label="员工" width="100" />
        <el-table-column prop="deptName" label="部门" width="110" />
        <el-table-column prop="post" label="岗位" width="110" />
        <el-table-column label="基础工资" width="120" align="right">
          <template #default="{ row }">¥{{ money(row.baseSalary) }}</template>
        </el-table-column>
        <el-table-column label="绩效" width="175" align="right">
          <template #default="{ row }">
            <el-input-number v-if="row.editable" v-model="row.performance" :min="0" :precision="2" :step="100"
                             size="small" controls-position="right" style="width: 140px" />
            <span v-else>¥{{ money(row.performance) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="应发工资" width="120" align="right">
          <template #default="{ row }"><b>¥{{ money(rowPayable(row)) }}</b></template>
        </el-table-column>
        <el-table-column label="状态" width="115">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status, row.billId)" effect="light">{{ statusLabel(row.status, row.billId) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="工资单号" width="130">
          <template #default="{ row }">{{ row.billNo || '—' }}</template>
        </el-table-column>
        <el-table-column label="发放日期" width="110">
          <template #default="{ row }">{{ row.payDate || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="140" align="center">
          <template #default="{ row }">
            <el-button v-if="row.billId && Number(row.status) === 1 && canApproveWage" link type="primary" @click="confirmBill(row)">核对确认</el-button>
            <el-button v-if="Number(row.status) === 6 && canEditWage" link type="success" @click="payBill(row)">确认发放</el-button>
            <span v-if="!(row.billId && Number(row.status) === 1) && Number(row.status) !== 6" class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card class="section-card" shadow="never">
      <div class="section-head">
        <div>
          <span class="section-title">工人计件工资单</span>
          <span class="section-sub">组长与生产部确认并提交财务后显示；点“查看详细”可看该单的工资流水（报工明细）</span>
        </div>
      </div>
      <el-table v-loading="loading" :data="filteredWorkers" row-key="billId" border stripe
                show-summary :summary-method="workerSummary"
                :empty-text="hasActiveFilter ? '没有符合条件的工人计件工资单，可调整筛选或点击「重置」' : '本周期暂无已确认提交的计件工资单'">
        <el-table-column prop="billNo" label="工资单号" width="130" />
        <el-table-column label="单据类型" width="100">
          <template #default="{ row }">{{ billTypeLabel(row.billType) }}</template>
        </el-table-column>
        <el-table-column prop="staffCode" label="工号" width="90" />
        <el-table-column label="员工" width="100">
          <template #default="{ row }">{{ row.staffName || '—' }}</template>
        </el-table-column>
        <el-table-column label="部门" width="110">
          <template #default="{ row }">{{ row.deptName || '—' }}</template>
        </el-table-column>
        <el-table-column label="订单号" width="150">
          <template #default="{ row }">{{ row.orderNo || '—' }}</template>
        </el-table-column>
        <el-table-column label="计件数量" width="100" align="right">
          <template #default="{ row }">{{ num(row.qtyTotal) }}</template>
        </el-table-column>
        <el-table-column label="计件工资" width="120" align="right">
          <template #default="{ row }"><b>¥{{ money(row.amountPayable) }}</b></template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status, row.billId)" effect="light">{{ statusLabel(row.status, row.billId) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提交财务时间" width="160">
          <template #default="{ row }">{{ row.submittedAt || '—' }}</template>
        </el-table-column>
        <el-table-column label="发放日期" width="110">
          <template #default="{ row }">{{ row.payDate || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="200" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">查看详细</el-button>
            <el-button v-if="Number(row.status) === 4 && canApproveWage" link type="primary" @click="confirmBill(row)">核对确认</el-button>
            <el-button v-if="Number(row.status) === 6 && canEditWage" link type="success" @click="payBill(row)">确认发放</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="detailVisible" title="工人工资单明细" width="1000px" destroy-on-close>
      <div v-loading="detailLoading">
        <el-descriptions v-if="detail.bill" :column="3" border size="small">
          <el-descriptions-item label="工资单号">{{ detail.bill.billNo || '—' }}</el-descriptions-item>
          <el-descriptions-item label="员工">{{ detail.bill.staffName || '—' }}（{{ detail.bill.staffCode || '—' }}）</el-descriptions-item>
          <el-descriptions-item label="部门">{{ detail.bill.deptName || '—' }}</el-descriptions-item>
          <el-descriptions-item label="单据类型">{{ billTypeLabel(detail.bill.billType) }}</el-descriptions-item>
          <el-descriptions-item label="订单号">{{ detail.bill.orderNo || '—' }}</el-descriptions-item>
          <el-descriptions-item label="工资月份">{{ periodLabel(detail.bill) }}</el-descriptions-item>
          <el-descriptions-item label="计件数量">{{ num(detail.bill.qtyTotal) }} 件</el-descriptions-item>
          <el-descriptions-item label="计件工资">¥{{ money(detail.bill.amountPiece) }}</el-descriptions-item>
          <el-descriptions-item label="应发工资"><b>¥{{ money(detail.bill.amountPayable) }}</b></el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusTagType(detail.bill.status, detail.bill.billId)" effect="light">
              {{ statusLabel(detail.bill.status, detail.bill.billId) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="组长确认时间">{{ detail.bill.leaderConfirmedAt || '—' }}</el-descriptions-item>
          <el-descriptions-item label="生产部确认时间">{{ detail.bill.laborReviewedAt || '—' }}</el-descriptions-item>
          <el-descriptions-item label="提交财务">
            {{ detail.bill.submittedByName || '—' }} {{ detail.bill.submittedAt || '' }}
          </el-descriptions-item>
          <el-descriptions-item label="财务核对时间">{{ detail.bill.financeReviewedAt || '—' }}</el-descriptions-item>
          <el-descriptions-item label="发放日期">{{ detail.bill.payDate || '—' }}</el-descriptions-item>
          <el-descriptions-item label="发放批次">{{ detail.bill.batchNo || '—' }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="3">{{ detail.bill.remark || '—' }}</el-descriptions-item>
        </el-descriptions>

        <div class="detail-sub">
          工资流水（报工明细）· 共 {{ detail.summary?.reportCount || 0 }} 条，件数
          {{ num(detail.summary?.reportQtyTotal) }}，金额 ¥{{ money(detail.summary?.reportAmountTotal) }}
        </div>
        <el-table :data="detail.reports || []" border stripe size="small" max-height="340"
                  show-summary :summary-method="reportSummary" empty-text="该工资单没有报工流水">
          <el-table-column prop="reportNo" label="报工批次号" width="140" />
          <el-table-column prop="seqNo" label="行号" width="60" align="center" />
          <el-table-column prop="workDate" label="报工日期" width="105" />
          <el-table-column label="订单号" width="140">
            <template #default="{ row }">{{ row.orderNo || '—' }}</template>
          </el-table-column>
          <el-table-column label="工序" width="80">
            <template #default="{ row }">{{ processStageLabel(row.processStage) }}</template>
          </el-table-column>
          <el-table-column label="完成件数" width="90" align="right">
            <template #default="{ row }">{{ num(row.qty) }}</template>
          </el-table-column>
          <el-table-column label="不合格" width="80" align="right">
            <template #default="{ row }">{{ num(row.qtyReject) }}</template>
          </el-table-column>
          <el-table-column label="单件工价" width="95" align="right">
            <template #default="{ row }">¥{{ Number(row.price || 0).toFixed(4) }}</template>
          </el-table-column>
          <el-table-column label="计件金额" width="110" align="right">
            <template #default="{ row }"><b>¥{{ money(row.amount) }}</b></template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">{{ reportStatusLabel(row.status) }}</template>
          </el-table-column>
          <el-table-column label="报工组长" width="100">
            <template #default="{ row }">{{ row.leaderName || '—' }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        </el-table>

        <div class="detail-sub">发放记录</div>
        <el-table :data="detail.payments || []" border stripe size="small" empty-text="暂无发放记录">
          <el-table-column prop="batchNo" label="发放批次号" width="150" />
          <el-table-column label="发放金额" width="120" align="right">
            <template #default="{ row }">¥{{ money(row.amount) }}</template>
          </el-table-column>
          <el-table-column label="发放方式" width="110">
            <template #default="{ row }">{{ payMethodLabel(row.paymentMethod) }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">{{ Number(row.status) === 2 ? '已发放' : '待发放' }}</template>
          </el-table-column>
          <el-table-column label="发放时间" width="160">
            <template #default="{ row }">{{ row.paidAt || '—' }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        </el-table>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getFinanceWageOverview, saveFinanceWagePerformance,
  confirmFinanceWageBills, payFinanceWageBills, getFinanceWageWorkerDetail
} from '../api/financeWages'
import { hasPermission } from '../utils/auth'
import { PERMISSION_ACTION } from '../constants/business'

const canEditWage = computed(() => hasPermission('/finance?tab=finance-wage-bills', PERMISSION_ACTION.EDIT))
const canApproveWage = computed(() => hasPermission('/finance?tab=finance-wage-bills', PERMISSION_ACTION.APPROVE))

const loading = ref(false)
const saving = ref(false)
const cycleStart = ref('')
const cycles = ref([])
const management = ref([])
const workers = ref([])
const filters = reactive({ staffKeyword: '', orderNo: '' })
const hasActiveFilter = computed(() => Boolean(String(filters.staffKeyword || '').trim() || String(filters.orderNo || '').trim()))
function matchKeyword(row, keyword) {
  if (!keyword) return true
  return [row.staffCode, row.staffName].filter(Boolean).join(' ').toLowerCase().includes(keyword)
}
const filteredManagement = computed(() => {
  const keyword = String(filters.staffKeyword || '').trim().toLowerCase()
  return management.value.filter(row => matchKeyword(row, keyword))
})
const filteredWorkers = computed(() => {
  const keyword = String(filters.staffKeyword || '').trim().toLowerCase()
  const orderNo = String(filters.orderNo || '').trim().toLowerCase()
  return workers.value.filter(row => matchKeyword(row, keyword)
    && (!orderNo || String(row.orderNo || '').toLowerCase().includes(orderNo)))
})
function resetFilters() {
  filters.staffKeyword = ''
  filters.orderNo = ''
}
const summary = ref({})
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref({})

const statusTexts = {
  1: '待核对', 2: '待组长确认', 3: '待生产部审核', 4: '待财务核对', 5: '待老板批准',
  6: '待发放', 7: '已发放', 8: '驳回', 9: '作废'
}

const processStageTexts = { 1: '裁剪', 2: '缝制', 3: '剪线', 4: '整烫', 5: '包装' }
const reportStatusTexts = { 1: '待审批', 2: '已审批', 3: '已结算', 4: '驳回' }
const payMethodTexts = { 1: '银行代发', 2: '现金发放' }

function money(value) {
  return Number(value || 0).toFixed(2)
}

function num(value) {
  return Number(value || 0)
}

function statusLabel(status, billId) {
  if (!billId || status === null || status === undefined) return '未生成'
  return statusTexts[Number(status)] || '未知'
}

function statusTagType(status) {
  return { 1: 'warning', 2: 'warning', 3: 'warning', 4: 'warning', 5: 'warning', 6: 'primary', 7: 'success', 8: 'danger', 9: 'info' }[Number(status)] || 'info'
}

// 单据类型：1 月度结算（按月汇总报工） 2 订单结算（按订单汇总报工）。
function billTypeLabel(billType) {
  return Number(billType) === 2 ? '订单结算' : '月度结算'
}

function periodLabel(bill) {
  if (!bill?.period) return '—'
  return bill.periodEnd ? `${bill.period} ~ ${bill.periodEnd}` : bill.period
}

function processStageLabel(stage) {
  return processStageTexts[Number(stage)] || '—'
}

function reportStatusLabel(status) {
  return reportStatusTexts[Number(status)] || '—'
}

function payMethodLabel(method) {
  return payMethodTexts[Number(method)] || '—'
}

// 管理人员应发工资实时预览：基础工资 + 绩效 + 奖励 - 扣款。
function rowPayable(row) {
  return Number(row.baseSalary || 0) + Number(row.performance || 0)
    + Number(row.bonus || 0) - Number(row.deduct || 0)
}

function sumBy(data, getter) {
  return data.reduce((total, row) => total + Number(getter(row) || 0), 0)
}

function mgmtSummary({ columns, data }) {
  return columns.map((column, index) => {
    if (index === 0) return '合计'
    if (column.label === '基础工资') return '¥' + money(sumBy(data, row => row.baseSalary))
    if (column.label === '绩效') return '¥' + money(sumBy(data, row => row.performance))
    if (column.label === '应发工资') return '¥' + money(sumBy(data, row => rowPayable(row)))
    return ''
  })
}

function workerSummary({ columns, data }) {
  return columns.map((column, index) => {
    if (index === 0) return '合计'
    if (column.label === '计件数量') return String(num(sumBy(data, row => row.qtyTotal)))
    if (column.label === '计件工资') return '¥' + money(sumBy(data, row => row.amountPayable))
    return ''
  })
}

function reportSummary({ columns, data }) {
  return columns.map((column, index) => {
    if (index === 0) return '合计'
    if (column.label === '完成件数') return String(num(sumBy(data, row => row.qty)))
    if (column.label === '不合格') return String(num(sumBy(data, row => row.qtyReject)))
    if (column.label === '计件金额') return '¥' + money(sumBy(data, row => row.amount))
    return ''
  })
}

// 查看工人工资单明细：工资单信息 + 工资流水（报工明细）+ 发放记录。
async function openDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = {}
  try {
    const response = await getFinanceWageWorkerDetail(row.billId)
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '明细加载失败')
    detail.value = payload?.data || {}
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '明细加载失败')
    detailVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const response = await getFinanceWageOverview(cycleStart.value || undefined)
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '工资单加载失败')
    const data = payload?.data || {}
    cycleStart.value = data.cycle?.start || ''
    cycles.value = data.cycles || []
    management.value = (data.management || []).map(row => ({ ...row, performance: Number(row.performance || 0) }))
    workers.value = data.workers || []
    summary.value = data.summary || {}
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '工资单加载失败')
  } finally {
    loading.value = false
  }
}

async function savePerformance() {
  const items = management.value
    .filter(row => row.editable)
    .map(row => ({ staffId: row.staffId, performance: Number(row.performance || 0), remark: row.remark || '' }))
  if (!items.length) {
    ElMessage.warning('本期管理工资单都已核对或发放，没有可修改的绩效')
    return
  }
  saving.value = true
  try {
    const response = await saveFinanceWagePerformance({ cycleStart: cycleStart.value, items })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '保存失败')
    ElMessage.success(`绩效已保存，共 ${payload?.data?.saved || items.length} 人`)
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存绩效失败')
  } finally {
    saving.value = false
  }
}

async function confirmBill(row) {
  try {
    await ElMessageBox.confirm(
      `确认核对工资单「${row.billNo || row.staffName}」（应发 ¥${money(billAmount(row))}）？确认后进入待发放，绩效不能再改。`,
      '核对确认', { type: 'warning', confirmButtonText: '确认核对', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    const response = await confirmFinanceWageBills([row.billId])
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '核对失败')
    ElMessage.success('已核对确认，进入待发放')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '核对确认失败')
  }
}

async function payBill(row) {
  try {
    await ElMessageBox.confirm(
      `确认已向「${row.staffName}」发放工资 ¥${money(billAmount(row))}？确认后状态变为已发放。`,
      '确认发放', { type: 'warning', confirmButtonText: '确认发放', cancelButtonText: '取消' }
    )
  } catch {
    return
  }
  try {
    const response = await payFinanceWageBills([row.billId])
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '发放失败')
    ElMessage.success('已确认发放')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '确认发放失败')
  }
}

// 核对/发放弹窗里的金额：以工资单应发金额为准，没有工资单时按实时公式。
function billAmount(row) {
  if (row.billId && row.amountPayable !== null && row.amountPayable !== undefined) {
    return Number(row.amountPayable)
  }
  return rowPayable(row)
}

onMounted(load)
</script>

<style scoped>
.finance-wage-panel {
  min-height: 420px;
}

.toolbar-label {
  color: var(--el-text-color-regular);
  font-size: 13px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 14px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: var(--el-fill-color-lighter);
}

.stat-card.primary {
  border-color: var(--el-color-primary-light-7);
  background: var(--el-color-primary-light-9);
}

.stat-card.success {
  border-color: var(--el-color-success-light-7);
  background: var(--el-color-success-light-9);
}

.stat-label {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.stat-value {
  color: var(--el-text-color-primary);
  font-size: 20px;
  line-height: 1.2;
}

.stat-card small {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.section-card {
  margin-bottom: 14px;
}

.section-card :deep(.el-card__body) {
  padding: 14px;
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.section-title {
  display: block;
  color: var(--el-text-color-primary);
  font-size: 14px;
  font-weight: 700;
}

.section-sub {
  display: block;
  margin-top: 3px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.muted {
  color: var(--el-text-color-placeholder);
}

.detail-sub {
  margin: 16px 0 8px;
  color: var(--el-text-color-primary);
  font-size: 13px;
  font-weight: 700;
}

@media (max-width: 1100px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
