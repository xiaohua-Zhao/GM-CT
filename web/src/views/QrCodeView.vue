<template>
  <section class="qr-page">
    <div class="page-heading">
      <div>
        <h1 class="page-title">生产二维码</h1>
        <p class="page-desc">
          样衣客户确认后，按「订单 + 款式」生成唯一一个二维码；必须填写分包量，工人扫码选择工序确认后每次扣一包。
        </p>
      </div>
      <div class="heading-actions">
        <el-button :disabled="!selectedIds.length" @click="printSelected">批量打印标签</el-button>
        <el-button type="primary" @click="openGenerate">生成二维码</el-button>
      </div>
    </div>

    <el-card shadow="never" class="filter-card">
      <div class="filters">
        <el-input v-model="filters.keyword" clearable placeholder="二维码编号 / 订单号 / 款号 / 款名"
                  style="width: 260px" @keyup.enter="loadPage(1)" />
        <el-select v-model="filters.status" clearable placeholder="状态" style="width: 130px" @change="loadPage(1)">
          <el-option v-for="opt in STATUS_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
        <el-date-picker v-model="filters.dateRange" type="daterange" value-format="YYYY-MM-DD"
                        start-placeholder="生成开始日期" end-placeholder="生成结束日期" style="width: 260px"
                        @change="loadPage(1)" />
        <el-button type="primary" plain @click="loadPage(1)">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" border v-loading="loading" row-key="qrId" @selection-change="onSelectionChange">
        <el-table-column type="selection" width="44" />
        <el-table-column prop="qrNo" label="二维码编号" width="160" />
        <el-table-column prop="orderNo" label="订单号" width="150" />
        <el-table-column label="款式" min-width="150">
          <template #default="{ row }">
            <span class="style-code">{{ row.styleCode || '—' }}</span>
            <span class="style-name">{{ row.styleName || '' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="总件数" width="90" align="right">
          <template #default="{ row }">{{ num(row.totalQty) }}</template>
        </el-table-column>
        <el-table-column label="分包量" width="90" align="right">
          <template #default="{ row }"><b>{{ num(row.packQty) }}</b></template>
        </el-table-column>
        <el-table-column label="包数" width="80" align="right">
          <template #default="{ row }">
            {{ row.packTotal }}
            <span v-if="Number(row.lastPackQty) !== Number(row.packQty)" class="sub">末包{{ num(row.lastPackQty) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="工序进度" min-width="240">
          <template #default="{ row }">
            <div class="progress-text">{{ row.processSummary || '—' }}</div>
            <el-tag v-if="row.warningCount > 0" type="danger" size="small" effect="plain" class="warn-tag">
              需人工干预 {{ row.warningCount }} 处
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="plain" size="small">{{ row.statusName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="生成时间" width="160" />
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.qrId)">查看进度</el-button>
            <el-button link type="primary" @click="printLabels([row.qrId])">打印标签</el-button>
            <el-button link type="success" @click="showQr(row)">下载二维码</el-button>
            <el-button v-if="Number(row.status) !== 4" link type="danger" @click="doVoid(row)">作废</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="page.total"
                       :page-sizes="[10, 20, 50]" :page-size="page.size" :current-page="page.current"
                       @size-change="onSizeChange" @current-change="loadPage" />
      </div>
    </el-card>

    <!-- 生成二维码 -->
    <el-dialog v-model="generateVisible" title="生成扫码计件二维码" width="640px" :close-on-click-modal="false">
      <el-form label-width="96px" v-loading="optionsLoading">
        <el-form-item label="生产订单" required>
          <el-input :model-value="selectedOrderLabel" readonly placeholder="请通过弹框选择生产订单">
            <template #append><el-button @click="openOrderPicker">选择订单</el-button></template>
          </el-input>
          <div v-if="currentOrder && !currentOrder.ready" class="field-hint danger">{{ currentOrder.reason }}</div>
        </el-form-item>
        <el-form-item label="款式" required>
          <el-select v-model="gen.styleId" filterable placeholder="选择款式" style="width: 100%"
                     :disabled="!gen.orderId" @change="onStyleChange">
            <el-option v-for="style in currentOrder?.styles || []" :key="style.styleId" :value="style.styleId"
                       :label="`${style.styleCode || '—'} ${style.styleName || ''} · ${num(style.totalQty)} 件${style.ready ? '' : '（不可生成）'}`"
                       :disabled="!style.ready" />
          </el-select>
          <div v-if="currentStyle && !currentStyle.ready" class="field-hint danger">{{ currentStyle.reason }}</div>
          <div v-else-if="currentStyle" class="field-hint">
            该订单该款总件数 <b>{{ num(currentStyle.totalQty) }}</b> 件，已维护工序 <b>{{ currentStyle.processCount }}</b> 道
          </div>
        </el-form-item>
        <el-form-item label="分包量" required>
          <el-input-number v-model="gen.packQty" :min="1" :precision="0" :disabled="!currentStyle"
                           controls-position="right" style="width: 180px" placeholder="每包件数" />
          <span class="field-unit">件 / 包</span>
        </el-form-item>
        <el-form-item label="生成预览" v-if="preview.packTotal > 0">
          <div class="preview-box">
            共 <b>{{ preview.packTotal }}</b> 包，每包 <b>{{ num(gen.packQty) }}</b> 件，
            最后一包 <b>{{ num(preview.lastPackQty) }}</b> 件；
            二维码内容为「订单号 + 款号」，一个订单该款只能生成一个二维码。
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="gen.remark" maxlength="200" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="generateVisible = false">取消</el-button>
        <el-button type="primary" :loading="generating" :disabled="!canGenerate" @click="doGenerate">生成二维码</el-button>
      </template>
    </el-dialog>

    <!-- 选择生产订单 -->
    <el-dialog v-model="orderPickerVisible" title="选择生产订单" width="1080px" destroy-on-close append-to-body>
      <div class="picker-filters">
        <el-input v-model="orderQuery.keyword" clearable placeholder="订单编码模糊查询" style="width: 190px"
                  @keyup.enter="searchOrders" />
        <el-select v-model="orderQuery.status" clearable placeholder="状态" style="width: 130px">
          <el-option v-for="opt in qrOrderStatusOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
        <el-select v-model="orderQuery.unitId" clearable filterable placeholder="客户单位" style="width: 180px">
          <el-option v-for="unit in unitOptions" :key="unit.id" :label="unit.unitName" :value="unit.id" />
        </el-select>
        <el-date-picker v-model="orderQuery.orderDateRange" type="daterange" value-format="YYYY-MM-DD"
                        start-placeholder="下单开始" end-placeholder="下单结束" style="width: 235px" />
        <el-date-picker v-model="orderQuery.deliveryRange" type="daterange" value-format="YYYY-MM-DD"
                        start-placeholder="交期开始" end-placeholder="交期结束" style="width: 235px" />
        <el-button type="primary" plain @click="searchOrders">查询</el-button>
        <el-button @click="resetOrderQuery">重置</el-button>
      </div>
      <el-table v-loading="orderLoading" :data="orderRows" border stripe highlight-current-row row-key="orderId"
                height="360px" @current-change="onPickOrderRow">
        <el-table-column width="48">
          <template #default="{ row }">
            <el-radio :model-value="pickedOrder?.orderId" :value="row.orderId" :disabled="!row.ready"
                      @change="pickedOrder = row">&nbsp;</el-radio>
          </template>
        </el-table-column>
        <el-table-column prop="orderNo" label="订单编码" width="150" />
        <el-table-column prop="unitName" label="客户单位" min-width="160" />
        <el-table-column prop="orderDate" label="下单日期" width="108" />
        <el-table-column prop="deliveryDatePlan" label="预计交期" width="108" />
        <el-table-column label="数量" width="90" align="right">
          <template #default="{ row }">{{ num(row.qtyTotal) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag :type="row.ready ? 'success' : 'info'" effect="plain" size="small">{{ row.statusName || '—' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="是否可生成" min-width="190">
          <template #default="{ row }">
            <span v-if="row.ready" class="ready-text">可生成</span>
            <span v-else class="warn-text">{{ row.reason || '暂不可生成' }}</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination background layout="total, sizes, prev, pager, next" :total="orderPage.total"
                       :page-sizes="[10, 20, 50]" :page-size="orderPage.size" :current-page="orderPage.current"
                       @size-change="onOrderSizeChange" @current-change="loadOrderPage" />
      </div>
      <template #footer>
        <el-button @click="orderPickerVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!pickedOrder" @click="confirmPickedOrder">确定选择</el-button>
      </template>
    </el-dialog>

    <!-- 生成成功 / 下载二维码 -->
    <el-dialog v-model="qrVisible" title="二维码已生成" width="520px">
      <div class="qr-result" v-if="qrView.qrNo">
        <div class="qr-img-wrap">
          <img v-if="qrView.image" :src="qrView.image" alt="二维码" class="qr-img" />
        </div>
        <div class="qr-meta">
          <div class="qr-no">{{ qrView.qrNo }}</div>
          <div class="qr-line"><span>订单号</span><b>{{ qrView.orderNo || '—' }}</b></div>
          <div class="qr-line"><span>款号</span><b>{{ qrView.styleCode || '—' }} {{ qrView.styleName || '' }}</b></div>
          <div class="qr-line"><span>总件数</span><b>{{ num(qrView.totalQty) }} 件</b></div>
          <div class="qr-line"><span>分包量</span><b>{{ num(qrView.packQty) }} 件 / 包</b></div>
          <div class="qr-line"><span>包数</span><b>{{ qrView.packTotal }} 包（末包 {{ num(qrView.lastPackQty) }} 件）</b></div>
          <div class="qr-url">{{ qrView.qrUrl }}</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="qrVisible = false">关闭</el-button>
        <el-button @click="printLabels([qrView.qrId])">打印标签</el-button>
        <el-button type="primary" @click="downloadQrImage">下载二维码图片</el-button>
      </template>
    </el-dialog>

    <!-- 进度详情 -->
    <el-drawer v-model="detailVisible" :title="`二维码进度 · ${detail.qrNo || ''}`" size="780px">
      <div v-loading="detailLoading" class="detail-wrap">
        <div class="detail-head">
          <div class="detail-item"><span>订单号</span><b>{{ detail.orderNo || '—' }}</b></div>
          <div class="detail-item"><span>款号</span><b>{{ detail.styleCode || '—' }} {{ detail.styleName || '' }}</b></div>
          <div class="detail-item"><span>状态</span>
            <el-tag :type="statusType(detail.status)" effect="plain" size="small">{{ detail.statusName }}</el-tag>
          </div>
          <div class="detail-item"><span>总件数</span><b>{{ num(detail.totalQty) }}</b></div>
          <div class="detail-item"><span>分包量</span><b>{{ num(detail.packQty) }}</b></div>
          <div class="detail-item"><span>包数</span><b>{{ detail.packTotal }}（末包 {{ num(detail.lastPackQty) }}）</b></div>
        </div>

        <el-alert v-for="(warn, idx) in detailWarnings" :key="idx" type="error" :closable="false" show-icon
                  class="warn-alert" :title="warn" />

        <h4 class="section-title">各工序进度</h4>
        <el-table :data="detail.processes" border size="small" :row-class-name="processRowClass">
          <el-table-column prop="seqNo" label="序" width="46" align="center" />
          <el-table-column prop="processName" label="工序" min-width="90" />
          <el-table-column prop="stageName" label="阶段工序" width="90" />
          <el-table-column label="单价" width="78" align="right">
            <template #default="{ row }">{{ money(row.piecePrice) }}</template>
          </el-table-column>
          <el-table-column label="计划" width="80" align="right">
            <template #default="{ row }">{{ num(row.qtyPlan) }}</template>
          </el-table-column>
          <el-table-column label="已做" width="80" align="right">
            <template #default="{ row }"><b>{{ num(row.qtyDone) }}</b></template>
          </el-table-column>
          <el-table-column label="剩余" width="80" align="right">
            <template #default="{ row }">{{ num(row.qtyRemain) }}</template>
          </el-table-column>
          <el-table-column label="包数" width="86" align="center">
            <template #default="{ row }">{{ row.packDone }} / {{ row.packTotal }}</template>
          </el-table-column>
          <el-table-column label="状态" width="86" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 2 ? 'success' : row.status === 1 ? 'warning' : 'info'" effect="plain">
                {{ row.statusName }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="预警" min-width="220">
            <template #default="{ row }">
              <span v-if="row.exceeded" class="warn-text">{{ row.warnText }}</span>
              <span v-else class="muted">正常</span>
            </template>
          </el-table-column>
        </el-table>

        <h4 class="section-title">扫码记录</h4>
        <el-table :data="detail.scans" border size="small" empty-text="暂无扫码记录">
          <el-table-column prop="createdAt" label="时间" width="150" />
          <el-table-column prop="processName" label="工序" width="90" />
          <el-table-column prop="staffName" label="报工人" width="90" />
          <el-table-column label="件数" width="70" align="right">
            <template #default="{ row }">{{ num(row.qty) }}</template>
          </el-table-column>
          <el-table-column label="包号" width="70" align="center">
            <template #default="{ row }">{{ Number(row.packNo) > 0 ? '第 ' + row.packNo + ' 包' : '手动' }}</template>
          </el-table-column>
          <el-table-column prop="sourceName" label="来源" width="80" />
          <el-table-column label="报工状态" width="90" align="center">
            <template #default="{ row }">{{ row.reportStatusName || '—' }}</template>
          </el-table-column>
          <el-table-column label="记录状态" width="86" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'" effect="plain">{{ row.statusName }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80" align="center">
            <template #default="{ row }">
              <el-button v-if="row.status === 1 && detail.canAudit" link type="danger" size="small"
                         @click="doRevoke(row)">撤销</el-button>
              <span v-else class="muted">—</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-drawer>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import QRCode from 'qrcode'
import {
  getQrCodePage,
  getQrEligibleOrders,
  generateQrCode,
  getQrCodeDetail,
  revokeQrScan,
  voidQrCode
} from '../api/qrCodes'
import { loadLookupData } from '../api/lookups'
import { enumOptions } from '../utils/options'

const STATUS_OPTIONS = [
  { value: 1, label: '未开始' },
  { value: 2, label: '生产中' },
  { value: 3, label: '已完成' },
  { value: 4, label: '已作废' }
]

const loading = ref(false)
const rows = ref([])
const selectedIds = ref([])
const page = reactive({ current: 1, size: 20, total: 0 })
const filters = reactive({ keyword: '', status: null, dateRange: null })

const options = reactive({ orders: [] })
const optionsLoading = ref(false)
const generateVisible = ref(false)
const generating = ref(false)
const gen = reactive({ orderId: null, styleId: null, packQty: 50, remark: '' })

// 生产订单弹框选择
const orderPickerVisible = ref(false)
const orderLoading = ref(false)
const orderRows = ref([])
const pickedOrder = ref(null)
const unitOptions = ref([])
const orderPage = reactive({ current: 1, size: 10, total: 0 })
const orderQuery = reactive({ keyword: '', status: null, unitId: null, orderDateRange: null, deliveryRange: null })
// 生成二维码只允许样衣已完成/待生产/生产中的订单。
const qrOrderStatusOptions = computed(() => enumOptions('ORDER_STATUS')
  .filter(item => [40, 50, 60].includes(Number(item.value))))
const selectedOrderLabel = computed(() => {
  const order = currentOrder.value
  if (!order) return ''
  return `${order.orderNo}${order.statusName ? ' · ' + order.statusName : ''}`
})

const qrVisible = ref(false)
const qrView = reactive({ qrId: null, qrNo: '', orderNo: '', styleCode: '', styleName: '', totalQty: 0, packQty: 0, packTotal: 0, lastPackQty: 0, qrUrl: '', image: '' })

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = reactive({ qrNo: '', processes: [], scans: [], canAudit: false })

const currentOrder = computed(() => (options.orders || []).find(o => o.orderId === gen.orderId) || null)
const currentStyle = computed(() => (currentOrder.value?.styles || []).find(s => s.styleId === gen.styleId) || null)
const preview = computed(() => {
  const total = Number(currentStyle.value?.totalQty || 0)
  const pack = Number(gen.packQty || 0)
  if (total <= 0 || pack <= 0) return { packTotal: 0, lastPackQty: 0 }
  const packTotal = Math.ceil(total / pack)
  return { packTotal, lastPackQty: total - pack * (packTotal - 1) }
})
const canGenerate = computed(() => !!(currentStyle.value && currentStyle.value.ready && gen.packQty > 0))
const detailWarnings = computed(() => (detail.processes || []).filter(p => p.exceeded).map(p => p.warnText))

function num(value) {
  const n = Number(value || 0)
  return Number.isInteger(n) ? String(n) : n.toFixed(2)
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

function statusType(status) {
  return { 1: 'info', 2: 'warning', 3: 'success', 4: 'danger' }[Number(status)] || 'info'
}

function processRowClass({ row }) {
  return row.exceeded ? 'row-exceeded' : ''
}

async function loadPage(pageNo) {
  if (pageNo) page.current = pageNo
  loading.value = true
  try {
    const params = { current: page.current, size: page.size }
    if (filters.keyword) params.keyword = filters.keyword.trim()
    if (filters.status) params.status = filters.status
    if (Array.isArray(filters.dateRange) && filters.dateRange.length === 2) {
      params.dateFrom = filters.dateRange[0]
      params.dateTo = filters.dateRange[1]
    }
    const response = await getQrCodePage(params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载二维码列表失败')
    const data = response.data?.data || {}
    rows.value = data.records || []
    page.total = Number(data.total || 0)
    page.current = Number(data.current || page.current)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载二维码列表失败')
  } finally {
    loading.value = false
  }
}

function onSizeChange(size) {
  page.size = size
  loadPage(1)
}

function resetFilters() {
  filters.keyword = ''
  filters.status = null
  filters.dateRange = null
  loadPage(1)
}

function onSelectionChange(list) {
  selectedIds.value = (list || []).map(row => row.qrId)
}

function openGenerate() {
  generateVisible.value = true
  optionsLoading.value = false
  options.orders = []
  gen.orderId = null
  gen.styleId = null
  gen.packQty = 50
  gen.remark = ''
}

async function openOrderPicker() {
  orderQuery.keyword = ''
  orderQuery.status = null
  orderQuery.unitId = null
  orderQuery.orderDateRange = null
  orderQuery.deliveryRange = null
  orderPage.current = 1
  pickedOrder.value = currentOrder.value && currentOrder.value.ready ? { ...currentOrder.value } : null
  orderPickerVisible.value = true
  if (!unitOptions.value.length) {
    try { unitOptions.value = await loadLookupData('units') } catch { unitOptions.value = [] }
  }
  await loadOrderPage(1)
}

async function loadOrderPage(pageNo) {
  if (pageNo) orderPage.current = pageNo
  orderLoading.value = true
  try {
    const params = { current: orderPage.current, size: orderPage.size }
    if (orderQuery.keyword && orderQuery.keyword.trim()) params.keyword = orderQuery.keyword.trim()
    if (orderQuery.status) params.status = orderQuery.status
    if (orderQuery.unitId) params.unitId = orderQuery.unitId
    if (Array.isArray(orderQuery.orderDateRange) && orderQuery.orderDateRange.length === 2) {
      params.orderDateStart = orderQuery.orderDateRange[0]
      params.orderDateEnd = orderQuery.orderDateRange[1]
    }
    if (Array.isArray(orderQuery.deliveryRange) && orderQuery.deliveryRange.length === 2) {
      params.deliveryDateStart = orderQuery.deliveryRange[0]
      params.deliveryDateEnd = orderQuery.deliveryRange[1]
    }
    const response = await getQrEligibleOrders(params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询生产订单失败')
    const data = response.data?.data || {}
    orderRows.value = data.records || []
    orderPage.total = Number(data.total || 0)
    orderPage.current = Number(data.current || orderPage.current)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询生产订单失败')
  } finally {
    orderLoading.value = false
  }
}

function searchOrders() {
  orderPage.current = 1
  loadOrderPage(1)
}

function resetOrderQuery() {
  orderQuery.keyword = ''
  orderQuery.status = null
  orderQuery.unitId = null
  orderQuery.orderDateRange = null
  orderQuery.deliveryRange = null
  orderPage.current = 1
  loadOrderPage(1)
}

function onOrderSizeChange(size) {
  orderPage.size = size
  loadOrderPage(1)
}

function onPickOrderRow(row) {
  if (row && row.ready) pickedOrder.value = row
}

function confirmPickedOrder() {
  const order = pickedOrder.value
  if (!order) return
  const index = options.orders.findIndex(item => item.orderId === order.orderId)
  if (index >= 0) options.orders.splice(index, 1, order)
  else options.orders.push(order)
  gen.orderId = order.orderId
  gen.styleId = null
  orderPickerVisible.value = false
  onOrderChange()
}

function onOrderChange() {
  gen.styleId = null
  const firstReady = (currentOrder.value?.styles || []).find(s => s.ready)
  if (firstReady) gen.styleId = firstReady.styleId
}

function onStyleChange() {
  // 分包量沿用上次，可修改
}

async function doGenerate() {
  if (!canGenerate.value) return
  generating.value = true
  try {
    const response = await generateQrCode({
      orderId: gen.orderId,
      styleId: gen.styleId,
      packQty: Number(gen.packQty || 0),
      remark: gen.remark
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '生成二维码失败')
    const data = response.data?.data || {}
    generateVisible.value = false
    ElMessage.success('二维码已生成')
    await loadPage()
    await showQr({
      qrId: data.qrId,
      qrNo: data.qrNo,
      orderNo: data.orderNo,
      styleCode: data.styleCode,
      styleName: data.styleName,
      totalQty: data.totalQty,
      packQty: data.packQty,
      packTotal: data.packTotal,
      lastPackQty: data.lastPackQty,
      qrUrl: data.qrUrl
    })
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '生成二维码失败')
  } finally {
    generating.value = false
  }
}

async function showQr(row) {
  Object.assign(qrView, {
    qrId: row.qrId,
    qrNo: row.qrNo,
    orderNo: row.orderNo,
    styleCode: row.styleCode,
    styleName: row.styleName,
    totalQty: row.totalQty,
    packQty: row.packQty,
    packTotal: row.packTotal,
    lastPackQty: row.lastPackQty,
    qrUrl: row.qrUrl || row.qrNo,
    image: ''
  })
  qrVisible.value = true
  try {
    qrView.image = await QRCode.toDataURL(qrView.qrUrl, { width: 720, margin: 2 })
  } catch {
    qrView.image = ''
  }
}

function downloadQrImage() {
  if (!qrView.image) {
    ElMessage.warning('二维码图片尚未生成，请稍候')
    return
  }
  const link = document.createElement('a')
  link.href = qrView.image
  link.download = `${qrView.qrNo || 'qrcode'}.png`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

function printLabels(ids) {
  const list = (ids || []).filter(Boolean)
  if (!list.length) return
  const url = `/print/qr-labels?ids=${list.join(',')}`
  window.open(url, '_blank')
}

function printSelected() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请先勾选要打印的二维码')
    return
  }
  printLabels(selectedIds.value)
}

async function openDetail(qrId) {
  detailVisible.value = true
  detailLoading.value = true
  detail.processes = []
  detail.scans = []
  detail.qrNo = ''
  try {
    const response = await getQrCodeDetail(qrId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载详情失败')
    Object.assign(detail, response.data?.data || {})
    detail.processes = detail.processes || []
    detail.scans = detail.scans || []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载详情失败')
  } finally {
    detailLoading.value = false
  }
}

async function doRevoke(scan) {
  try {
    await ElMessageBox.confirm(
      `确认撤销 ${scan.staffName || '该工人'} 的「${scan.processName}」${num(scan.qty)} 件？撤销后进度回退、对应报工置为已退回。`,
      '撤销扫码记录',
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    const response = await revokeQrScan({ scanId: scan.scanId })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '撤销失败')
    ElMessage.success('已撤销')
    Object.assign(detail, response.data?.data || {})
    detail.processes = detail.processes || []
    detail.scans = detail.scans || []
    await loadPage()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '撤销失败')
  }
}

async function doVoid(row) {
  try {
    await ElMessageBox.confirm(`确认作废二维码 ${row.qrNo}？作废后工人扫码不能再报工。`, '作废二维码', { type: 'warning' })
  } catch {
    return
  }
  try {
    const response = await voidQrCode(row.qrId)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '作废失败')
    ElMessage.success('已作废')
    await loadPage()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '作废失败')
  }
}

onMounted(() => loadPage(1))
</script>

<style scoped>
.qr-page { padding: 0 4px 24px; }
.page-heading { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 14px; }
.page-title { margin: 0; font-size: 22px; font-weight: 700; color: #0f172a; }
.page-desc { margin: 6px 0 0; color: #64748b; font-size: 13px; line-height: 1.6; max-width: 760px; }
.heading-actions { display: flex; gap: 10px; flex: none; }
.filter-card { margin-bottom: 12px; border-radius: 10px; }
.filters { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.style-code { font-weight: 600; color: #0f172a; margin-right: 6px; }
.style-name { color: #64748b; font-size: 12px; }
.sub { display: block; font-size: 11px; color: #94a3b8; }
.progress-text { font-size: 12px; color: #334155; line-height: 1.5; word-break: break-all; }
.warn-tag { margin-top: 4px; }
.pager { display: flex; justify-content: flex-end; margin-top: 12px; }
.field-hint { margin-top: 6px; font-size: 12px; color: #64748b; line-height: 1.5; }
.field-hint.danger { color: #dc2626; }
.field-unit { margin-left: 8px; font-size: 13px; color: #64748b; }
.picker-filters { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; margin-bottom: 12px; }
.ready-text { color: #16a34a; font-size: 12px; font-weight: 600; }
.preview-box { padding: 8px 12px; border-radius: 8px; background: #f6f9fc; font-size: 13px; color: #334155; line-height: 1.7; width: 100%; }
.preview-box b { color: #b45309; }
.qr-result { display: flex; gap: 20px; align-items: flex-start; }
.qr-img-wrap { flex: none; width: 220px; height: 220px; display: grid; place-items: center; border: 1px solid #e2e8f0; border-radius: 10px; background: #fff; }
.qr-img { width: 210px; height: 210px; }
.qr-meta { flex: 1; min-width: 0; }
.qr-no { font-size: 17px; font-weight: 700; color: #0f172a; margin-bottom: 8px; }
.qr-line { display: flex; gap: 8px; font-size: 13px; margin-bottom: 6px; color: #334155; }
.qr-line span { color: #94a3b8; flex: none; }
.qr-url { margin-top: 8px; font-size: 12px; color: #64748b; word-break: break-all; }
.detail-wrap { padding-right: 6px; }
.detail-head { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px 16px; padding: 12px; border-radius: 10px; background: #f6f9fc; margin-bottom: 12px; }
.detail-item { font-size: 13px; color: #0f172a; }
.detail-item span { color: #64748b; margin-right: 6px; }
.warn-alert { margin-bottom: 10px; }
.section-title { margin: 14px 0 8px; font-size: 14px; font-weight: 600; color: #0f172a; }
.warn-text { color: #dc2626; font-weight: 600; font-size: 12px; line-height: 1.5; }
.muted { color: #94a3b8; font-size: 12px; }
:deep(.row-exceeded) { background: #fef2f2 !important; }
:deep(.row-exceeded td) { background: #fef2f2 !important; }
@media (max-width: 900px) {
  .page-heading { flex-direction: column; }
  .qr-result { flex-direction: column; align-items: center; }
}
</style>