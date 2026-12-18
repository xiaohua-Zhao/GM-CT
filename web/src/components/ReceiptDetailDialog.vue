<template>
  <el-dialog :model-value="modelValue" title="到货单详情" width="960px" destroy-on-close @update:model-value="v => emit('update:modelValue', v)">
    <div v-loading="loading" class="receipt-detail">
      <!-- 第一段：到货单信息 -->
      <div class="seg-title"><span>01</span><strong>到货单信息</strong></div>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="到货单号">{{ receipt.receiptNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="采购单号">{{ po.poNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="供应商">{{ supplierName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="到货日期">{{ receipt.receiptDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="入库仓库">{{ warehouseName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="验收人">{{ inspectorName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusType(receipt.status)" size="small">{{ statusText(receipt.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="确认方式">{{ Number(receipt.confirmMode) === 2 ? '系统自动' : '手工确认' }}</el-descriptions-item>
        <el-descriptions-item label="自动入库截止">{{ receipt.autoConfirmDeadline || '—' }}</el-descriptions-item>
        <el-descriptions-item label="确认时间">{{ receipt.confirmedAt || '—' }}</el-descriptions-item>
        <el-descriptions-item label="库存流水号" :span="2">{{ receipt.stockInNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="3">{{ receipt.remark || '—' }}</el-descriptions-item>
      </el-descriptions>

      <!-- 第二段：到货明细 -->
      <div class="seg-title"><span>02</span><strong>到货明细（{{ items.length }} 项）</strong></div>
      <el-table :data="items" border stripe size="small" empty-text="暂无到货明细">
        <el-table-column prop="materialCode" label="材料编码" width="120" />
        <el-table-column prop="materialName" label="材料名称" min-width="140" />
        <el-table-column prop="spec" label="规格" width="95" />
        <el-table-column prop="color" label="颜色" width="80" />
        <el-table-column prop="unit" label="单位" width="65" />
        <el-table-column prop="qty" label="到货数量" width="90" />
        <el-table-column prop="qtyPass" label="合格数量" width="90" />
        <el-table-column label="不合格数量" width="95"><template #default="{row}"><span :class="{ 'reject-num': Number(row.qtyReject) > 0 }">{{ row.qtyReject }}</span></template></el-table-column>
        <el-table-column label="单价" width="90"><template #default="{row}">{{ money(row.price) }}</template></el-table-column>
        <el-table-column label="金额" width="100"><template #default="{row}">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column prop="batchNo" label="批次" width="110" />
        <el-table-column prop="remark" label="备注" min-width="110" show-overflow-tooltip />
      </el-table>

      <!-- 第三段：入库流水 -->
      <div class="seg-title"><span>03</span><strong>入库流水（{{ flows.length }} 条）</strong></div>
      <el-table :data="flows" border stripe size="small" empty-text="暂无入库流水">
        <el-table-column prop="flowNo" label="流水号" width="150" />
        <el-table-column prop="seqNo" label="行号" width="65" />
        <el-table-column label="方向" width="75"><template #default="{row}">{{ Number(row.direction) === 1 ? '入库' : '出库' }}</template></el-table-column>
        <el-table-column prop="itemCode" label="物料编码" width="120" />
        <el-table-column prop="itemName" label="物料名称" min-width="130" />
        <el-table-column prop="unit" label="单位" width="65" />
        <el-table-column prop="qty" label="数量" width="90" />
        <el-table-column label="单价" width="90"><template #default="{row}">{{ money(row.price) }}</template></el-table-column>
        <el-table-column label="金额" width="100"><template #default="{row}">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column prop="batchNo" label="批次" width="110" />
        <el-table-column label="记账状态" width="95">
          <template #default="{row}"><el-tag :type="flowStatusType(row.status)" size="small">{{ flowStatusText(row.status) }}</el-tag></template>
        </el-table-column>
      </el-table>
    </div>
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">关闭</el-button>
      <el-button v-if="Number(receipt.status) === RECEIPT_STATUS.WAIT_CHECK && canConfirm" type="success" :loading="saving" @click="doConfirm">确认入库</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getReceipt, confirmReceipt } from '../api/purchaseReceipts'
import { PERMISSION_ACTION, RECEIPT_STATUS } from '../constants/business'
import { enumOptions } from '../utils/options'
import { hasPermission } from '../utils/auth'

const props = defineProps({ modelValue: Boolean, receiptId: [Number, String] })
const emit = defineEmits(['update:modelValue', 'confirmed'])
const loading = ref(false), saving = ref(false)
const detail = ref({})

const receipt = computed(() => detail.value.receipt || {})
const po = computed(() => detail.value.po || {})
const items = computed(() => detail.value.items || [])
const flows = computed(() => detail.value.flows || [])
const supplierName = computed(() => detail.value.supplierName || '')
const warehouseName = computed(() => detail.value.warehouseName || '')
const inspectorName = computed(() => detail.value.inspectorName || '')
const canConfirm = computed(() => hasPermission('/purchases?tab=purchase-receipts', PERMISSION_ACTION.APPROVE))

const receiptStatusOptions = computed(() => enumOptions('RECEIPT_STATUS'))
const statusText = value => receiptStatusOptions.value.find(item => Number(item.value) === Number(value))?.label || '—'
const statusType = value => ({ [RECEIPT_STATUS.WAIT_CHECK]: 'warning', [RECEIPT_STATUS.PART_PASS]: 'warning', [RECEIPT_STATUS.STORED]: 'success', [RECEIPT_STATUS.VOID]: 'info' }[Number(value)] || 'info')
const stockFlowStatusOptions = computed(() => enumOptions('STOCK_FLOW_STATUS'))
const flowStatusText = value => stockFlowStatusOptions.value.find(item => Number(item.value) === Number(value))?.label || (Number(value) === 20 ? '已记账' : Number(value) === 10 ? '待确认' : '—')
const flowStatusType = value => Number(value) === 20 ? 'success' : Number(value) === 10 ? 'warning' : 'info'
const money = v => v == null ? '—' : '¥' + Number(v).toFixed(2)

async function load() {
  if (!props.receiptId) return
  loading.value = true
  try {
    const r = await getReceipt(props.receiptId)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '加载到货单详情失败')
    detail.value = r.data?.data || {}
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '加载到货单详情失败')
  } finally {
    loading.value = false
  }
}

async function doConfirm() {
  saving.value = true
  try {
    const r = await confirmReceipt(receipt.value.id)
    if (r.data?.code !== 0) throw new Error(r.data?.message || '确认入库失败')
    ElMessage.success('采购入库成功，库存与应付已生成')
    emit('confirmed')
    await load()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '确认入库失败')
  } finally {
    saving.value = false
  }
}

watch(() => props.modelValue, visible => { if (visible) { detail.value = {}; load() } })
</script>

<style scoped>
.seg-title { display: flex; align-items: center; gap: 8px; margin: 16px 0 10px; color: #1f3a5f; font-size: 14px }
.seg-title:first-child { margin-top: 0 }
.seg-title span { width: 24px; height: 24px; display: grid; place-items: center; border-radius: 50%; background: #eaf2fb; color: #2b6cb0; font-size: 11px; font-weight: 700 }
.reject-num { color: #f56c6c; font-weight: 600 }
</style>