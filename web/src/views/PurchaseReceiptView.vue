<template>
  <section class="receipt-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">采购管理 / 采购入库</p>
        <h1 class="page-title">采购入库</h1>
        <p class="page-desc">到货登记后自动生成待确认入库单；24小时无人操作由系统自动入库。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button v-if="canAdd" type="primary" @click="openCreate">登记采购到货</el-button>
      </div>
    </div>

    <section class="content-panel filter-panel">
      <el-input v-model="keyword" clearable placeholder="到货单号 / 采购单号" style="width:240px" @keyup.enter="search" />
      <el-button type="primary" plain @click="search">查询</el-button>
    </section>

    <section class="content-panel table-panel">
      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="receiptNo" label="到货单号" width="150" />
        <el-table-column label="采购单号" width="150"><template #default="{row}">{{ poNo(row.poId) }}</template></el-table-column>
        <el-table-column label="供应商" min-width="160"><template #default="{row}">{{ supplierName(row.supplierId) }}</template></el-table-column>
        <el-table-column label="入库仓库" width="130"><template #default="{row}">{{ warehouseName(row.warehouseId) }}</template></el-table-column>
        <el-table-column prop="receiptDate" label="到货日期" width="120" />
        <el-table-column prop="autoConfirmDeadline" label="自动入库截止" width="165" />
        <el-table-column label="确认方式" width="100"><template #default="{row}">{{ Number(row.confirmMode)===2 ? '系统自动' : '手工确认' }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{row}"><el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag></template></el-table-column>
        <el-table-column prop="stockInNo" label="库存流水号" width="160" />
        <el-table-column label="操作" width="180" fixed="right"><template #default="{row}"><el-button link type="primary" @click="openDetail(row)">查看明细</el-button><el-button v-if="row.status===RECEIPT_STATUS.WAIT_CHECK" link type="success" :loading="saving" @click="confirmArrival(row)">确认入库</el-button></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
        layout="total, sizes, prev, pager, next" :page-sizes="[10,20,50]" :total="total" @current-change="load" @size-change="search" />
    </section>

    <el-dialog v-model="createVisible" title="登记采购到货" width="980px" destroy-on-close>
      <el-form :model="form" label-position="top">
        <div class="form-grid">
          <el-form-item label="采购订单" required>
            <el-select v-model="form.poId" filterable style="width:100%" @change="loadPoItems">
              <el-option v-for="po in purchaseOrders" :key="po.id" :label="`${po.poNo} · ${supplierName(po.supplierId)}`" :value="po.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="入库仓库">
            <el-select v-model="form.warehouseId" clearable placeholder="不选默认使用虚拟仓" style="width:100%">
              <el-option v-for="item in warehouses" :key="item.id" :label="`${item.whCode || ''} ${item.whName}`" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="到货日期" required><el-date-picker v-model="form.receiptDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="验收人"><el-select v-model="form.inspectorId" clearable filterable style="width:100%"><el-option v-for="s in staffs" :key="s.id" :label="s.staffName" :value="s.id" /></el-select></el-form-item>
          <el-form-item label="备注" class="wide"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
        </div>
      </el-form>
      <el-table :data="poItems" border stripe empty-text="请选择采购订单">
        <el-table-column prop="materialId" label="物料ID" width="90" />
        <el-table-column prop="part" label="用途" min-width="120" />
        <el-table-column prop="qty" label="采购数" width="90" />
        <el-table-column prop="qtyReceived" label="已到货" width="90" />
        <el-table-column label="本次到货" width="130"><template #default="{row}"><el-input-number v-model="row.qty" :min="0" :precision="2" style="width:100%" /></template></el-table-column>
        <el-table-column label="合格数" width="130"><template #default="{row}"><el-input-number v-model="row.qtyPass" :min="0" :precision="2" style="width:100%" /></template></el-table-column>
        <el-table-column label="不合格数" width="130"><template #default="{row}"><el-input-number v-model="row.qtyReject" :min="0" :precision="2" style="width:100%" /></template></el-table-column>
        <el-table-column label="单价" width="120"><template #default="{row}"><el-input-number v-model="row.price" :min="0" :precision="4" style="width:100%" /></template></el-table-column>
        <el-table-column label="批次" width="140"><template #default="{row}"><el-input v-model="row.batchNo" /></template></el-table-column>
      </el-table>
      <template #footer><el-button @click="createVisible=false">取消</el-button><el-button type="primary" :loading="saving" :disabled="!form.poId || !form.warehouseId" @click="submitCreate">确认入库</el-button></template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="采购到货明细" width="820px" destroy-on-close>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="到货单号">{{ detail.receipt?.receiptNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusText(detail.receipt?.status) }}</el-descriptions-item>
        <el-descriptions-item label="库存流水">{{ detail.receipt?.stockInNo }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ detail.receipt?.remark || '—' }}</el-descriptions-item>
      </el-descriptions>
      <el-table :data="detail.items || []" border stripe style="margin-top:14px">
        <el-table-column prop="materialId" label="物料ID" width="100" />
        <el-table-column prop="qty" label="到货数量" width="100" />
        <el-table-column prop="qtyPass" label="合格数量" width="100" />
        <el-table-column prop="qtyReject" label="不合格" width="100" />
        <el-table-column prop="price" label="单价" width="100" />
        <el-table-column prop="amount" label="金额" width="110" />
        <el-table-column prop="batchNo" label="批次" />
      </el-table>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getPage } from '../api/crud'
import { getPurchaseItems } from '../api/purchaseDetail'
import { confirmReceipt, createReceipt, getReceipt, getReceiptPage } from '../api/purchaseReceipts'
import { loadLookupData } from '../api/lookups'
import { hasPermission } from '../utils/auth'
import { PERMISSION_ACTION, RECEIPT_STATUS } from '../constants/business'
import { enumOptions } from '../utils/options'

const loading = ref(false), saving = ref(false), createVisible = ref(false), detailVisible = ref(false)
const rows = ref([]), total = ref(0), current = ref(1), size = ref(10), keyword = ref('')
const purchaseOrders = ref([]), poItems = ref([]), warehouses = ref([]), staffs = ref([]), suppliers = ref([])
const detail = reactive({ receipt: null, items: [] })
const form = reactive({ poId: null, warehouseId: null, receiptDate: new Date().toLocaleDateString('sv-SE'), inspectorId: null, remark: '' })
const canAdd = computed(() => hasPermission('/purchases?tab=purchase-receipts', PERMISSION_ACTION.ADD))

async function load() {
  loading.value = true
  try {
    const r = await getReceiptPage({ current: current.value, size: size.value, keyword: keyword.value })
    if (r.data?.code !== 0) throw new Error(r.data?.message || '查询失败')
    rows.value = r.data.data?.records || []
    total.value = r.data.data?.total || 0
  } catch (e) { ElMessage.error(e?.response?.data?.message || e.message || '查询失败') }
  finally { loading.value = false }
}

function search() { current.value = 1; load() }
async function loadOptions() {
  try {
    const [pos, whs, stf, sup] = await Promise.all([getPage('/pu/orders', { current: 1, size: 1000 }), loadLookupData('warehouses'), loadLookupData('staffs'), loadLookupData('suppliers')])
    purchaseOrders.value = pos.data?.data?.records || []
    warehouses.value = whs || []
    staffs.value = stf || []
    suppliers.value = sup || []
  } catch (e) { ElMessage.error(e?.message || '加载基础数据失败') }
}

async function openCreate() {
  Object.assign(form, { poId: null, warehouseId: null, receiptDate: new Date().toLocaleDateString('sv-SE'), inspectorId: null, remark: '' })
  poItems.value = []
  createVisible.value = true
  await loadOptions()
}

async function loadPoItems() {
  if (!form.poId) { poItems.value = []; return }
  try {
    const r = await getPurchaseItems(form.poId)
    poItems.value = (r.data?.data || []).map(item => ({ ...item, qty: Number(item.qty || 0) - Number(item.qtyReceived || 0), qtyPass: 0, qtyReject: 0, price: Number(item.price || 0), batchNo: '' }))
  } catch (e) { ElMessage.error(e?.response?.data?.message || e.message || '加载采购明细失败') }
}

async function submitCreate() {
  if (!form.poId || !form.warehouseId) return
  if (poItems.value.some(item => Number(item.qtyPass || 0) + Number(item.qtyReject || 0) !== Number(item.qty || 0))) return ElMessage.warning('每行合格数 + 不合格数必须等于本次到货数')
  saving.value = true
  try {
    const body = { ...form, items: poItems.value.map(item => ({ poItemId: item.id, qty: item.qty, qtyPass: item.qtyPass, qtyReject: item.qtyReject, price: item.price, batchNo: item.batchNo })) }
    const r = await createReceipt(body)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '到货登记失败')
    ElMessage.success('到货登记成功，已生成待确认入库单')
    createVisible.value = false
    await load()
  } catch (e) { ElMessage.error(e?.response?.data?.message || e.message || '到货登记失败') }
  finally { saving.value = false }
}

async function openDetail(row) {
  const r = await getReceipt(row.id)
  detail.receipt = r.data?.data?.receipt || row
  detail.items = r.data?.data?.items || []
  detailVisible.value = true
}

async function confirmArrival(row) {
  try {
    saving.value = true
    const response = await confirmReceipt(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '确认入库失败')
    ElMessage.success('采购入库成功，库存与应付已生成')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '确认入库失败')
  } finally { saving.value = false }
}

const supplierName = id => suppliers.value.find(x => Number(x.id) === Number(id))?.supName || `供应商 #${id || '—'}`
const warehouseName = id => warehouses.value.find(x => Number(x.id) === Number(id))?.whName || `仓库 #${id || '—'}`
const poNo = id => purchaseOrders.value.find(x => Number(x.id) === Number(id))?.poNo || `采购单 #${id || '—'}`
const receiptStatusOptions = computed(() => enumOptions('RECEIPT_STATUS'))
const statusText = value => receiptStatusOptions.value.find(item => Number(item.value) === Number(value))?.label || '—'
const statusType = value => ({ [RECEIPT_STATUS.WAIT_CHECK]: 'warning', [RECEIPT_STATUS.PART_PASS]: 'warning', [RECEIPT_STATUS.STORED]: 'success', [RECEIPT_STATUS.VOID]: 'info' }[value] || 'info')
onMounted(() => { load(); loadOptions() })
</script>

<style scoped>
.receipt-page .page-actions{display:flex;gap:8px}.filter-panel{display:flex;gap:10px;margin-bottom:14px}.table-panel{padding:0}.pager{margin:16px}.form-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 18px}.wide{grid-column:1/-1}
</style>
