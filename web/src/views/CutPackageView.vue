<template>
  <section class="cut-package">
    <div class="page-heading">
      <div>
        <h1 class="page-title">裁片包</h1>
        <p class="page-desc">
          每一行都是裁剪报工生成的一个包，包号即二维码。待领用的包可以拆分、可以打印标签，下一道工序扫码领料后状态自动推进。
        </p>
      </div>
      <div class="heading-right">
        <el-button :disabled="!selection.length" @click="printSelected">打印标签</el-button>
        <el-button type="primary" :disabled="!canSplit" @click="openSplit">拆分</el-button>
      </div>
    </div>

    <el-card class="filter-card" shadow="never">
      <div class="filter-row">
        <el-input v-model="query.keyword" placeholder="包号 / 款号 / 订单号 / 床次" clearable style="width: 220px"
                  @keyup.enter="search" />
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD"
                        start-placeholder="开始日期" end-placeholder="结束日期" style="width: 250px" />
        <el-button type="primary" :loading="loading" @click="search">查询</el-button>
        <el-button :loading="loading" @click="reset">重置</el-button>
      </div>
    </el-card>

    <el-card class="table-card" shadow="never">
      <el-table :data="rows" border size="small" v-loading="loading" @selection-change="onSelectionChange">
        <el-table-column type="selection" width="44" :selectable="row => Number(row.status) === 1" />
        <el-table-column prop="packageNo" label="包号" min-width="150" />
        <el-table-column prop="orderNo" label="订单号" min-width="130">
          <template #default="{ row }">{{ row.orderNo || '—' }}</template>
        </el-table-column>
        <el-table-column label="款号/款名" min-width="160">
          <template #default="{ row }">
            {{ row.styleCode || '—' }}
            <span class="sub">{{ row.styleName || '' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="color" label="颜色" width="90">
          <template #default="{ row }">{{ row.color || '—' }}</template>
        </el-table-column>
        <el-table-column prop="partName" label="部位" width="90" />
        <el-table-column prop="sizeCode" label="规格" width="80" />
        <el-table-column label="件数" width="80" align="right">
          <template #default="{ row }">{{ num(row.qty) }}</template>
        </el-table-column>
        <el-table-column prop="bedNo" label="床次" width="76" />
        <el-table-column prop="workDate" label="裁剪日期" width="110" />
        <el-table-column prop="cutterName" label="裁剪人" width="96" />
        <el-table-column label="状态" width="94" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="plain" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="showQr(row)">二维码</el-button>
            <el-button link type="primary" @click="printOne(row)">打印</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total"
                       :page-size="query.size" :current-page="query.current" @current-change="loadPage" />
      </div>
    </el-card>

    <el-dialog v-model="splitVisible" title="拆分裁片包" width="560px" :close-on-click-modal="false">
      <div class="split-info">
        <div><span>选中包</span><b>{{ selection.length }}</b> 个</div>
        <div><span>原合计</span><b>{{ num(splitTotal) }}</b> 件</div>
        <div><span>规格</span><b>{{ selection[0]?.sizeCode || '—' }}</b></div>
        <div><span>颜色</span><b>{{ selection[0]?.color || '—' }}</b></div>
      </div>
      <el-alert type="info" :closable="false" show-icon class="split-tip"
                title="只能拆分同款、同部位、同规格的待领用包；拆分不改工资，原包作废并记录溯源。" />

      <el-form label-width="82px" class="split-form">
        <el-form-item label="拆分方式">
          <el-radio-group v-model="splitForm.mode" @change="resetParts">
            <el-radio-button value="AVG">平均拆</el-radio-button>
            <el-radio-button value="CUSTOM">自定义拆</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="拆成几份">
          <el-input-number v-model="splitForm.partCount" :min="2" :max="Math.max(2, splitTotal)"
                           :precision="0" controls-position="right" @change="resetParts" />
          <span class="split-hint">平均拆时余数依次分给前几份</span>
        </el-form-item>
        <el-form-item v-if="splitForm.mode === 'CUSTOM'" label="每份件数">
          <div class="parts-grid">
            <el-input-number v-for="(part, index) in splitForm.qtys" :key="index" v-model="splitForm.qtys[index]"
                             :min="1" :precision="0" controls-position="right" size="small" />
          </div>
        </el-form-item>
        <el-form-item label="合计校验">
          <span :class="['split-check', { bad: customSum !== splitTotal }]">
            当前合计 {{ num(customSum) }} 件 / 原 {{ num(splitTotal) }} 件
          </span>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="splitVisible = false">取消</el-button>
        <el-button type="primary" :loading="splitting" @click="doSplit">确认拆分</el-button>
      </template>
    </el-dialog>

    <RowQrDialog v-model="qrVisible" :title="qrTitle" :rows="qrRows" :payload="qrPayload" />
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import RowQrDialog from '../components/RowQrDialog.vue'
import { getCutPackagePage, splitCutPackages } from '../api/cutPackages'

const router = useRouter()
const loading = ref(false)
const splitting = ref(false)
const rows = ref([])
const total = ref(0)
const selection = ref([])
const dateRange = ref(null)
const query = reactive({ current: 1, size: 20, keyword: '', status: null })

const splitVisible = ref(false)
const splitForm = reactive({ mode: 'AVG', partCount: 2, qtys: [] })

const qrVisible = ref(false)
const qrTitle = ref('')
const qrPayload = ref('')
const qrRows = ref([])

const statusOptions = [
  { value: 1, label: '待领用' },
  { value: 2, label: '已领用' },
  { value: 3, label: '已完工' },
  { value: 4, label: '已作废' }
]
const STATUS_LABEL = { 1: '待领用', 2: '已领用', 3: '已完工', 4: '已作废' }

const splitTotal = computed(() => selection.value.reduce((sum, row) => sum + Number(row.qty || 0), 0))
const canSplit = computed(() => selection.value.length > 0 && selection.value.every(row => Number(row.status) === 1))
const customSum = computed(() => splitForm.qtys.reduce((sum, qty) => sum + Number(qty || 0), 0))

function num(value) {
  const n = Number(value || 0)
  return Number.isInteger(n) ? String(n) : n.toFixed(2)
}

function statusText(status) {
  return STATUS_LABEL[Number(status)] || '—'
}

function statusType(status) {
  return { 1: 'warning', 2: 'primary', 3: 'success', 4: 'info' }[Number(status)] || 'info'
}

async function loadPage(page = query.current) {
  query.current = page
  loading.value = true
  try {
    const params = { current: query.current, size: query.size }
    if (query.keyword) params.keyword = query.keyword.trim()
    if (query.status) params.status = query.status
    if (Array.isArray(dateRange.value) && dateRange.value.length === 2) {
      params.dateFrom = dateRange.value[0]
      params.dateTo = dateRange.value[1]
    }
    const response = await getCutPackagePage(params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载裁片包失败')
    const data = response.data?.data || {}
    rows.value = data.records || []
    total.value = Number(data.total || 0)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载裁片包失败')
  } finally {
    loading.value = false
  }
}

function search() {
  loadPage(1)
}

function reset() {
  query.keyword = ''
  query.status = null
  dateRange.value = null
  loadPage(1)
}

function onSelectionChange(list) {
  selection.value = list
}

function showQr(row) {
  qrTitle.value = row.packageNo
  qrPayload.value = row.qrUrl || row.packageNo
  qrRows.value = [
    { label: '包号', value: row.packageNo },
    { label: '订单号', value: row.orderNo },
    { label: '款号', value: row.styleCode },
    { label: '颜色', value: row.color },
    { label: '部位', value: row.partName },
    { label: '规格', value: row.sizeCode },
    { label: '件数', value: num(row.qty) },
    { label: '床次', value: row.bedNo },
    { label: '裁剪日期', value: row.workDate },
    { label: '裁剪人', value: row.cutterName },
    { label: '扫描地址', value: row.qrUrl }
  ]
  qrVisible.value = true
}

function printOne(row) {
  openLabels([row.id])
}

function printSelected() {
  openLabels(selection.value.map(row => row.id))
}

function openLabels(ids) {
  if (!ids.length) {
    ElMessage.warning('请先选择要打印的裁片包')
    return
  }
  const target = router.resolve({ name: 'cut-package-labels', query: { ids: ids.join(',') } })
  window.open(target.href, '_blank')
}

function openSplit() {
  if (!canSplit.value) {
    ElMessage.warning('只能拆分「待领用」的包')
    return
  }
  const specs = new Set(selection.value.map(row => `${row.styleCode}|${row.partName}|${row.sizeCode}|${row.color}`))
  if (specs.size > 1) {
    ElMessage.warning('只能拆分同款、同部位、同规格、同颜色的包')
    return
  }
  splitForm.mode = 'AVG'
  splitForm.partCount = Math.min(2, Math.max(2, splitTotal.value))
  resetParts()
  splitVisible.value = true
}

// 份数变化时按平均重新填充自定义件数，余数给前几份。
function resetParts() {
  const count = Math.max(2, Number(splitForm.partCount || 2))
  splitForm.partCount = count
  const totalQty = splitTotal.value
  const base = Math.floor(totalQty / count)
  const remainder = totalQty - base * count
  splitForm.qtys = Array.from({ length: count }, (_, index) => (index < remainder ? base + 1 : base))
}

async function doSplit() {
  if (splitForm.mode === 'CUSTOM' && customSum.value !== splitTotal.value) {
    ElMessage.warning(`每份合计必须等于原 ${num(splitTotal.value)} 件`)
    return
  }
  splitting.value = true
  try {
    const payload = {
      packageIds: selection.value.map(row => row.id),
      mode: splitForm.mode,
      partCount: splitForm.mode === 'AVG' ? Number(splitForm.partCount) : splitForm.qtys.length,
      qtys: splitForm.mode === 'CUSTOM' ? splitForm.qtys.map(qty => Number(qty)) : null
    }
    const response = await splitCutPackages(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '拆分失败')
    const created = response.data?.data || []
    ElMessage.success(`已拆成 ${created.length} 个新包`)
    splitVisible.value = false
    selection.value = []
    await loadPage(1)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '拆分失败')
  } finally {
    splitting.value = false
  }
}

onMounted(() => loadPage(1))
</script>

<style scoped>
.cut-package { padding: 0 4px 24px; }
.page-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 14px; }
.page-title { margin: 0; font-size: 22px; font-weight: 700; color: #0f172a; }
.page-desc { margin: 6px 0 0; color: #64748b; font-size: 13px; line-height: 1.6; max-width: 760px; }
.heading-right { display: flex; gap: 10px; }
.filter-card, .table-card { margin-bottom: 14px; border-radius: 10px; }
.filter-row { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.sub { color: #94a3b8; margin-left: 4px; font-size: 12px; }
.pager { display: flex; justify-content: flex-end; margin-top: 10px; }
.split-info { display: flex; gap: 22px; padding: 8px 12px; margin-bottom: 12px; border-radius: 8px; background: #f6f9fc; font-size: 13px; }
.split-info span { color: #64748b; margin-right: 6px; }
.split-tip { margin-bottom: 14px; }
.split-hint { margin-left: 10px; font-size: 12px; color: #94a3b8; }
.parts-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(110px, 1fr)); gap: 8px; width: 100%; }
.split-check { font-size: 13px; color: #15803d; }
.split-check.bad { color: #dc2626; font-weight: 600; }
@media (max-width: 860px) {
  .page-heading { flex-direction: column; }
  .heading-right { width: 100%; }
}
</style>