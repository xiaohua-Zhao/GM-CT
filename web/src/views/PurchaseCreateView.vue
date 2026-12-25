<template>
  <section class="purchase-create-page" v-loading="loading">
    <div class="page-heading">
      <div>
        <p class="page-breadcrumb">采购管理 / 新增采购订单</p>
        <h1 class="page-title">新增采购订单</h1>
        <p class="page-desc">录入采购主单，维护采购明细和付款计划。档案数据统一通过弹框选择。</p>
      </div>
      <div class="page-actions"><el-button @click="router.push('/purchases')">返回采购列表</el-button></div>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="left" label-width="112px">
      <section class="content-panel detail-section">
        <div class="detail-title"><span>01</span><div><strong>采购基础信息</strong><small>供应商、需求来源和日期</small></div></div>
        <div class="grid3">
          <el-form-item label="采购单号" prop="poNo"><el-input v-model="form.poNo" disabled class="auto-code-input" placeholder="保存后由系统自动生成" /></el-form-item>
          <el-form-item label="供应商" prop="supplierId">
            <div class="picker-field"><el-input :model-value="supplierDisplay" disabled placeholder="请选择启用供应商" /><el-button @click="openLookup('supplier')">选择</el-button></div>
          </el-form-item>
          <el-form-item label="供应商联系人"><el-input :model-value="supplierContact || '—'" disabled /></el-form-item>
          <el-form-item label="供应商电话"><el-input :model-value="supplierPhone || '—'" disabled /></el-form-item>
          <el-form-item label="供应商地址" class="wide"><el-input :model-value="supplierAddress || '—'" disabled /></el-form-item>
          <el-form-item label="需求来源" prop="sourceType">
            <el-select v-model="form.sourceType" style="width:100%" @change="onSourceTypeChange"><el-option v-for="item in purchaseSourceOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select>
          </el-form-item>
          <el-form-item v-if="form.sourceType === 1" label="关联订单" prop="orderId" required>
            <div class="picker-field"><el-input :model-value="orderDisplay" disabled placeholder="请选择可做且尚未投产的订单" /><el-button @click="openLookup('order')">选择</el-button></div>
          </el-form-item>
          <el-form-item v-if="form.sourceType === 2" label="关联计划" prop="prodPlanId" required>
            <div class="picker-field"><el-input :model-value="planDisplay" disabled placeholder="请选择生产计划" /><el-button @click="openLookup('plan')">选择</el-button></div>
          </el-form-item>
          <el-form-item label="归属部门" prop="deptId">
            <div class="picker-field"><el-input :model-value="deptDisplay" disabled placeholder="请选择部门" /><el-button @click="openLookup('dept')">选择</el-button></div>
          </el-form-item>
          <el-form-item label="采购类型"><el-select v-model="form.poType" style="width:100%"><el-option v-for="item in purchaseTypeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
          <el-form-item label="采购员" prop="buyerId">
            <div class="picker-field"><el-input :model-value="buyerDisplay" disabled placeholder="请选择采购员" /><el-button @click="openLookup('staff')">选择</el-button></div>
          </el-form-item>
          <el-form-item label="采购日期" prop="poDate"><el-date-picker v-model="form.poDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="预计到货"><el-date-picker v-model="form.expectArriveDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="汇总入库单号"><el-input v-model="form.stockInNo" disabled placeholder="入库后由仓储回写" /></el-form-item>
        </div>
      </section>

      <section class="content-panel detail-section">
        <div class="detail-title"><span>02</span><div><strong>金额与到货控制</strong><small>数量和金额由明细汇总，税率按百分号输入</small></div></div>
        <div class="grid3">
          <el-form-item label="采购数量"><el-input-number v-model="form.qtyTotal" :min="0" :precision="2" disabled style="width:100%" /></el-form-item>
          <el-form-item label="采购金额"><el-input-number v-model="form.amount" :min="0" :precision="2" disabled style="width:100%" /></el-form-item>
          <el-form-item label="税率(%)">
            <el-select v-model="taxRatePercent" filterable allow-create default-first-option placeholder="请选择税率" style="width:100%">
              <el-option v-for="rate in taxRatePercentOptions" :key="rate" :label="rate + '%'" :value="rate" />
            </el-select>
          </el-form-item>
          <el-form-item label="价税合计"><el-input-number v-model="form.amountTax" :min="0" :precision="2" disabled style="width:100%" /></el-form-item>
          <el-form-item label="已到货数量"><div class="picker-field"><el-input-number v-model="form.qtyReceived" :min="0" :precision="2" disabled style="width:100%" /><span class="progress-tip">{{ receivedProgress }}</span></div></el-form-item>
          <el-form-item label="采购状态"><el-select v-model="form.status" disabled style="width:100%"><el-option v-for="item in purchaseStatusOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
          <el-form-item label="审核人"><el-input :model-value="auditByText" disabled placeholder="审核通过后回写" /></el-form-item>
          <el-form-item label="审核时间"><el-input :model-value="form.auditTime || '—'" disabled placeholder="审核通过后回写" /></el-form-item>
          <el-form-item label="备注" class="wide"><el-input v-model="form.remark" type="textarea" :rows="3" /></el-form-item>
        </div>
      </section>
    </el-form>

    <section class="content-panel detail-section">
      <div class="section-heading"><div class="detail-title compact"><span>03</span><div><strong>采购明细</strong><small>保存采购订单时一起提交</small></div></div><el-button type="primary" plain @click="openItemCreate">新增采购明细</el-button></div>
      <el-table :data="draftItems" border empty-text="尚未新增采购明细">
        <el-table-column prop="materialCode" label="材料编码" width="125" />
        <el-table-column prop="materialName" label="材料名称" min-width="145" />
        <el-table-column prop="spec" label="规格" width="105" />
        <el-table-column prop="color" label="颜色" width="90" />
        <el-table-column prop="part" label="部位" width="85" />
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column prop="qty" label="数量" width="85" />
        <el-table-column label="单价" width="95"><template #default="{ row }">{{ money(row.price) }}</template></el-table-column>
        <el-table-column label="金额" width="105"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column label="税率" width="80"><template #default="{ row }">{{ percent(row.taxRate) }}</template></el-table-column>
        <el-table-column prop="arriveDate" label="行交期" width="105" />
        <el-table-column prop="qtyReceived" label="已到货" width="85" />
        <el-table-column prop="batchNo" label="批次/缸号" width="110" />
        <el-table-column label="操作" width="125" fixed="right"><template #default="{ row }"><el-button link type="primary" @click="openItemEdit(row)">编辑</el-button><el-button link type="danger" @click="removeItem(row)">删除</el-button></template></el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="section-heading"><div class="detail-title compact"><span>04</span><div><strong>付款计划</strong><small>保存采购订单时一起提交并关联供应商</small></div></div><el-button type="primary" plain @click="openPlanCreate">新增付款计划</el-button></div>
      <el-table :data="draftPlans" border empty-text="尚未新增付款计划">
        <el-table-column prop="planNo" label="计划单号" width="150" />
        <el-table-column prop="seqNo" label="节点" width="70" />
        <el-table-column label="节点类型" width="120"><template #default="{ row }">{{ optionText(planNodeOptions, row.nodeType) }}</template></el-table-column>
        <el-table-column prop="planDate" label="计划日期" width="110" />
        <el-table-column label="计划金额" width="115"><template #default="{ row }">{{ money(row.planAmount) }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }">{{ optionText(planStatusOptions, row.status) }}</template></el-table-column>
        <el-table-column label="操作" width="125"><template #default="{ row }"><el-button link type="primary" @click="openPlanEdit(row)">编辑</el-button><el-button link type="danger" @click="removePlan(row)">删除</el-button></template></el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section"><div class="detail-title"><span>05</span><div><strong>关联发票</strong><small>采购订单保存后可关联进项发票</small></div></div><el-empty description="采购订单保存后，可在详情页查看关联发票" :image-size="72" /></section>
    <div class="submit-bar"><el-button @click="router.push('/purchases')">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存采购订单及明细</el-button></div>

    <LookupPickerDialog v-model="lookupDialog" :title="lookupConfig.title" :rows="lookupConfig.rows" :columns="lookupConfig.columns" :filters="lookupConfig.filters" :selected-key="lookupConfig.selectedKey" @confirm="confirmLookup" />

    <el-dialog v-model="itemDialog" :title="itemEditingKey ? '编辑采购明细' : '新增采购明细'" width="780px" destroy-on-close>
      <el-form :model="itemForm" label-position="left" label-width="100px"><div class="grid2">
        <el-form-item label="物料" required><div class="picker-field"><el-input :model-value="materialDisplay" disabled placeholder="请选择启用材料" /><el-button @click="openLookup('material')">选择</el-button></div></el-form-item>
        <el-form-item label="材料编码"><el-input v-model="itemForm.materialCode" disabled /></el-form-item>
        <el-form-item label="材料名称"><el-input v-model="itemForm.materialName" disabled /></el-form-item>
        <el-form-item label="规格"><el-input v-model="itemForm.spec" disabled /></el-form-item>
        <el-form-item label="颜色"><el-input v-model="itemForm.color" disabled /></el-form-item>
        <el-form-item label="单位"><el-input v-model="itemForm.unit" disabled /></el-form-item>
        <el-form-item label="部位"><el-input v-model="itemForm.part" placeholder="整件/前片/后片/领/袖/口袋" /></el-form-item>
        <el-form-item label="数量" required><el-input-number v-model="itemForm.qty" :min="0.01" :precision="2" :controls="false" placeholder="请输入数量" style="width:100%" @change="syncItemAmount" /></el-form-item>
        <el-form-item label="单价"><el-input-number v-model="itemForm.price" :min="0" :precision="4" :controls="false" placeholder="请输入单价" style="width:100%" @change="syncItemAmount" /></el-form-item>
        <el-form-item label="金额"><el-input-number v-model="itemForm.amount" :min="0" :precision="2" :controls="false" disabled style="width:100%" /></el-form-item>
        <el-form-item label="行税率(%)"><el-input :model-value="percent(form.taxRate)" disabled /></el-form-item>
        <el-form-item label="行交期"><el-date-picker v-model="itemForm.arriveDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="已到货"><el-input-number v-model="itemForm.qtyReceived" :min="0" :precision="2" disabled style="width:100%" /></el-form-item>
        <el-form-item label="批次/缸号"><el-input v-model="itemForm.batchNo" disabled placeholder="到货入库后回写" /></el-form-item>
        <el-form-item label="备注" class="wide"><el-input v-model="itemForm.remark" type="textarea" :rows="2" /></el-form-item>
      </div></el-form>
      <template #footer><el-button @click="itemDialog = false">取消</el-button><el-button type="primary" @click="saveDraftItem">确定</el-button></template>
    </el-dialog>

    <el-dialog v-model="planDialog" :title="planEditingKey ? '编辑付款计划' : '新增付款计划'" width="720px" destroy-on-close>
      <el-form :model="planForm" label-position="left" label-width="110px"><div class="grid2">
        <el-form-item label="计划单号"><el-input v-model="planForm.planNo" disabled placeholder="由系统自动生成，无需填写" /></el-form-item>
        <el-form-item label="节点序号"><el-input-number v-model="planForm.seqNo" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="节点类型"><el-select v-model="planForm.nodeType" style="width:100%"><el-option v-for="item in planNodeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
        <el-form-item label="计划日期"><el-date-picker v-model="planForm.planDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="计划金额"><el-input-number v-model="planForm.planAmount" :min="0" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="状态"><el-select v-model="planForm.status" style="width:100%"><el-option v-for="item in planStatusOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
        <el-form-item label="备注" class="wide"><el-input v-model="planForm.remark" type="textarea" :rows="2" /></el-form-item>
      </div></el-form>
      <template #footer><el-button @click="planDialog = false">取消</el-button><el-button type="primary" @click="saveDraftPlan">确定</el-button></template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createOne } from '../api/crud'
import { loadLookupData, lookupDefinitions } from '../api/lookups'
import { createPurchaseItem, createPurchasePlan, getEligiblePurchaseOrders, getEnabledSuppliers } from '../api/purchaseDetail'
import { dictOptions, enumOptions } from '../utils/options'
import { getStoredUser } from '../utils/auth'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'

const router = useRouter()
const loading = ref(false), saving = ref(false), formRef = ref(null)
const supplierOptions = ref([]), staffOptions = ref([]), deptOptions = ref([]), materialOptions = ref([])
const planOptions = ref([]), allOrders = ref([]), eligibleOrders = ref([])
const draftItems = ref([]), draftPlans = ref([])
const itemDialog = ref(false), planDialog = ref(false), itemEditingKey = ref(null), planEditingKey = ref(null)
const itemForm = reactive({}), planForm = reactive({})
const lookupDialog = ref(false), lookupType = ref(''), lookupPicked = ref(null)
let seq = 1

const today = () => new Date().toLocaleDateString('sv-SE')
const form = reactive({
  poNo: '', supplierId: null, sourceType: 1, orderId: null, prodPlanId: null,
  deptId: null, buyerId: null, poType: 1, poDate: today(), expectArriveDate: null,
  qtyTotal: 0, amount: 0, taxRate: 0.13, amountTax: 0, qtyReceived: 0, status: 10,
  stockInNo: '', currency: 'CNY', auditBy: null, auditTime: null, remark: ''
})
const rules = {
  supplierId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  poDate: [{ required: true, message: '请选择采购日期', trigger: 'change' }]
}
const purchaseTypeOptions = computed(() => {
  const rows = dictOptions('PURCHASE_TYPE')
  return rows.length ? rows : [{ value: 1, label: '面料' }, { value: 2, label: '辅料' }, { value: 3, label: '包装' }, { value: 4, label: '外协' }]
})
const purchaseStatusOptions = computed(() => {
  const rows = enumOptions('PURCHASE_STATUS')
  return rows.length ? rows : [{ value: 10, label: '待评审' }, { value: 15, label: '待重新评审' }, { value: 20, label: '评审通过' }, { value: 30, label: '部分到货' }, { value: 40, label: '已到货' }, { value: 50, label: '已入库' }, { value: 90, label: '已关闭' }]
})
const purchaseSourceOptions = computed(() => {
  const rows = enumOptions('PURCHASE_SOURCE_TYPE')
  return rows.length ? rows : [{ value: 1, label: '订单采购' }, { value: 2, label: '计划补料' }, { value: 3, label: '备货' }]
})
const planNodeOptions = computed(() => dictOptions('FIN_PLAN_NODE'))
const planStatusOptions = computed(() => enumOptions('FIN_PLAN_STATUS'))
// 税率下拉：常用增值税率，允许手工输入其他税率。
const taxRatePercentOptions = [0, 1, 3, 5, 6, 9, 13]
const taxRatePercent = computed({
  get: () => Number(((form.taxRate ?? 0.13) * 100).toFixed(2)),
  set: value => {
    form.taxRate = Number(value || 0) / 100
    form.amountTax = Number((Number(form.amount || 0) * (1 + Number(form.taxRate || 0))).toFixed(2))
  }
})
const itemTaxRatePercent = computed({
  get: () => Number(((itemForm.taxRate ?? form.taxRate ?? 0.13) * 100).toFixed(2)),
  set: value => { itemForm.taxRate = Number(value || 0) / 100 }
})
const receivedProgress = computed(() => {
  const total = Number(form.qtyTotal || 0)
  const received = Number(form.qtyReceived || 0)
  return total > 0 ? (received / total * 100).toFixed(1) + '%' : '0.0%'
})
const supplierDisplay = computed(() => {
  const row = supplierOptions.value.find(item => Number(item.id) === Number(form.supplierId))
  return row ? [row.supCode, row.supName].filter(Boolean).join(' ') : ''
})
const supplierContact = computed(() => supplierOptions.value.find(item => Number(item.id) === Number(form.supplierId))?.contact || '')
const supplierPhone = computed(() => supplierOptions.value.find(item => Number(item.id) === Number(form.supplierId))?.phone || '')
const supplierAddress = computed(() => supplierOptions.value.find(item => Number(item.id) === Number(form.supplierId))?.address || '')
const sourceOrder = computed(() => form.sourceType === 1 ? eligibleOrders.value.find(item => Number(item.id) === Number(form.orderId)) : null)
const sourcePlan = computed(() => form.sourceType === 2 ? planOptions.value.find(item => Number(item.id) === Number(form.prodPlanId)) : null)
// 订单采购/计划补料跟随来源单据所属公司，避免带出登录人所在集团部门。
const sourceCompanyId = computed(() => {
  if (sourceOrder.value) return Number(sourceOrder.value.companyId || 0) || null
  if (sourcePlan.value) {
    const planCompanyId = Number(sourcePlan.value.companyId || 0)
    if (planCompanyId) return planCompanyId
    const relatedOrder = allOrders.value.find(item => Number(item.id) === Number(sourcePlan.value.orderId))
    return Number(relatedOrder?.companyId || 0) || null
  }
  return null
})
const sourcePreferredDeptId = computed(() => {
  const preferred = sourceOrder.value?.deptId ?? sourcePlan.value?.deptId ?? sourceCompanyId.value
  return preferred ? Number(preferred) : null
})
const deptRows = computed(() => {
  const companyId = sourceCompanyId.value
  if (!companyId) return deptOptions.value
  const rows = deptOptions.value.filter(item => Number(item.companyId) === companyId)
  return rows.length ? rows : deptOptions.value
})
const deptDisplay = computed(() => {
  const row = deptOptions.value.find(item => Number(item.id) === Number(form.deptId))
  return row ? [row.deptCode, row.deptName].filter(Boolean).join(' ') : ''
})
const buyerDisplay = computed(() => {
  const row = staffOptions.value.find(item => Number(item.id) === Number(form.buyerId))
  return row ? [row.staffCode, row.staffName].filter(Boolean).join(' ') : ''
})
const auditByText = computed(() => {
  const row = staffOptions.value.find(item => Number(item.id) === Number(form.auditBy))
  return row ? [row.staffCode, row.staffName].filter(Boolean).join(' ') : '—'
})
const selectedOrder = computed(() => eligibleOrders.value.find(item => Number(item.id) === Number(form.orderId)))
const orderDisplay = computed(() => {
  const row = selectedOrder.value
  return row ? [row.orderNo, row.orderName].filter(Boolean).join(' · ') : ''
})
const planOrderNo = plan => allOrders.value.find(item => Number(item.id) === Number(plan.orderId))?.orderNo || ''
const planDisplay = computed(() => {
  const plan = planOptions.value.find(item => Number(item.id) === Number(form.prodPlanId))
  return plan ? [plan.prodPlanNo, planOrderNo(plan)].filter(Boolean).join(' · ') : ''
})
const enabledMaterials = computed(() => materialOptions.value.filter(item => Number(item.status ?? 1) === 1))
const materialDisplay = computed(() => {
  const row = enabledMaterials.value.find(item => Number(item.id) === Number(itemForm.materialId))
  return row ? [row.matCode, row.matName].filter(Boolean).join(' ') : ''
})
const planRows = computed(() => planOptions.value.map(row => ({ ...row, orderNoText: planOrderNo(row) })))
const lookupConfig = computed(() => {
  const common = (title, rows, columns, filters, selectedKey) => ({ title, rows, columns, filters, selectedKey })
  if (lookupType.value === 'supplier') {
    return common('选择供应商', supplierOptions.value, [
      { prop: 'supCode', label: '供应商编码', width: 135 }, { prop: 'supName', label: '供应商名称', minWidth: 180 },
      { prop: 'contact', label: '联系人', width: 120 }, { prop: 'phone', label: '联系电话', width: 145 }, { prop: 'address', label: '地址', minWidth: 200 }
    ], [{ prop: 'supName', label: '供应商名称' }, { prop: 'supCode', label: '供应商编码' }], form.supplierId)
  }
  if (lookupType.value === 'order') {
    return common('选择关联订单', eligibleOrders.value, [
      { prop: 'orderNo', label: '订单编码', width: 150 }, { prop: 'orderName', label: '订单名称（款号）', minWidth: 170 },
      { prop: 'unitName', label: '客户名称', minWidth: 160 }, { prop: 'reviewResultText', label: '评审', width: 85 },
      { prop: 'statusText', label: '订单状态', width: 110 }, { prop: 'orderDate', label: '下单日期', width: 110 }
    ], [{ prop: 'unitName', label: '客户名称' }, { prop: 'orderNo', label: '订单编码' }, { prop: 'orderName', label: '订单名称（款号）' }], form.orderId)
  }
  if (lookupType.value === 'plan') {
    return common('选择关联生产计划', planRows.value, [
      { prop: 'prodPlanNo', label: '计划单号', width: 155 }, { prop: 'orderNoText', label: '订单号', width: 150 },
      { prop: 'prodQty', label: '计划数量', width: 100 }, { prop: 'startDate', label: '开工日期', width: 110 }, { prop: 'endDate', label: '完工日期', width: 110 }
    ], [{ prop: 'prodPlanNo', label: '计划单号' }, { prop: 'orderNoText', label: '订单号' }], form.prodPlanId)
  }
  if (lookupType.value === 'dept') {
    return common('选择归属部门', deptRows.value, [
      { prop: 'deptCode', label: '部门编码', width: 140 }, { prop: 'deptName', label: '部门名称', minWidth: 180 }
    ], [{ prop: 'deptName', label: '部门名称' }, { prop: 'deptCode', label: '部门编码' }], form.deptId)
  }
  if (lookupType.value === 'staff') {
    return common('选择采购员', staffOptions.value, [
      { prop: 'staffCode', label: '工号', width: 130 }, { prop: 'staffName', label: '姓名', width: 130 }, { prop: 'phone', label: '电话', minWidth: 150 }
    ], [{ prop: 'staffName', label: '人员姓名' }, { prop: 'staffCode', label: '工号' }], form.buyerId)
  }
  if (lookupType.value === 'material') {
    return common('选择物料', enabledMaterials.value, [
      { prop: 'matCode', label: '材料编码', width: 140 }, { prop: 'matName', label: '材料名称', minWidth: 180 },
      { prop: 'spec', label: '规格', width: 130 }, { prop: 'color', label: '颜色', width: 100 }, { prop: 'unit', label: '单位', width: 70 },
      { prop: 'stdPrice', label: '标准单价', width: 100 }, { prop: 'taxRate', label: '税率', width: 90 }
    ], [{ prop: 'matName', label: '材料名称' }, { prop: 'matCode', label: '材料编码' }, { prop: 'spec', label: '规格' }], itemForm.materialId)
  }
  return common('选择数据', [], [], [], null)
})

const optionText = (options, value) => {
  const rows = Array.isArray(options) ? options : (options?.value || [])
  return rows.find(item => item.value === value)?.label || value || '—'
}
const percent = value => (Number(value || 0) * 100).toFixed(2) + '%'
const money = value => value == null ? '—' : '¥' + Number(value).toFixed(2)
const optionLabel = (key, row) => lookupDefinitions[key]?.label(row) || row?.id
const supplierLabel = id => {
  const row = supplierOptions.value.find(item => Number(item.id) === Number(id))
  return row ? optionLabel('suppliers', row) : ''
}
const extractList = response => Array.isArray(response?.data?.data) ? response.data.data : (response?.data?.data?.records || [])

async function loadEligibleOrders() {
  try {
    const response = await getEligiblePurchaseOrders()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询可关联订单失败')
    eligibleOrders.value = (response.data?.data || []).map(row => ({
      ...row,
      reviewResultText: optionText(enumOptions('ORDER_REVIEW'), row.reviewResult),
      statusText: optionText(enumOptions('ORDER_STATUS'), row.status)
    }))
  } catch (e) {
    eligibleOrders.value = []
    ElMessage.error(e?.response?.data?.message || e?.message || '查询可关联订单失败')
  }
}

async function loadAll() {
  loading.value = true
  try {
    const [sup, staff, dept, material, plans, orders] = await Promise.all([
      getEnabledSuppliers(), loadLookupData('staffs'), loadLookupData('depts'),
      loadLookupData('materials'), loadLookupData('prodPlans'), loadLookupData('orders')
    ])
    supplierOptions.value = extractList(sup)
    staffOptions.value = staff || []
    deptOptions.value = dept || []
    materialOptions.value = material || []
    planOptions.value = plans || []
    allOrders.value = orders || []
    const user = getStoredUser() || {}
    if (!form.deptId) form.deptId = user.deptId ?? null
    if (!form.buyerId) form.buyerId = user.id ?? null
    await loadEligibleOrders()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '加载关联数据失败')
  } finally {
    loading.value = false
  }
}

function syncDeptFromSource() {
  const companyId = sourceCompanyId.value
  if (!companyId) return
  const preferred = sourcePreferredDeptId.value
  const valid = preferred && deptOptions.value.some(item => Number(item.id) === preferred && Number(item.companyId) === companyId)
  form.deptId = valid ? preferred : companyId
}
function onSourceTypeChange(value) {
  if (value !== 1) { form.orderId = null; lookupPicked.value = null }
  if (value !== 2) form.prodPlanId = null
  if (value === 3) {
    form.orderId = null
    form.prodPlanId = null
  }
  syncDeptFromSource()
}

async function openLookup(type) {
  lookupType.value = type
  lookupPicked.value = null
  if (type === 'order') await loadEligibleOrders()
  lookupDialog.value = true
}

function confirmLookup(row) {
  if (!row) return
  lookupPicked.value = row
  if (lookupType.value === 'supplier') form.supplierId = row.id
  if (lookupType.value === 'order') { form.orderId = row.id; syncDeptFromSource() }
  if (lookupType.value === 'plan') { form.prodPlanId = row.id; syncDeptFromSource() }
  if (lookupType.value === 'dept') form.deptId = row.id
  if (lookupType.value === 'staff') form.buyerId = row.id
  if (lookupType.value === 'material') applyMaterialToItem(row)
  lookupDialog.value = false
}

function applyMaterialToItem(material) {
  itemForm.materialId = material.id
  itemForm.materialCode = material.matCode || ''
  itemForm.materialName = material.matName || ''
  itemForm.spec = material.spec || ''
  itemForm.color = material.color || ''
  itemForm.unit = material.unit || '米'
  itemForm.price = Number(material.stdPrice || 0)
  // 行税率跟随采购主单税率，不再带出物料自身税率。
  itemForm.taxRate = form.taxRate ?? 0.13
  syncItemAmount()
}

function openItemCreate() {
  itemEditingKey.value = null
  Object.keys(itemForm).forEach(key => delete itemForm[key])
  Object.assign(itemForm, {
    _key: 'item-' + seq++, materialId: null, materialCode: '', materialName: '', spec: '', color: '',
    // 数量、单价不预置默认值，避免误提交 0.01 等占位数据。
    part: '整件', unit: '米', qty: null, price: null, amount: 0, taxRate: form.taxRate ?? 0.13,
    qtyReceived: 0, arriveDate: '', batchNo: '', remark: ''
  })
  itemDialog.value = true
}

// 编辑明细时行税率仍跟随采购主单税率。
function openItemEdit(row) {
  itemEditingKey.value = row._key
  Object.keys(itemForm).forEach(key => delete itemForm[key])
  Object.assign(itemForm, row, { taxRate: form.taxRate ?? 0.13 })
  itemDialog.value = true
}

function syncItemAmount() {
  itemForm.amount = Number((Number(itemForm.qty || 0) * Number(itemForm.price || 0)).toFixed(2))
}

function syncDraftTotals() {
  form.qtyTotal = Number(draftItems.value.reduce((sum, row) => sum + Number(row.qty || 0), 0).toFixed(2))
  form.amount = Number(draftItems.value.reduce((sum, row) => sum + Number(row.amount || 0), 0).toFixed(2))
  form.amountTax = Number((form.amount * (1 + Number(form.taxRate || 0))).toFixed(2))
}

function saveDraftItem() {
  if (!itemForm.materialId) return ElMessage.warning('请选择物料')
  if (Number(itemForm.qty || 0) <= 0) return ElMessage.warning('采购数量必须大于0')
  // 保存时行税率统一取采购主单税率。
  itemForm.taxRate = form.taxRate ?? 0.13
  syncItemAmount()
  const copy = JSON.parse(JSON.stringify(itemForm))
  const index = draftItems.value.findIndex(item => item._key === itemEditingKey.value)
  if (index >= 0) draftItems.value[index] = copy
  else draftItems.value.push(copy)
  syncDraftTotals()
  itemDialog.value = false
}

function removeItem(row) {
  draftItems.value = draftItems.value.filter(item => item._key !== row._key)
  syncDraftTotals()
}

function openPlanCreate() {
  planEditingKey.value = null
  Object.keys(planForm).forEach(key => delete planForm[key])
  Object.assign(planForm, {
    _key: 'plan-' + seq++, planNo: '', seqNo: draftPlans.value.length + 1, nodeType: 1,
    planDate: '', planAmount: 0, status: 0, remark: ''
  })
  planDialog.value = true
}

function openPlanEdit(row) {
  planEditingKey.value = row._key
  Object.keys(planForm).forEach(key => delete planForm[key])
  Object.assign(planForm, row)
  planDialog.value = true
}

function saveDraftPlan() {
  if (!planForm.planDate) return ElMessage.warning('请填写计划日期')
  const copy = JSON.parse(JSON.stringify(planForm))
  const index = draftPlans.value.findIndex(item => item._key === planEditingKey.value)
  if (index >= 0) draftPlans.value[index] = copy
  else draftPlans.value.push(copy)
  planDialog.value = false
}

function removePlan(row) {
  draftPlans.value = draftPlans.value.filter(item => item._key !== row._key)
}

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  if (form.sourceType === 1 && !form.orderId) return ElMessage.warning('订单采购必须选择关联订单')
  if (form.sourceType === 2 && !form.prodPlanId) return ElMessage.warning('计划补料必须选择关联计划')
  saving.value = true
  try {
    const response = await createOne('/pu/orders', { ...form, poNo: '', currency: 'CNY' })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存采购订单失败')
    const created = response.data.data || {}
    const poId = created.id
    const poNo = created.poNo || ''
    const errors = []
    // 逐条顺序保存，避免同一采购单并发新增明细时锁表和汇总冲突，并保留每条失败原因。
    for (const row of draftItems.value) {
      const { _key, ...payload } = row
      try {
        const itemRes = await createPurchaseItem({ ...payload, poId, deptId: form.deptId })
        if (itemRes.data?.code !== 0) errors.push(itemRes.data?.message || `明细 ${payload.materialCode || ''} 保存失败`)
      } catch (e) {
        errors.push(e?.response?.data?.message || e?.message || `明细 ${payload.materialCode || ''} 保存失败`)
      }
    }
    for (const row of draftPlans.value) {
      const { _key, ...payload } = row
      try {
        const planRes = await createPurchasePlan({
          ...payload, deptId: form.deptId, direction: 2, sourceType: 2, sourceId: poId, sourceNo: poNo,
          partnerType: 2, partnerId: form.supplierId, partnerName: supplierLabel(form.supplierId), paidAmount: 0
        })
        if (planRes.data?.code !== 0) errors.push(planRes.data?.message || '付款计划保存失败')
      } catch (e) {
        errors.push(e?.response?.data?.message || e?.message || '付款计划保存失败')
      }
    }
    if (errors.length) ElMessage.warning(`采购单已保存，但有 ${errors.length} 条明细或付款计划提交失败：${errors[0]}`)
    else ElMessage.success('采购订单、明细和付款计划已保存')
    await router.push('/purchases/' + poId)
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '保存采购订单失败')
  } finally {
    saving.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped>
.page-breadcrumb{margin:0 0 7px;color:#2b6cb0;font-size:12px}
.detail-section{margin-bottom:14px}
.detail-title{display:flex;align-items:center;gap:12px;margin-bottom:16px;padding-bottom:12px;border-bottom:1px solid #edf0f4}
.detail-title>span{width:32px;height:32px;display:grid;place-items:center;border-radius:50%;background:#eaf2fb;color:#2b6cb0;font-size:11px;font-weight:700}
.detail-title strong{display:block;color:#1f3a5f;font-size:15px}
.detail-title small{display:block;margin-top:3px;color:#98a2b3;font-size:11px}
.detail-title.compact{margin:0;padding:0;border:0}
.section-heading{display:flex;justify-content:space-between;align-items:center;margin-bottom:14px}
.grid3{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:0 18px}
.grid2{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 18px;max-height:60vh;overflow-y:auto}
.wide{grid-column:1/-1}
.grid3 :deep(.el-form-item__label),.grid2 :deep(.el-form-item__label){justify-content:flex-start}
.picker-field{display:flex;gap:8px;width:100%}
.picker-field .el-input{flex:1}
.progress-tip{color:#909399;font-size:12px;white-space:nowrap}
.submit-bar{position:sticky;bottom:0;z-index:2;display:flex;justify-content:flex-end;gap:9px;padding:13px 16px;border:1px solid #e4e7ed;border-radius:8px;background:rgba(255,255,255,.96);box-shadow:0 -4px 16px rgba(31,58,95,.08)}
@media(max-width:1050px){.grid3{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:680px){.grid3,.grid2{grid-template-columns:1fr}}
</style>
