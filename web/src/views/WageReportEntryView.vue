<template>
  <section class="report-entry">
    <div class="page-heading">
      <div>
        <h1 class="page-title">每日报工录入</h1>
        <p class="page-desc">组长录入当天工人的工作量：先确定当日生产的订单，再选工序，系统按计划创建先后累计工序进度并自动计算计件工资。</p>
      </div>
      <el-button :loading="loading" @click="loadContext">刷新</el-button>
    </div>

    <el-card class="filter-card" shadow="never">
      <div class="filter-row">
        <div class="field">
          <label class="lbl">报工日期</label>
          <el-date-picker v-model="form.workDate" type="date" value-format="YYYY-MM-DD"
                          :disabled-date="disableFuture" style="width: 170px" />
        </div>
        <div class="field">
          <label class="lbl">生产订单</label>
          <el-select v-model="form.orderId" :disabled="lockedOrder" style="width: 280px"
                     placeholder="请选择当日生产的订单" @change="onOrderChange">
            <el-option v-for="order in orders" :key="order.orderId"
                       :label="order.orderNo + (order.qtyTotal ? ' · ' + order.qtyTotal + ' 件' : '')"
                       :value="order.orderId" />
          </el-select>
          <el-tag v-if="lockedOrder" type="success" effect="plain">只有一个订单，已自动确定</el-tag>
          <el-tag v-else-if="orders.length > 1 && !form.orderId" type="warning" effect="plain">
            有多个订单，请先确定当日生产的是哪个
          </el-tag>
        </div>
      </div>
      <el-alert v-if="!orders.length" type="warning" :closable="false" show-icon
                title="没有可报工的订单：请先下发生产计划（计划状态为待生产/生产中文才可报工）" />
    </el-card>

    <template v-if="form.orderId && currentOrder">
      <el-card class="stage-card" shadow="never">
        <div class="stage-row">
          <button v-for="stage in currentOrder.stages" :key="stage.processStage" type="button"
                  class="stage-btn" :class="{ active: form.processStage === stage.processStage }"
                  @click="selectStage(stage)">
            <span class="stage-name">{{ stage.stageName }}</span>
            <small>{{ num(stage.qtyDone) }} / {{ num(stage.qtyPlan) }} 件 · 剩 {{ num(stage.remainQty) }}</small>
          </button>
        </div>
      <el-alert v-if="activeStage && !activeStage.remainQty" type="error" :closable="false" show-icon
                :title="'这道工序已经没有可报量：' + num(activeStage.remainQty) + ' 件'" />
      </el-card>

      <el-card class="entry-card" shadow="never">
        <div class="entry-head">
          <span class="entry-title">工人当日工作量</span>
          <span class="entry-sub">
            预估单价 {{ money(activeStage?.price) }} 元/件
            <span v-if="!activeStage?.price">（未取到单价，提交后按款式工序价/工序基础价补齐）</span>
          </span>
        </div>
        <el-table :data="rows" size="small" border>
          <el-table-column label="#" type="index" width="46" />
          <el-table-column label="工人" min-width="180">
            <template #default="{ row }">
              <el-select v-model="row.staffId" filterable placeholder="选择工人" style="width: 100%">
                <el-option v-for="staff in staffOptions" :key="staff.id"
                           :label="staff.staffName + (staff.staffCode ? '（' + staff.staffCode + '）' : '')"
                           :value="staff.id" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="工序" min-width="190">
            <template #default="{ row }">
              <el-select v-model="row.planProcessId" filterable placeholder="选择工序" style="width: 100%">
                <el-option v-for="process in processOptions" :key="process.planProcessId"
                           :label="process.processName + '（' + process.prodPlanNo + ' · 剩 ' + num(process.remainQty) + '）'"
                           :value="process.planProcessId"
                           :disabled="Number(process.remainQty || 0) <= 0" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="完成件数" width="130">
            <template #default="{ row }">
              <el-input-number v-model="row.qty" :min="0" :precision="0" controls-position="right" style="width: 100%" />
            </template>
          </el-table-column>
          <el-table-column label="不合格" width="120">
            <template #default="{ row }">
              <el-input-number v-model="row.qtyReject" :min="0" :precision="0" controls-position="right" style="width: 100%" />
            </template>
          </el-table-column>
          <el-table-column label="单价（可空）" width="140">
            <template #default="{ row }">
              <el-input-number v-model="row.price" :min="0" :precision="4" controls-position="right"
                               placeholder="自动取价" style="width: 100%" />
            </template>
          </el-table-column>
          <el-table-column label="计件金额" width="130" align="right">
            <template #default="{ row }">{{ money(amountOf(row)) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="80" align="center">
            <template #default="{ $index }">
              <el-button link type="danger" @click="rows.splice($index, 1)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="entry-foot">
          <el-button @click="addRow">添加一行</el-button>
          <div class="totals">
            合计 <b>{{ num(totalQty) }}</b> 件 ·
            预计 <b>{{ money(totalAmount) }}</b> 元
          </div>
          <el-button type="primary" :loading="saving" @click="submit">提交报工</el-button>
        </div>
      </el-card>
    </template>

    <el-dialog v-model="resultVisible" title="报工已提交" width="640px">
      <div class="result-head">
        <div>批次号：<b>{{ result.reportNo }}</b></div>
        <div>合计：<b>{{ num(result.totalQty) }}</b> 件 · <b>{{ money(result.totalAmount) }}</b> 元</div>
      </div>
      <el-table :data="result.items" size="small" border max-height="320">
        <el-table-column prop="prodPlanNo" label="生产计划" width="150" />
        <el-table-column label="工序" min-width="120">
          <template #default="{ row }">{{ row.planProcessName || '整道工序' }}</template>
        </el-table-column>
        <el-table-column label="工人" width="110">
          <template #default="{ row }">{{ staffName(row.staffId) }}</template>
        </el-table-column>
        <el-table-column prop="qty" label="件数" width="80" />
        <el-table-column prop="price" label="单价" width="90" />
        <el-table-column label="金额" width="100" align="right">
          <template #default="{ row }">{{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="工序累计" width="130">
          <template #default="{ row }">{{ num(row.taskQtyDone) }} / {{ num(row.taskQtyPlan) }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button type="primary" @click="resultVisible = false">知道了</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getReportEntryContext, submitReportBatch } from '../api/wageReports'
import { loadLookupData } from '../api/lookups'

const loading = ref(false)
const saving = ref(false)
const resultVisible = ref(false)
const orders = ref([])
const staffOptions = ref([])
const defaultOrderId = ref(null)
const form = reactive({ workDate: today(), orderId: null, processStage: null })
const rows = ref([])
const result = reactive({ reportNo: '', totalQty: 0, totalAmount: 0, items: [] })

const lockedOrder = computed(() => !!defaultOrderId.value && orders.value.length === 1)
const currentOrder = computed(() => orders.value.find(x => x.orderId === form.orderId) || null)
const activeStage = computed(() => currentOrder.value?.stages?.find(x => x.processStage === form.processStage) || null)
// 当前大工序下所有计划的计划工序：报工只能从这里选。
const processOptions = computed(() => {
  if (!activeStage.value) return []
  const list = []
  for (const plan of activeStage.value.plans || []) {
    for (const process of plan.processes || []) list.push({ ...process, prodPlanNo: plan.prodPlanNo })
  }
  return list
})
const totalQty = computed(() => rows.value.reduce((sum, row) => sum + Number(row.qty || 0), 0))
const totalAmount = computed(() => rows.value.reduce((sum, row) => sum + amountOf(row), 0))

function today() {
  const now = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

function disableFuture(date) {
  return date.getTime() > Date.now()
}

function num(value) {
  const n = Number(value || 0)
  return Number.isInteger(n) ? String(n) : n.toFixed(2)
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

function staffName(id) {
  const staff = staffOptions.value.find(x => Number(x.id) === Number(id))
  return staff ? staff.staffName : '—'
}

function processOf(row) {
  return processOptions.value.find(x => x.planProcessId === row.planProcessId) || null
}

function amountOf(row) {
  const process = processOf(row)
  const picked = row.price != null && row.price !== ''
    ? Number(row.price)
    : Number(process?.price || activeStage.value?.price || 0)
  const qty = Math.max(0, Number(row.qty || 0) - Number(row.qtyReject || 0))
  return qty * picked
}

function defaultProcessId() {
  const list = processOptions.value.filter(x => Number(x.remainQty || 0) > 0)
  return list.length === 1 ? list[0].planProcessId : null
}

function addRow() {
  rows.value.push({ staffId: null, planProcessId: defaultProcessId(), qty: 0, qtyReject: 0, price: null })
}

function selectStage(stage) {
  form.processStage = stage.processStage
  rows.value = []
  addRow()
}

function onOrderChange() {
  form.processStage = null
  rows.value = []
  const order = currentOrder.value
  const first = order?.stages?.find(x => Number(x.remainQty || 0) > 0) || order?.stages?.[0]
  if (first) selectStage(first)
}

async function loadContext() {
  loading.value = true
  try {
    const response = await getReportEntryContext({})
    const data = response.data?.data || {}
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载报工上下文失败')
    orders.value = data.orders || []
    defaultOrderId.value = data.defaultOrderId || null
    if (defaultOrderId.value) {
      form.orderId = defaultOrderId.value
      const order = currentOrder.value
      const first = order?.stages?.find(x => Number(x.remainQty || 0) > 0) || order?.stages?.[0]
      if (first && !form.processStage) selectStage(first)
    } else if (form.orderId && !currentOrder.value) {
      form.orderId = null
      form.processStage = null
    }
    if (!rows.value.length) addRow()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载报工上下文失败')
  } finally {
    loading.value = false
  }
}

async function loadStaffOptions() {
  try {
    staffOptions.value = await loadLookupData('staffs')
  } catch {
    staffOptions.value = []
  }
}

async function submit() {
  if (!form.orderId) {
    ElMessage.warning('请先确定当日生产的订单')
    return
  }
  if (!form.processStage) {
    ElMessage.warning('请选择工序')
    return
  }
  const lines = rows.value
    .filter(row => row.staffId && Number(row.qty || 0) > 0)
    .map(row => ({
      staffId: row.staffId,
      planProcessId: row.planProcessId || null,
      qty: Number(row.qty || 0),
      qtyReject: Number(row.qtyReject || 0),
      price: row.price != null && row.price !== '' ? Number(row.price) : null
    }))
  if (!lines.length) {
    ElMessage.warning('请至少录入一名工人的完成件数')
    return
  }
  if (lines.some(line => !line.planProcessId)) {
    ElMessage.warning('请为每位工人选择工序（只能选当前订单该工序下的计划工序）')
    return
  }
  saving.value = true
  try {
    const response = await submitReportBatch({
      orderId: form.orderId,
      workDate: form.workDate,
      processStage: form.processStage,
      lines
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '提交失败')
    const data = response.data.data || {}
    result.reportNo = data.reportNo || ''
    result.totalQty = data.totalQty || 0
    result.totalAmount = data.totalAmount || 0
    result.items = data.items || []
    resultVisible.value = true
    ElMessage.success('报工已提交：' + (data.reportNo || ''))
    const stage = form.processStage
    rows.value = []
    addRow()
    await loadContext()
    if (stage) {
      const target = currentOrder.value?.stages?.find(x => x.processStage === stage)
      if (target) form.processStage = stage
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '提交报工失败')
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  await loadStaffOptions()
  await loadContext()
})
</script>

<style scoped>
.report-entry { padding: 0 4px 24px; }
.page-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 14px; }
.page-title { margin: 0; font-size: 22px; font-weight: 700; color: #0f172a; }
.page-desc { margin: 6px 0 0; color: #64748b; font-size: 13px; line-height: 1.6; }
.filter-card, .stage-card, .entry-card { margin-bottom: 14px; border-radius: 10px; }
.filter-row { display: flex; flex-wrap: wrap; gap: 18px; align-items: center; }
.field { display: flex; align-items: center; gap: 8px; }
.lbl { color: #475569; font-size: 13px; }
.stage-row { display: flex; flex-wrap: wrap; gap: 10px; }
.stage-btn { min-width: 150px; text-align: left; padding: 10px 12px; border-radius: 9px; border: 1px solid #dbe3ef; background: #fff; cursor: pointer; transition: all .15s; }
.stage-btn:hover { border-color: #93b4e8; }
.stage-btn.active { border-color: #2563eb; background: #eff6ff; box-shadow: 0 0 0 2px rgba(37, 99, 235, .12); }
.stage-name { display: block; font-size: 15px; font-weight: 600; color: #0f172a; }
.stage-btn small { color: #64748b; font-size: 12px; }
.entry-head { display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 10px; }
.entry-title { font-size: 14px; font-weight: 600; color: #0f172a; }
.entry-sub { font-size: 12px; color: #64748b; }
.entry-foot { display: flex; align-items: center; gap: 14px; margin-top: 12px; }
.totals { flex: 1; color: #475569; font-size: 13px; }
.totals b { color: #b45309; }
.result-head { display: flex; gap: 24px; margin-bottom: 10px; font-size: 13px; color: #475569; }
.result-head b { color: #0f172a; }
</style>
