<template>
  <section class="receipt-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">采购管理 / 到货记录</p>
        <h1 class="page-title">到货记录</h1>
        <p class="page-desc">采购订单登记到货后自动生成到货记录（到货单）和待入库确认单；确认入库后记账库存流水并生成应付，24 小时未处理由系统自动入库。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="load">刷新</el-button>
      </div>
    </div>

    <section class="content-panel filter-panel">
      <el-input v-model="filter.keyword" clearable placeholder="到货单号 / 采购单号 / 供应商" style="width:230px" @keyup.enter="search" @clear="search" />
      <el-select v-model="filter.status" clearable placeholder="到货单状态" style="width:150px" @change="search">
        <el-option v-for="item in receiptStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filter.supplierId" clearable filterable placeholder="供应商" style="width:190px" @change="search">
        <el-option v-for="item in suppliers" :key="item.id" :label="item.supName || item.supCode" :value="item.id" />
      </el-select>
      <el-date-picker v-model="filter.dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="到货开始日期" end-placeholder="到货结束日期" style="width:270px" @change="search" />
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetFilter">重置</el-button>
    </section>

    <section class="content-panel table-panel">
      <el-table v-loading="loading" :data="rows" border stripe :empty-text="emptyText">
        <el-table-column prop="receiptNo" label="到货单号" width="155" fixed="left" />
        <el-table-column prop="poNo" label="采购单号" width="150" />
        <el-table-column prop="supplierName" label="供应商" min-width="160" show-overflow-tooltip />
        <el-table-column prop="warehouseName" label="入库仓库" width="120" />
        <el-table-column prop="receiptDate" label="到货日期" width="110" />
        <el-table-column prop="itemCount" label="明细项数" width="85" align="right" />
        <el-table-column prop="qtyTotal" label="到货数量" width="95" align="right" />
        <el-table-column prop="qtyPassTotal" label="合格数量" width="95" align="right" />
        <el-table-column label="不合格数量" width="95" align="right"><template #default="{row}"><span :class="{ 'reject-num': Number(row.qtyRejectTotal) > 0 }">{{ row.qtyRejectTotal }}</span></template></el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{row}"><el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="inspectorName" label="验收人" width="95" />
        <el-table-column label="确认方式" width="90"><template #default="{row}">{{ Number(row.confirmMode) === 2 ? '系统自动' : '手工确认' }}</template></el-table-column>
        <el-table-column prop="autoConfirmDeadline" label="自动入库截止" width="160" />
        <el-table-column prop="confirmedAt" label="确认时间" width="160" />
        <el-table-column prop="stockInNo" label="库存流水号" width="160" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{row}">
            <el-button link type="primary" @click="openDetail(row)">查看明细</el-button>
            <el-button v-if="Number(row.status) === RECEIPT_STATUS.WAIT_CHECK && canApprove" link type="success" :loading="saving" @click="confirmArrival(row)">确认入库</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
        layout="total, sizes, prev, pager, next" :page-sizes="[10,20,50]" :total="total" @current-change="load" @size-change="search" />
    </section>

    <ReceiptDetailDialog v-model="detailVisible" :receipt-id="detailReceiptId" @confirmed="load" />
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { confirmReceipt, getReceiptPage } from '../api/purchaseReceipts'
import { loadLookupData } from '../api/lookups'
import { hasPermission } from '../utils/auth'
import { PERMISSION_ACTION, RECEIPT_STATUS } from '../constants/business'
import { enumOptions } from '../utils/options'
import ReceiptDetailDialog from '../components/ReceiptDetailDialog.vue'

const loading = ref(false), saving = ref(false), detailVisible = ref(false), detailReceiptId = ref(null)
const rows = ref([]), total = ref(0), current = ref(1), size = ref(10)
const suppliers = ref([])
const filter = reactive({ keyword: '', status: null, supplierId: null, dateRange: null })
const canApprove = computed(() => hasPermission('/purchases?tab=purchase-receipts', PERMISSION_ACTION.APPROVE))
const receiptStatusOptions = computed(() => enumOptions('RECEIPT_STATUS'))
const emptyText = computed(() => (String(filter.keyword || '').trim() || filter.status != null || filter.supplierId != null || (Array.isArray(filter.dateRange) && filter.dateRange.length === 2))
  ? '没有符合条件的到货记录，可调整筛选或点击「重置」'
  : '暂无到货记录，可在采购订单详情中登记到货')

async function load() {
  loading.value = true
  try {
    const params = {
      current: current.value,
      size: size.value,
      keyword: filter.keyword || undefined,
      status: filter.status ?? undefined,
      supplierId: filter.supplierId ?? undefined,
      dateFrom: filter.dateRange?.[0] || undefined,
      dateTo: filter.dateRange?.[1] || undefined
    }
    const r = await getReceiptPage(params)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '查询失败')
    rows.value = r.data.data?.records || []
    total.value = r.data.data?.total || 0
  } catch (e) { ElMessage.error(e?.response?.data?.message || e.message || '查询失败') }
  finally { loading.value = false }
}

function search() { current.value = 1; load() }
function resetFilter() {
  Object.assign(filter, { keyword: '', status: null, supplierId: null, dateRange: null })
  search()
}

function openDetail(row) {
  detailReceiptId.value = row.id
  detailVisible.value = true
}

async function confirmArrival(row) {
  try { await ElMessageBox.confirm(`确认到货单 ${row.receiptNo} 入库？将记账库存流水并生成财务应付。`, '确认入库', { type: 'warning' }) } catch { return }
  saving.value = true
  try {
    const response = await confirmReceipt(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '确认入库失败')
    ElMessage.success('采购入库成功，库存与应付已生成')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '确认入库失败')
  } finally { saving.value = false }
}

const statusText = value => receiptStatusOptions.value.find(item => Number(item.value) === Number(value))?.label
  || ({ 10: '待入库确认', 20: '部分入库', 30: '已入库', 90: '已作废' }[Number(value)] || '—')
const statusType = value => ({ [RECEIPT_STATUS.WAIT_CHECK]: 'warning', [RECEIPT_STATUS.PART_PASS]: 'warning', [RECEIPT_STATUS.STORED]: 'success', [RECEIPT_STATUS.VOID]: 'info' }[Number(value)] || 'info')

onMounted(async () => {
  load()
  try { suppliers.value = await loadLookupData('suppliers') || [] } catch {}
})
</script>

<style scoped>
.receipt-page .page-actions{display:flex;gap:8px}
.filter-panel{display:flex;gap:10px;flex-wrap:wrap;align-items:center;margin-bottom:14px}
.table-panel{padding:0}
.pager{margin:16px}
.reject-num{color:#f56c6c;font-weight:600}
</style>