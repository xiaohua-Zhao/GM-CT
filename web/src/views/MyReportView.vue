<template>
  <section class="my-report">
    <div class="page-heading">
      <div>
        <h1 class="page-title">我的报工</h1>
        <p class="page-desc">
          打开即是你的报工单：系统按你的组别带出本组在产计划与工序，填件数保存即提交，等组长确认后计入工资。
          如果选的是裁剪工序，页面会自动切到规格明细，保存的同时生成裁片包和二维码标签。
        </p>
      </div>
      <div class="heading-right">
        <el-tag v-if="needFixCount" type="danger" effect="dark">有 {{ needFixCount }} 条被退回，请修改重报</el-tag>
        <el-button :loading="loading" @click="reload">刷新</el-button>
      </div>
    </div>

    <el-card class="me-card" shadow="never">
      <div class="me-row">
        <div class="me-item"><span class="me-lbl">报工人</span><b>{{ ctx.staffName || '—' }}</b></div>
        <div class="me-item"><span class="me-lbl">组别</span><b>{{ ctx.deptName || '—' }}</b></div>
        <div class="me-item"><span class="me-lbl">角色</span><b>{{ roleText }}</b></div>
        <div class="me-item"><span class="me-lbl">本阶段工序</span><b>{{ processOptions.length }}</b> 道</div>
      </div>
    </el-card>

    <el-card class="form-card" shadow="never">
      <div class="entry-head">
        <span class="entry-title">填写本次报工</span>
        <span class="entry-sub">
          {{ isCutProcess ? '裁剪工序：填写规格和件数，保存后生成裁片包' : '保存后状态为「待确认」，组长确认后才推进进度、计入工资' }}
        </span>
      </div>

      <div class="exec-hint" v-if="planOptions.length">
          <span class="exec-label">当日在做</span>
          <b>{{ planOptions.length === 1 ? planLabel(planOptions[0]) : planOptions.length + ' 个订单可选' }}</b>
        </div>

      <el-form label-width="92px" class="entry-form">
        <div class="form-grid">
          <el-form-item label="报工日期">
            <el-date-picker v-model="form.workDate" type="date" value-format="YYYY-MM-DD"
                            :disabled-date="disableFuture" style="width: 100%" />
          </el-form-item>
          <el-form-item label="流程工序">
            <el-select v-if="canSwitchStage" v-model="stageFilter" placeholder="选择流程工序"
                       style="width: 100%" @change="onStageChange">
              <el-option v-for="stage in stageOptions" :key="stage.value"
                         :label="stageOptionLabel(stage)" :value="stage.value" />
            </el-select>
            <div v-else class="locked-box">{{ stageText(stageFilter) || '—' }}</div>
          </el-form-item>
          <el-form-item label="生产订单">
            <el-select v-if="canSwitchStage || planOptions.length > 1" v-model="form.prodPlanId" filterable
                       placeholder="只显示该流程工序下的在产计划" style="width: 100%" @change="onPlanChange">
              <el-option v-for="plan in planOptions" :key="plan.prodPlanId"
                         :label="planLabel(plan)" :value="plan.prodPlanId" />
            </el-select>
            <div v-else class="locked-box">{{ currentPlan ? planLabel(currentPlan) : '本组暂无在产计划' }}</div>
          </el-form-item>
          <el-form-item label="工序">
            <el-select v-if="canSwitchStage || processOptions.length > 1" v-model="form.planProcessId"
                       filterable placeholder="选择工序" style="width: 100%"
                       :disabled="!processOptions.length" @change="onProcessChange">
              <el-option v-for="process in processOptions" :key="process.planProcessId"
                         :label="processLabel(process)" :value="process.planProcessId"
                         :disabled="!isCutStage(process.processStage) && Number(process.remainQty || 0) <= 0" />
            </el-select>
            <div v-else class="locked-box">{{ currentProcess?.processName || '本组暂无该阶段工序' }}</div>
          </el-form-item>
          <el-form-item label="工序单价">
            <div class="price-box">
              <b>{{ money(currentProcess?.price) }}</b> 元/件
              <el-tag v-if="isCutProcess" size="small" type="warning" effect="plain" class="cut-flag">裁剪工序</el-tag>
            </div>
          </el-form-item>

          <template v-if="isCutProcess">
            <el-form-item label="床次">
              <el-input v-model="cutForm.bedNo" placeholder="按当天顺序自动编号，可手改" />
            </el-form-item>
            <el-form-item label="部位">
              <el-input v-model="cutForm.partName" placeholder="如 上衣 / 裤子 / 前片" />
            </el-form-item>
            <el-form-item label="颜色">
              <el-input v-model="cutForm.color" placeholder="从订单带出，可修改" />
            </el-form-item>
            <el-form-item label="款式">
              <div class="plain-box">{{ cutPlan?.styleCode || '—' }} {{ cutPlan?.styleName || '' }}</div>
            </el-form-item>
          </template>

          <template v-else>
            <el-form-item label="本次件数">
              <el-input-number v-model="form.qty" :min="0" :precision="0" controls-position="right"
                               style="width: 100%" />
            </el-form-item>
            <el-form-item label="不合格数">
              <el-input-number v-model="form.qtyReject" :min="0" :precision="0" controls-position="right"
                               style="width: 100%" />
            </el-form-item>
            <el-form-item label="订单件数">
              <div class="plain-box">{{ num(currentPlan?.prodQty) }} 件 · 本工序剩 {{ num(currentProcess?.remainQty) }} 件</div>
            </el-form-item>
            <el-form-item label="预计工资">
              <div class="price-box amount"><b>{{ money(amount) }}</b> 元</div>
            </el-form-item>
          </template>
        </div>

        <el-alert v-if="stageFilter && !processOptions.length" type="warning" :closable="false" show-icon class="stage-empty"
                  :title="`本组当前没有「${stageText(stageFilter)}」阶段的在产工序，请先在生产计划里补充，或换一个流程工序`" />

        <div v-if="isCutProcess" class="cut-block">
          <div class="cut-head">
            <span class="cut-title">规格明细</span>
            <el-button type="primary" link @click="addLine">+ 增加一行</el-button>
          </div>
          <div v-for="(line, index) in lines" :key="index" class="cut-line">
            <span class="cut-idx">{{ index + 1 }}</span>
            <el-select v-model="line.sizeCode" filterable allow-create default-first-option
                       placeholder="规格，可直接输入新规格" class="cut-size">
              <el-option v-for="size in sizeOptions" :key="size" :label="size" :value="size" />
            </el-select>
            <el-input-number v-model="line.qty" :min="0" :precision="0" controls-position="right"
                             placeholder="件数" class="cut-qty" />
            <el-button link type="danger" :disabled="lines.length <= 1" @click="removeLine(index)">删除</el-button>
          </div>
          <p class="cut-tip">
            一行生成一个裁片包；新规格直接输入即可，下次下拉里就有了。床次默认按当天该组顺序排。
          </p>
        </div>

        <el-form-item label="备注">
          <el-input v-model="form.remark" maxlength="200" show-word-limit placeholder="选填，例如更换机台、返工说明、配比说明" />
        </el-form-item>
      </el-form>

      <div class="entry-foot">
        <span v-if="isCutProcess" class="tip">
          共 <b>{{ lines.length }}</b> 行，合计 <b>{{ num(cutTotalQty) }}</b> 件，
          预计计件 <b>{{ money(cutAmount) }}</b> 元
        </span>
        <span v-else class="tip">
          合计 <b>{{ num(form.qty) }}</b> 件，其中不合格 <b>{{ num(form.qtyReject) }}</b> 件，
          预计计件 <b>{{ money(amount) }}</b> 元
        </span>
        <el-button type="primary" :loading="saving" :disabled="!canSubmit" @click="submit">
          {{ isCutProcess ? '保存并生成裁片包' : '保存报工' }}
        </el-button>
      </div>

      <el-alert v-if="!ctx.plans || !ctx.plans.length" type="warning" :closable="false" show-icon
                title="你的组别当前没有在产计划：请确认生产计划已下达到本组（状态为待生产/生产中）" />
    </el-card>

    <el-card class="history-card" shadow="never">
      <div class="entry-head">
        <span class="entry-title">我的报工记录</span>
        <div class="history-filter">
          <el-date-picker v-model="historyDate" type="daterange" value-format="YYYY-MM-DD"
                          start-placeholder="开始日期" end-placeholder="结束日期" style="width: 250px"
                          @change="loadHistory(1)" />
          <el-button :loading="historyLoading" @click="loadHistory(1)">查询</el-button>
        </div>
      </div>
      <el-table :data="history.records" size="small" border v-loading="historyLoading">
        <el-table-column prop="workDate" label="日期" width="110" />
        <el-table-column prop="reportNo" label="报工单号" min-width="160" />
        <el-table-column label="工序" width="100">
          <template #default="{ row }">{{ stageText(row.processStage) }}</template>
        </el-table-column>
        <el-table-column label="件数" width="90" align="right">
          <template #default="{ row }">{{ num(row.qty) }}</template>
        </el-table-column>
        <el-table-column label="不合格" width="90" align="right">
          <template #default="{ row }">{{ num(row.qtyReject) }}</template>
        </el-table-column>
        <el-table-column label="单价" width="100" align="right">
          <template #default="{ row }">{{ money(row.price) }}</template>
        </el-table-column>
        <el-table-column label="金额" width="110" align="right">
          <template #default="{ row }">{{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="plain" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注/退回原因" min-width="160" show-overflow-tooltip />
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="history.total"
                       :page-size="history.size" :current-page="history.current"
                       @current-change="loadHistory" />
      </div>
    </el-card>

    <el-dialog v-model="resultVisible" title="已生成裁片包" width="760px" :close-on-click-modal="false">
      <div class="result-head">
        <div><span>报工单号</span><b>{{ result.reportNo }}</b></div>
        <div><span>床次</span><b>{{ result.bedNo }}</b></div>
        <div><span>合计</span><b>{{ num(result.totalQty) }}</b> 件</div>
        <div><span>计件</span><b>{{ money(result.totalAmount) }}</b> 元</div>
      </div>
      <div class="result-grid">
        <div v-for="pkg in result.packages" :key="pkg.id" class="pkg-cell">
          <img v-if="pkg.qrImage" :src="pkg.qrImage" alt="二维码" class="pkg-qr" />
          <div class="pkg-info">
            <div class="pkg-no">{{ pkg.packageNo }}</div>
            <div class="pkg-size">规格 {{ pkg.sizeCode || '—' }} · {{ num(pkg.qty) }} 件</div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="goPackages">裁片包目录</el-button>
        <el-button @click="resultVisible = false">关闭</el-button>
        <el-button type="primary" @click="printLabels">打印标签</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'
import { getMyReportContext, getMyReportHistory, submitMyReport } from '../api/wageReports'
import { getCutReportContext, submitCutReport } from '../api/cutPackages'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const historyLoading = ref(false)
const ctx = reactive({ staffId: null, staffName: '', staffCode: '', deptId: null, deptName: '', role: '', canAudit: false, rejectedCount: 0, plans: [] })
const form = reactive({ workDate: today(), prodPlanId: null, planProcessId: null, qty: 0, qtyReject: 0, remark: '' })
const history = reactive({ records: [], total: 0, current: 1, size: 10 })
const historyDate = ref(null)

// 裁剪模式专用：从裁片包上下文里取规格、床次与款式信息。
const cutCtx = reactive({ sizes: [], bedNo: '', plans: [] })
const cutForm = reactive({ bedNo: '', partName: '', color: '' })
const lines = ref([{ sizeCode: '', qty: null }])
const resultVisible = ref(false)
const result = reactive({ reportNo: '', bedNo: '', totalQty: 0, totalAmount: 0, packages: [] })

const STAGE_LABEL = { 1: '裁剪', 2: '车缝', 3: '锁钉', 4: '整烫', 5: '包装', 6: '质检' }
const STATUS_LABEL = { 1: '待确认', 2: '已确认', 3: '已结算', 4: '已退回' }

const roleText = computed(() => ({ PROD: '生产部负责人', LEADER: '组长', WORKER: '组员' }[ctx.role] || '组员'))
const currentPlan = computed(() => (ctx.plans || []).find(x => x.prodPlanId === form.prodPlanId) || null)
// 订单下拉只列「有该流程工序」的在产计划：组长当天一般只有一个，等于当日执行的订单。
const planOptions = computed(() => {
  const stage = Number(stageFilter.value)
  const plans = ctx.plans || []
  if (!stage) return plans
  return plans.filter(plan => (plan.processes || []).some(p => Number(p.processStage) === stage))
})
// 流程工序（大工序）：组长与生产部负责人可切换，便于测试与补录；普通工人固定为计划的流程工序。
const stageOptions = [
  { value: 1, label: '裁剪' },
  { value: 2, label: '车缝' },
  { value: 3, label: '剪线' },
  { value: 4, label: '整烫' },
  { value: 5, label: '包装' },
  { value: 6, label: '质检' }
]
const stageFilter = ref(null)
const canSwitchStage = computed(() => ctx.canAudit === true || ctx.role === 'PROD')
const allProcessOptions = computed(() => currentPlan.value?.processes || [])
const processOptions = computed(() => {
  const stage = Number(stageFilter.value)
  if (!stage) return allProcessOptions.value
  return allProcessOptions.value.filter(process => Number(process.processStage) === stage)
})
const currentProcess = computed(() => processOptions.value.find(x => x.planProcessId === form.planProcessId) || null)
const needFixCount = computed(() => Number(ctx.rejectedCount || 0))
// 只有「裁剪」这道大工序才走规格明细并生成裁片包。
const isCutProcess = computed(() => isCutStage(currentProcess.value?.processStage))
const cutPlan = computed(() => (cutCtx.plans || []).find(x => x.prodPlanId === form.prodPlanId) || null)
const sizeOptions = computed(() => {
  const set = new Set()
  ;(cutCtx.sizes || []).forEach(x => x && set.add(x))
  ;(cutPlan.value?.sizeOptions || []).forEach(x => x && set.add(x))
  lines.value.forEach(line => line.sizeCode && set.add(line.sizeCode))
  return [...set]
})

const amount = computed(() => {
  const qty = Math.max(0, Number(form.qty || 0) - Number(form.qtyReject || 0))
  return qty * Number(currentProcess.value?.price || 0)
})
const cutTotalQty = computed(() => lines.value.reduce((sum, line) => sum + Number(line.qty || 0), 0))
const cutAmount = computed(() => cutTotalQty.value * Number(currentProcess.value?.price || 0))
const canSubmit = computed(() => {
  if (!form.planProcessId) return false
  if (isCutProcess.value) return lines.value.some(line => Number(line.qty || 0) > 0)
  return Number(form.qty || 0) > 0
})

function isCutStage(stage) {
  return Number(stage) === 1
}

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

function stageText(stage) {
  return STAGE_LABEL[Number(stage)] || '—'
}

function statusText(status) {
  return STATUS_LABEL[Number(status)] || '—'
}

function statusType(status) {
  return { 1: 'warning', 2: 'success', 3: 'info', 4: 'danger' }[Number(status)] || 'info'
}

function planLabel(plan) {
  const order = plan.orderNo || plan.orderName || '未关联订单'
  return `${order} · ${plan.prodPlanNo} · ${stageText(plan.processStage)} · ${num(plan.prodQty)} 件`
}

function processLabel(process) {
  const suffix = isCutStage(process.processStage)
    ? '裁剪 · 进入规格明细'
    : `剩 ${num(process.remainQty)} 件`
  return `${process.processName} · ${suffix} · ${money(process.price)} 元/件`
}

function addLine() {
  lines.value.push({ sizeCode: '', qty: null })
}

function removeLine(index) {
  if (lines.value.length <= 1) return
  lines.value.splice(index, 1)
}

function stageOptionLabel(stage) {
  const count = (ctx.plans || []).reduce((sum, plan) =>
    sum + (plan.processes || []).filter(process => Number(process.processStage) === stage.value).length, 0)
  return count ? `${stage.label}（${count} 道）` : `${stage.label}（本组无）`
}

// 手动换订单：如果该订单没有当前流程工序，就把流程工序切到该订单自己的阶段。
function onPlanChange() {
  const plan = currentPlan.value
  const stages = [...new Set((plan?.processes || []).map(process => Number(process.processStage)))]
  if (!stages.includes(Number(stageFilter.value))) {
    stageFilter.value = plan?.prodProcess && stages.includes(Number(plan.prodProcess))
      ? Number(plan.prodProcess)
      : (stages[0] || 1)
  }
  selectFirstProcess()
}

// 换流程工序：订单一并收窄到该阶段有工序的计划，并自动选第一个订单。
function onStageChange() {
  if (!planOptions.value.some(plan => plan.prodPlanId === form.prodPlanId)) {
    form.prodPlanId = planOptions.value[0]?.prodPlanId || null
  }
  selectFirstProcess()
}

// 自动选中该阶段第一道可报的工序，工人不用挑。
function selectFirstProcess() {
  form.planProcessId = null
  const list = processOptions.value
  const first = list.find(x => isCutStage(x.processStage) || Number(x.remainQty || 0) > 0) || list[0]
  if (first) form.planProcessId = first.planProcessId
  onProcessChange()
}

// 切到裁剪工序时把床次、部位、颜色按上次的记录带出来，工人不用再想。
function onProcessChange() {
  if (!isCutProcess.value) return
  const plan = cutPlan.value
  cutForm.bedNo = cutCtx.bedNo || ''
  cutForm.partName = plan?.partName || ''
  cutForm.color = plan?.color || ''
}

async function loadContext() {
  loading.value = true
  try {
    const response = await getMyReportContext()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载我的报工失败')
    const data = response.data?.data || {}
    Object.assign(ctx, {
      staffId: data.staffId,
      staffName: data.staffName,
      staffCode: data.staffCode,
      deptId: data.deptId,
      deptName: data.deptName,
      role: data.role,
      canAudit: data.canAudit,
      rejectedCount: data.rejectedCount || 0,
      plans: data.plans || []
    })
    // 默认订单：优先选还有余量的计划；流程工序取该计划自己的阶段，多数情况就只剩一个订单。
    if (!currentPlan.value) {
      const plan = ctx.plans.find(x => (x.processes || []).some(p => Number(p.remainQty || 0) > 0)) || ctx.plans[0]
      if (plan) {
        form.prodPlanId = plan.prodPlanId
        const stages = [...new Set((plan.processes || []).map(p => Number(p.processStage)))]
        stageFilter.value = plan.prodProcess && stages.includes(Number(plan.prodProcess))
          ? Number(plan.prodProcess)
          : (stages[0] || 1)
      }
    }
    if (currentPlan.value && !form.planProcessId) {
      selectFirstProcess()
    }
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载我的报工失败')
  } finally {
    loading.value = false
  }
}

// 只有本组存在裁剪工序时才请求裁片包上下文，普通组不多打一次接口。
async function loadCutContext() {
  const hasCut = (ctx.plans || []).some(plan => (plan.processes || []).some(p => isCutStage(p.processStage)))
  if (!hasCut) return
  try {
    const response = await getCutReportContext()
    if (response.data?.code !== 0) return
    const data = response.data?.data || {}
    cutCtx.sizes = data.sizes || []
    cutCtx.bedNo = data.bedNo || ''
    cutCtx.plans = data.plans || []
    if (isCutProcess.value) onProcessChange()
  } catch {
    // 裁剪上下文失败不影响普通报工，静默跳过。
  }
}

async function loadHistory(page = 1) {
  historyLoading.value = true
  try {
    const params = { current: page, size: history.size }
    if (Array.isArray(historyDate.value) && historyDate.value.length === 2) {
      params.dateFrom = historyDate.value[0]
      params.dateTo = historyDate.value[1]
    }
    const response = await getMyReportHistory(params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载历史报工失败')
    const pageData = response.data?.data || {}
    history.records = pageData.records || []
    history.total = Number(pageData.total || 0)
    history.current = Number(pageData.current || page)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载历史报工失败')
  } finally {
    historyLoading.value = false
  }
}

async function reload() {
  await loadContext()
  await loadCutContext()
  await loadHistory(1)
}

async function submit() {
  if (!canSubmit.value) {
    ElMessage.warning(isCutProcess.value ? '请至少填写一行件数' : '请选择工序并填写本次件数')
    return
  }
  if (isCutProcess.value) {
    await submitCut()
    return
  }
  const process = currentProcess.value
  if (process && Number(form.qty || 0) > Number(process.remainQty || 0)) {
    ElMessage.warning(`本次件数超过可报余量（剩 ${num(process.remainQty)} 件）`)
    return
  }
  saving.value = true
  try {
    const response = await submitMyReport({
      prodPlanId: form.prodPlanId,
      planProcessId: form.planProcessId,
      workDate: form.workDate,
      qty: Number(form.qty || 0),
      qtyReject: Number(form.qtyReject || 0),
      remark: form.remark
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success('已保存，等待组长确认')
    form.qty = 0
    form.qtyReject = 0
    form.remark = ''
    await reload()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存报工失败')
  } finally {
    saving.value = false
  }
}

// 裁剪工序：多行规格一起提交，后端每行生成一个报工与一个裁片包。
async function submitCut() {
  const rows = lines.value
    .filter(line => Number(line.qty || 0) > 0)
    .map(line => ({ sizeCode: (line.sizeCode || '').trim() || null, qty: Number(line.qty || 0) }))
  if (!rows.length) {
    ElMessage.warning('请填写件数')
    return
  }
  saving.value = true
  try {
    const response = await submitCutReport({
      prodPlanId: form.prodPlanId,
      planProcessId: form.planProcessId,
      workDate: form.workDate,
      bedNo: cutForm.bedNo,
      partName: cutForm.partName,
      color: cutForm.color,
      remark: form.remark,
      lines: rows
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    const data = response.data?.data || {}
    await showResult(data)
    ElMessage.success(`已生成 ${(data.packages || []).length} 个裁片包`)
    lines.value = [{ sizeCode: '', qty: null }]
    form.remark = ''
    await reload()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存裁剪报工失败')
  } finally {
    saving.value = false
  }
}

async function showResult(data) {
  result.reportNo = data.reportNo || ''
  result.bedNo = data.bedNo || ''
  result.totalQty = data.totalQty || 0
  result.totalAmount = data.totalAmount || 0
  result.packages = (data.packages || []).map(pkg => ({ ...pkg, qrImage: '' }))
  resultVisible.value = true
  for (const pkg of result.packages) {
    try {
      pkg.qrImage = await QRCode.toDataURL(pkg.qrUrl, { width: 320, margin: 1 })
    } catch {
      pkg.qrImage = ''
    }
  }
}

function printLabels() {
  const ids = result.packages.map(pkg => pkg.id)
  if (!ids.length) return
  const target = router.resolve({ name: 'cut-package-labels', query: { ids: ids.join(',') } })
  window.open(target.href, '_blank')
}

function goPackages() {
  resultVisible.value = false
  router.push('/production/cut-packages')
}

onMounted(async () => {
  await loadContext()
  await loadCutContext()
  await loadHistory(1)
})
</script>

<style scoped>
.my-report { padding: 0 4px 24px; }
.page-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 14px; }
.page-title { margin: 0; font-size: 22px; font-weight: 700; color: #0f172a; }
.page-desc { margin: 6px 0 0; color: #64748b; font-size: 13px; line-height: 1.6; max-width: 760px; }
.heading-right { display: flex; align-items: center; gap: 10px; }
.me-card, .form-card, .history-card { margin-bottom: 14px; border-radius: 10px; }
.me-row { display: flex; flex-wrap: wrap; gap: 28px; }
.me-item { font-size: 14px; color: #0f172a; }
.me-lbl { color: #64748b; margin-right: 8px; font-size: 13px; }
.entry-head { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; margin-bottom: 12px; }
.entry-title { font-size: 15px; font-weight: 600; color: #0f172a; }
.entry-sub { font-size: 12px; color: #64748b; }
.form-grid { display: grid; grid-template-columns: repeat(2, minmax(280px, 1fr)); gap: 0 24px; }
.price-box { font-size: 14px; color: #b45309; }
.price-box.amount { font-size: 18px; font-weight: 700; color: #c2410c; }
.cut-flag { margin-left: 8px; }
.plain-box { font-size: 13px; color: #475569; }
.locked-box { display: flex; align-items: center; min-height: 34px; padding: 0 10px; border: 1px solid #e8eef5; border-radius: 6px; background: #f6f9fc; color: #1f2a44; font-size: 13px; }
.cut-block { margin: 4px 0 14px; padding: 12px 14px; border: 1px solid #e6edf5; border-radius: 10px; background: #f8fbfe; }
.stage-empty { margin: 0 0 12px; }
.exec-hint { display: flex; align-items: center; gap: 8px; margin: 0 0 12px; padding: 8px 12px; border-radius: 8px; background: #eef6ff; border: 1px solid #dbe9f8; font-size: 13px; color: #1f3a5f; }
.exec-label { flex: none; padding: 1px 7px; border-radius: 4px; background: #1f3a5f; color: #fff; font-size: 11px; letter-spacing: .5px; }
.cut-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.cut-title { font-size: 14px; font-weight: 600; color: #0f172a; }
.cut-line { display: grid; grid-template-columns: 28px minmax(160px, 1.4fr) minmax(120px, 1fr) 52px; gap: 10px; align-items: center; margin-bottom: 8px; }
.cut-idx { display: grid; place-items: center; height: 32px; border-radius: 6px; background: #eaf3fd; color: #3a6f9e; font-size: 13px; }
.cut-size, .cut-qty { width: 100%; }
.cut-tip { margin: 4px 0 0; font-size: 12px; color: #8a94a6; line-height: 1.6; }
.entry-foot { display: flex; align-items: center; justify-content: space-between; gap: 14px; padding-top: 10px; border-top: 1px dashed #e2e8f0; margin-top: 4px; }
.tip { font-size: 13px; color: #475569; }
.tip b { color: #b45309; }
.history-filter { display: flex; align-items: center; gap: 10px; }
.pager { display: flex; justify-content: flex-end; margin-top: 10px; }
.result-head { display: flex; flex-wrap: wrap; gap: 22px; padding: 8px 12px; margin-bottom: 12px; border-radius: 8px; background: #f6f9fc; font-size: 13px; color: #0f172a; }
.result-head span { color: #64748b; margin-right: 6px; }
.result-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(210px, 1fr)); gap: 12px; max-height: 52vh; overflow-y: auto; }
.pkg-cell { display: flex; align-items: center; gap: 10px; padding: 10px; border: 1px solid #e6edf5; border-radius: 8px; background: #fff; }
.pkg-qr { width: 92px; height: 92px; }
.pkg-no { font-size: 13px; font-weight: 700; color: #0f172a; word-break: break-all; }
.pkg-size { margin-top: 4px; font-size: 12px; color: #64748b; }
@media (max-width: 860px) {
  .form-grid { grid-template-columns: 1fr; }
  .cut-line { grid-template-columns: 26px 1fr 96px 48px; }
  .page-heading { flex-direction: column; }
}
</style>