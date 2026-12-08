<template>
  <section class="purchase-detail-page" v-loading="loading">
    <div class="page-heading">
      <div><p class="page-breadcrumb">采购管理 / 采购订单详情</p>
        <h1 class="page-title">{{ order.poNo || '采购订单详情' }}</h1>
        <p class="page-desc">维护采购主单、采购明细和付款计划；实际付款进度由财务模块维护，本页只读展示。</p></div>
      <div class="page-actions">
        <el-button @click="router.push('/purchases')">返回采购列表</el-button>
        <el-button @click="loadAll">刷新</el-button>
        <el-button type="primary" :loading="saving" @click="saveOrder">保存采购订单</el-button>
      </div>
    </div>

    <el-form ref="formRef" :model="order" :rules="rules" label-position="left" label-width="106px">
      <section class="content-panel detail-section">
        <div class="detail-title"><span>01</span>
          <div><strong>采购基础信息</strong><small>供应商、关联订单和日期</small></div>
        </div>
        <div class="grid3">
          <el-form-item label="采购单号" prop="poNo">
            <el-input v-model="order.poNo" disabled class="auto-code-input" placeholder="由系统自动生成" />
          </el-form-item>
          <el-form-item label="供应商" prop="supplierId">
            <div class="picker-field">
              <el-input :model-value="supplierDisplay" disabled placeholder="请选择启用供应商" />
              <el-button @click="openLookup('supplier')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="供应商联系人"><el-input :model-value="supplierContact || '—'" disabled /></el-form-item>
          <el-form-item label="供应商电话"><el-input :model-value="supplierPhone || '—'" disabled /></el-form-item>
          <el-form-item label="供应商地址" class="wide"><el-input :model-value="supplierAddress || '—'" disabled /></el-form-item>
          <el-form-item label="需求来源" required>
            <el-select v-model="order.sourceType" style="width:100%" @change="onSourceTypeChange">
              <el-option v-for="item in purchaseSourceOptions" :key="item.value" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item v-if="order.sourceType === 1" label="关联订单" required>
            <div class="picker-field">
              <el-input :model-value="orderDisplay" disabled placeholder="请选择可做的未投产订单" />
              <el-button @click="openLookup('order')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item v-if="order.sourceType === 2" label="关联计划" required>
            <div class="picker-field">
              <el-input :model-value="planDisplay" disabled placeholder="请选择生产计划" />
              <el-button @click="openLookup('plan')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="归属部门">
            <div class="picker-field">
              <el-input :model-value="deptDisplay" disabled placeholder="请选择部门" />
              <el-button @click="openLookup('dept')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="采购类型">
            <el-select v-model="order.poType" style="width:100%">
              <el-option v-for="item in purchaseTypeOptions" :key="item.value" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item label="采购员">
            <div class="picker-field">
              <el-input :model-value="buyerDisplay" disabled placeholder="请选择采购员" />
              <el-button @click="openLookup('staff')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="采购日期" prop="poDate">
            <el-date-picker v-model="order.poDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
          </el-form-item>
          <el-form-item label="预计到货">
            <el-date-picker v-model="order.expectArriveDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
          </el-form-item>
          <el-form-item label="汇总入库单号">
            <el-input v-model="order.stockInNo" disabled />
          </el-form-item>
          <el-form-item label="币种">
            <el-input v-model="order.currency" disabled />
          </el-form-item>
        </div>
      </section>
      <section class="content-panel detail-section">
        <div class="detail-title"><span>02</span>
          <div><strong>金额与到货控制</strong><small>采购金额、到货数量和状态</small></div>
        </div>
        <div class="grid3">
          <el-form-item label="采购数量">
            <el-input-number v-model="order.qtyTotal" :min="0" :precision="2" disabled style="width:100%"/>
          </el-form-item>
          <el-form-item label="采购金额">
            <el-input-number v-model="order.amount" :min="0" :precision="2" disabled style="width:100%"/>
          </el-form-item>
          <el-form-item label="税率(%)">
            <el-input-number v-model="purchaseTaxRatePercent" :min="0" :max="100" :precision="2" style="width:100%"/>
          </el-form-item>
          <el-form-item label="价税合计">
            <el-input-number v-model="order.amountTax" :min="0" :precision="2" disabled style="width:100%"/>
          </el-form-item>
          <el-form-item label="已到货数量">
            <div class="picker-field">
              <el-input-number v-model="order.qtyReceived" :min="0" :precision="2" disabled style="width:100%"/>
              <span class="picker-tip">{{ receivedProgress }}</span>
            </div>
          </el-form-item>
          <el-form-item label="采购状态">
            <el-select v-model="order.status" disabled style="width:100%">
              <el-option v-for="item in purchaseStatusOptions" :key="item.value" :label="item.label"
                         :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item label="审核人"><el-input :model-value="auditByText" disabled /></el-form-item>
          <el-form-item label="审核时间"><el-input :model-value="order.auditTime || '—'" disabled /></el-form-item>
          <el-form-item label="备注" class="wide">
            <el-input v-model="order.remark" type="textarea" :rows="3"/>
          </el-form-item>
        </div>
      </section>
    </el-form>

    <section class="content-panel detail-section">
      <div class="section-heading">
        <div class="detail-title compact"><span>03</span>
          <div><strong>采购明细</strong><small>维护物料、数量、价格和到货信息</small></div>
        </div>
        <el-button type="primary" plain @click="openItemCreate">新增采购明细</el-button>
      </div>
      <el-table :data="items" border empty-text="暂无采购明细">
        <el-table-column label="材料编码" width="130"><template #default="{row}">{{ row.materialCode || materialCodeOf(row.materialId) }}</template></el-table-column>
        <el-table-column label="材料名称" min-width="150"><template #default="{row}">{{ row.materialName || materialNameOf(row.materialId) }}</template></el-table-column>
        <el-table-column prop="spec" label="规格" width="105"/>
        <el-table-column prop="color" label="颜色" width="90"/>
        <el-table-column prop="part" label="部位" width="85"/>
        <el-table-column prop="unit" label="单位" width="70"/>
        <el-table-column prop="qty" label="数量" width="85"/>
        <el-table-column label="单价" width="95"><template #default="{row}">{{ money(row.price) }}</template></el-table-column>
        <el-table-column label="金额" width="105"><template #default="{row}">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column label="税率" width="80"><template #default="{row}">{{ percent(row.taxRate ?? order.taxRate) }}</template></el-table-column>
        <el-table-column prop="qtyReceived" label="已到货" width="85"/>
        <el-table-column prop="batchNo" label="批次/缸号" width="110"/>
        <el-table-column prop="arriveDate" label="行交期" width="105"/>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{row}">
            <el-button link type="primary" @click="openItemEdit(row)">编辑</el-button>
            <el-button link type="danger" :disabled="Number(row.qtyReceived || 0) > 0" @click="removeItem(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="section-heading">
        <div class="detail-title compact"><span>04</span>
          <div><strong>付款计划</strong><small>计划只安排预付款、中间款、尾款等节点，不代表已经发生付款</small></div>
        </div>
        <el-button type="primary" plain @click="openPlanCreate">新增付款计划</el-button>
      </div>
      <el-alert title="付款计划与实际付款相互独立；实际付款进度以财务模块的应付和付款流水为准。" type="info" show-icon :closable="false" style="margin-bottom:12px" />
      <el-table :data="plans" border empty-text="暂无付款计划">
        <el-table-column prop="planNo" label="计划单号" width="150"/>
        <el-table-column prop="seqNo" label="节点" width="70"/>
        <el-table-column label="节点类型" width="120">
          <template #default="{row}">{{ optionText(planNodeOptions, row.nodeType) }}</template>
        </el-table-column>
        <el-table-column prop="planDate" label="计划日期" width="110"/>
        <el-table-column label="计划金额" width="115">
          <template #default="{row}">{{ money(row.planAmount) }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="130">
          <template #default="{row}">
            <el-button link type="primary" @click="openPlanEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="removePlan(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="detail-title"><span>05</span>
        <div><strong>付款进度（应付）</strong><small>财务模块生成并维护，采购详情只读展示</small></div>
      </div>
      <div class="finance-progress">
        <div class="finance-progress-cards">
          <div><span>应付总额</span><strong>{{ money(financeProgress.totalAmount) }}</strong></div>
          <div><span>已付金额</span><strong>{{ money(financeProgress.settledAmount) }}</strong></div>
          <div><span>未付金额</span><strong>{{ money(financeProgress.outstandingAmount) }}</strong></div>
          <div><span>逾期未付</span><strong class="danger-text">{{ money(financeProgress.overdueAmount) }}</strong></div>
        </div>
        <div class="finance-progress-label">付款进度 {{ Number(financeProgress.progressRate || 0).toFixed(1) }}%</div>
        <el-progress :percentage="Number(financeProgress.progressRate || 0)" :stroke-width="10" :status="Number(financeProgress.progressRate || 0) >= 100 ? 'success' : undefined" />
      </div>
      <div class="finance-progress-label"><strong>应付明细</strong></div>
      <el-table :data="financeProgress.claimFlows || []" border empty-text="暂无财务应付数据">
        <el-table-column prop="flowNo" label="应付单号" width="155"/>
        <el-table-column prop="bizDate" label="业务日期" width="110"/>
        <el-table-column prop="dueDate" label="到期日期" width="110"/>
        <el-table-column prop="sourceNo" label="来源单号" width="150"/>
        <el-table-column label="应付金额" width="115"><template #default="{row}">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column label="已付金额" width="115"><template #default="{row}">{{ money(row.settledAmount) }}</template></el-table-column>
        <el-table-column label="未付金额" width="115"><template #default="{row}">{{ money(Number(row.amount || 0) - Number(row.settledAmount || 0)) }}</template></el-table-column>
        <el-table-column label="结清状态" width="100"><template #default="{row}"><el-tag :type="planStatusType(row.settleStatus)">{{ optionText(planStatusOptions, row.settleStatus) }}</el-tag></template></el-table-column>
        <el-table-column label="审核状态" width="100"><template #default="{row}"><el-tag :type="flowStatusType(row.status)">{{ optionText(flowStatusOptions, row.status) }}</el-tag></template></el-table-column>
      </el-table>
      <div class="finance-progress-label" style="margin-top:14px"><strong>实际付款流水</strong></div>
      <el-table :data="financeProgress.actualFlows || []" border empty-text="暂无实际付款流水">
        <el-table-column prop="flowNo" label="付款流水号" width="155"/>
        <el-table-column prop="bizDate" label="付款日期" width="110"/>
        <el-table-column prop="sourceNo" label="来源说明" min-width="150"/>
        <el-table-column label="付款金额" width="115"><template #default="{row}">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column label="本次核销" width="115"><template #default="{row}">{{ money(row.settledAmount) }}</template></el-table-column>
        <el-table-column label="审核状态" width="100"><template #default="{row}"><el-tag :type="flowStatusType(row.status)">{{ optionText(flowStatusOptions, row.status) }}</el-tag></template></el-table-column>
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="detail-title"><span>06</span>
        <div><strong>关联进项发票</strong><small>展示财务录入并关联到本采购单的发票</small></div>
      </div>
      <el-table :data="invoices" border empty-text="暂无关联发票">
        <el-table-column prop="invoiceNo" label="发票号码" width="150"/>
        <el-table-column label="类型" width="100">
          <template #default="{row}">{{ optionText(invoiceTypeOptions, row.invoiceType) }}</template>
        </el-table-column>
        <el-table-column prop="invoiceTitle" label="发票抬头" min-width="180"/>
        <el-table-column label="不含税金额" width="115">
          <template #default="{row}">{{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="税额" width="100">
          <template #default="{row}">{{ money(row.taxAmount) }}</template>
        </el-table-column>
        <el-table-column label="价税合计" width="115">
          <template #default="{row}">{{ money(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column prop="invoiceDate" label="开票日期" width="110"/>
        <el-table-column label="状态" width="100">
          <template #default="{row}">{{ optionText(invoiceStatusOptions, row.status) }}</template>
        </el-table-column>
      </el-table>
    </section>

    <LookupPickerDialog v-model="lookupDialog" :title="lookupConfig.title" :rows="lookupConfig.rows"
                        :columns="lookupConfig.columns" :filters="lookupConfig.filters"
                        :selected-key="lookupConfig.selectedKey" @confirm="confirmLookup" />

    <el-dialog v-model="itemDialog" :title="itemEditingId?'编辑采购明细':'新增采购明细'" width="760px" destroy-on-close>
      <el-form :model="itemForm" label-position="left" label-width="100px">
        <div class="grid2">
          <el-form-item label="物料">
            <div class="picker-field">
              <el-input :model-value="materialDisplay" disabled placeholder="请选择启用材料" />
              <el-button @click="openLookup('material')">选择</el-button>
            </div>
          </el-form-item>
          <el-form-item label="材料编码"><el-input v-model="itemForm.materialCode" disabled /></el-form-item>
          <el-form-item label="材料名称"><el-input v-model="itemForm.materialName" disabled /></el-form-item>
          <el-form-item label="规格"><el-input v-model="itemForm.spec" disabled /></el-form-item>
          <el-form-item label="颜色"><el-input v-model="itemForm.color" disabled /></el-form-item>
          <el-form-item label="单位"><el-input v-model="itemForm.unit" disabled /></el-form-item>
          <el-form-item label="部位"><el-input v-model="itemForm.part" placeholder="整件/前片/后片/领/袖/口袋" /></el-form-item>
          <el-form-item label="数量" required><el-input-number v-model="itemForm.qty" :min="0.01" :precision="2" style="width:100%" @change="syncItemAmount" /></el-form-item>
          <el-form-item label="单价"><el-input-number v-model="itemForm.price" :min="0" :precision="4" style="width:100%" @change="syncItemAmount" /></el-form-item>
          <el-form-item label="金额"><el-input-number v-model="itemForm.amount" :min="0" :precision="2" disabled style="width:100%"/></el-form-item>
          <el-form-item label="行税率(%)"><el-input-number v-model="itemTaxRatePercent" :min="0" :max="100" :precision="2" style="width:100%"/></el-form-item>
          <el-form-item label="行交期"><el-date-picker v-model="itemForm.arriveDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/></el-form-item>
          <el-form-item label="已到货"><el-input-number v-model="itemForm.qtyReceived" :min="0" :precision="2" disabled style="width:100%"/></el-form-item>
          <el-form-item label="批次/缸号"><el-input v-model="itemForm.batchNo" disabled /></el-form-item>
          <el-form-item label="备注" class="wide"><el-input v-model="itemForm.remark" type="textarea" :rows="2"/></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="itemDialog=false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveItem">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="planDialog" :title="planEditingId?'编辑付款计划':'新增付款计划'" width="720px" destroy-on-close>
      <el-form :model="planForm" label-position="left" label-width="110px">
        <div class="grid2">
          <el-form-item label="计划单号">
            <el-input v-model="planForm.planNo" disabled placeholder="由系统自动生成，无需填写" />
          </el-form-item>
          <el-form-item label="节点序号">
            <el-input-number v-model="planForm.seqNo" :min="1" style="width:100%"/>
          </el-form-item>
          <el-form-item label="节点类型">
            <el-select v-model="planForm.nodeType" style="width:100%">
              <el-option v-for="item in planNodeOptions" :key="item.value" :label="item.label" :value="item.value"/>
            </el-select>
          </el-form-item>
          <el-form-item label="计划日期">
            <el-date-picker v-model="planForm.planDate" type="date" value-format="YYYY-MM-DD" style="width:100%"/>
          </el-form-item>
          <el-form-item label="计划金额">
            <el-input-number v-model="planForm.planAmount" :min="0" :precision="2" style="width:100%"/>
          </el-form-item>
          <el-form-item label="备注" class="wide">
            <el-input v-model="planForm.remark" type="textarea" :rows="2"/>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="planDialog=false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePlan">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import {computed, onMounted, reactive, ref} from 'vue'
import {useRoute, useRouter} from 'vue-router'
import {ElMessage, ElMessageBox} from 'element-plus'
import {loadLookupData, lookupDefinitions} from '../api/lookups'
import {dictOptions, enumOptions} from '../utils/options'
import {FIN_FLOW_STATUS} from '../constants/business'
import {getStoredUser} from '../utils/auth'
import {getOrderFlow} from '../api/orderDetail'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import {
  getPurchaseOrder,
  getPurchaseFinanceProgress,
  getEligiblePurchaseOrders,
  getEnabledSuppliers,
  getSupplier,
  updatePurchaseOrder,
  getPurchaseItems,
  createPurchaseItem,
  updatePurchaseItem,
  deletePurchaseItem,
  getPurchasePlans,
  createPurchasePlan,
  updatePurchasePlan,
  deletePurchasePlan,
  getPurchaseInvoices
} from '../api/purchaseDetail'

const route = useRoute(), router = useRouter(), loading = ref(false), saving = ref(false), formRef = ref(null)
const order = reactive({}), items = ref([]), plans = ref([]), invoices = ref([]), financeProgress = ref(emptyFinanceProgress()), supplierOptions = ref([]),
    staffOptions = ref([]), deptOptions = ref([]), unitOptions = ref([]), materialOptions = ref([])
const currentSupplier = ref(null)
const currentOrder = ref(null), orderLoading = ref(false), eligibleOrders = ref([])
const lookupDialog = ref(false), lookupType = ref(''), lookupPicked = ref(null)
const prodPlanOptions = ref([]), allOrders = ref([])
const itemDialog = ref(false), planDialog = ref(false), itemEditingId = ref(null), planEditingId = ref(null),
    itemForm = reactive({}), planForm = reactive({})
const purchaseTypeOptions = computed(() => dictOptions('PURCHASE_TYPE'))
const purchaseStatusOptions = computed(() => enumOptions('PURCHASE_STATUS'))
const planNodeOptions = computed(() => dictOptions('FIN_PLAN_NODE'))
const planStatusOptions = computed(() => enumOptions('FIN_PLAN_STATUS'))
const flowStatusOptions = computed(() => enumOptions('FIN_FLOW_STATUS'))
const invoiceTypeOptions = computed(() => dictOptions('INVOICE_TYPE'))
const invoiceStatusOptions = computed(() => enumOptions('FIN_INVOICE_STATUS'))
const purchaseSourceOptions = computed(() => enumOptions('PURCHASE_SOURCE_TYPE'))
const purchaseTaxRatePercent = computed({
  get: () => Number(((order.taxRate ?? 0.13) * 100).toFixed(2)),
  set: value => {
    order.taxRate = Number(value || 0) / 100
    order.amountTax = Number((Number(order.amount || 0) * (1 + Number(order.taxRate || 0))).toFixed(2))
  }
})
const receivedProgress = computed(() => {
  const total = Number(order.qtyTotal || 0)
  const received = Number(order.qtyReceived || 0)
  return total > 0 ? (received / total * 100).toFixed(1) + '%' : '0.0%'
})
const auditByText = computed(() => {
  const staff = staffOptions.value.find(item => Number(item.id) === Number(order.auditBy))
  return staff ? [staff.staffCode, staff.staffName].filter(Boolean).join(' ') : '—'
})
const itemTaxRatePercent = computed({
  get: () => Number(((itemForm.taxRate ?? order.taxRate ?? 0.13) * 100).toFixed(2)),
  set: value => { itemForm.taxRate = Number(value || 0) / 100 }
})
const orderStatusOptions = computed(() => enumOptions('ORDER_STATUS'))
const orderReviewOptions = computed(() => enumOptions('ORDER_REVIEW'))
const supplierDisplay = computed(() => {
  const item = currentSupplier.value || supplierOptions.value.find(row => Number(row.id) === Number(order.supplierId))
  return item ? [item.supCode, item.supName].filter(Boolean).join(' ') : ''
})
const supplierContact = computed(() => currentSupplier.value?.contact || '')
const supplierPhone = computed(() => currentSupplier.value?.phone || '')
const supplierAddress = computed(() => currentSupplier.value?.address || '')
const orderDisplay = computed(() => {
  if (!currentOrder.value) return order.orderId ? '订单 #' + order.orderId : ''
  return [currentOrder.value.orderNo, orderCustomer(currentOrder.value)].filter(Boolean).join(' · ')
})
const deptDisplay = computed(() => {
  const dept = deptOptions.value.find(item => Number(item.id) === Number(order.deptId))
  return dept ? [dept.deptCode, dept.deptName].filter(Boolean).join(' ') : ''
})
const buyerDisplay = computed(() => {
  const staff = staffOptions.value.find(item => Number(item.id) === Number(order.buyerId))
  return staff ? [staff.staffCode, staff.staffName].filter(Boolean).join(' ') : ''
})
const planDisplay = computed(() => {
  const plan = prodPlanOptions.value.find(item => Number(item.id) === Number(order.prodPlanId))
  const orderNo = plan ? allOrders.value.find(item => Number(item.id) === Number(plan.orderId))?.orderNo : ''
  return plan ? [plan.prodPlanNo, orderNo].filter(Boolean).join(' · ') : ''
})
const enabledMaterials = computed(() => materialOptions.value.filter(item => Number(item.status ?? 1) === 1))
const materialDisplay = computed(() => {
  const material = materialOptions.value.find(item => Number(item.id) === Number(itemForm.materialId))
  return material ? [material.matCode, material.matName].filter(Boolean).join(' ') : ''
})
const lookupConfig = computed(() => {
  const common = (title, rows, columns, filters, selectedKey) => ({title, rows, columns, filters, selectedKey})
  if (lookupType.value === 'supplier') {
    return common('选择供应商', supplierOptions.value, [
      {prop:'supCode', label:'供应商编码', width:135}, {prop:'supName', label:'供应商名称', minWidth:180},
      {prop:'contact', label:'联系人', width:120}, {prop:'phone', label:'联系电话', width:145},
      {prop:'address', label:'地址', minWidth:200}
    ], [{prop:'supName', label:'供应商名称'}, {prop:'supCode', label:'供应商编码'}], order.supplierId)
  }
  if (lookupType.value === 'order') {
    return common('选择关联订单', eligibleOrders.value, [
      {prop:'orderNo', label:'订单编码', width:150}, {prop:'orderName', label:'订单名称（款号）', minWidth:170},
      {prop:'unitName', label:'客户名称', minWidth:160},
      {prop:'reviewResult', label:'评审', width:85, render: row => optionText(orderReviewOptions.value, row.reviewResult)},
      {prop:'status', label:'订单状态', width:110, render: row => optionText(orderStatusOptions.value, row.status)},
      {prop:'orderDate', label:'下单日期', width:110}
    ], [{prop:'unitName', label:'客户名称'}, {prop:'orderNo', label:'订单编码'}, {prop:'orderName', label:'订单名称（款号）'}], order.orderId)
  }
  if (lookupType.value === 'dept') {
    return common('选择归属部门', deptOptions.value, [
      {prop:'deptCode', label:'部门编码', width:140}, {prop:'deptName', label:'部门名称', minWidth:180}
    ], [{prop:'deptName', label:'部门名称'}, {prop:'deptCode', label:'部门编码'}], order.deptId)
  }
  if (lookupType.value === 'staff') {
    return common('选择采购员', staffOptions.value, [
      {prop:'staffCode', label:'工号', width:130}, {prop:'staffName', label:'姓名', width:130}, {prop:'phone', label:'电话', minWidth:150}
    ], [{prop:'staffName', label:'人员姓名'}, {prop:'staffCode', label:'工号'}], order.buyerId)
  }
  if (lookupType.value === 'material') {
    return common('选择物料', enabledMaterials.value, [
      {prop:'matCode', label:'材料编码', width:140}, {prop:'matName', label:'材料名称', minWidth:180},
      {prop:'spec', label:'规格', width:130}, {prop:'color', label:'颜色', width:100},
      {prop:'unit', label:'单位', width:70}, {prop:'stdPrice', label:'标准价', width:100},
      {prop:'taxRate', label:'税率', width:90}
    ], [{prop:'matName', label:'材料名称'}, {prop:'matCode', label:'材料编码'}, {prop:'spec', label:'规格'}], itemForm.materialId)
  }
  if (lookupType.value === 'plan') {
    const rows = prodPlanOptions.value.map(plan => ({
      ...plan,
      orderNoText: allOrders.value.find(item => Number(item.id) === Number(plan.orderId))?.orderNo || ''
    }))
    return common('选择关联生产计划', rows, [
      {prop:'prodPlanNo', label:'计划单号', width:160}, {prop:'orderNoText', label:'订单号', width:150},
      {prop:'prodQty', label:'计划数量', width:100}, {prop:'startDate', label:'开工日期', width:120},
      {prop:'endDate', label:'完工日期', width:120}
    ], [{prop:'prodPlanNo', label:'计划单号'}, {prop:'orderNoText', label:'订单号'}], order.prodPlanId)
  }
  return common('选择数据', [], [], [], null)
})
async function openLookup(type) {
  lookupType.value = type
  lookupPicked.value = null
  if (type === 'order') await loadEligibleOrders()
  lookupDialog.value = true
}
function confirmLookup(row) {
  if (!row) return
  if (lookupType.value === 'supplier') { order.supplierId = row.id; currentSupplier.value = row }
  if (lookupType.value === 'order') { order.orderId = row.id; currentOrder.value = row }
  if (lookupType.value === 'dept') order.deptId = row.id
  if (lookupType.value === 'staff') order.buyerId = row.id
  if (lookupType.value === 'plan') order.prodPlanId = row.id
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
  itemForm.taxRate = Number(material.taxRate ?? order.taxRate ?? 0.13)
  syncItemAmount()
}
const rules = {
  poNo: [{required: true, message: '请输入采购单号', trigger: 'blur'}],
  supplierId: [{required: true, message: '请选择供应商', trigger: 'change'}],
  poDate: [{required: true, message: '请选择采购日期', trigger: 'change'}]
}
// 页面显示辅助函数：统一处理关联选项、枚举文本、金额格式和计划状态标签。
const optionLabel = (k, i) => lookupDefinitions[k].label(i),
    optionText = (options, value) => (Array.isArray(options) ? options : (options?.value || [])).find(item => item.value === value)?.label || value,
    money = v => v == null ? '—' : '¥' + Number(v).toFixed(2),
    planStatusType = v => ({0: 'info', 1: 'warning', 2: 'success', 3: 'danger'}[v] || 'info'),
    flowStatusType = v => Number(v) === FIN_FLOW_STATUS.AUDITED ? 'success' : Number(v) === FIN_FLOW_STATUS.VOID ? 'info' : 'warning'
// 财务进度空数据默认值。
function emptyFinanceProgress() { return { totalAmount: 0, settledAmount: 0, outstandingAmount: 0, overdueAmount: 0, progressRate: 0, claimFlows: [], actualFlows: [] } }
// 格式化物料下拉选项显示文本。
const materialLabel = id => {
  const x = materialOptions.value.find(i => Number(i.id) === Number(id));
  return x ? optionLabel('materials', x) : '—'
}
const materialCodeOf = id => materialOptions.value.find(i => Number(i.id) === Number(id))?.matCode || '—'
const materialNameOf = id => materialOptions.value.find(i => Number(i.id) === Number(id))?.matName || '—'
const percent = value => (Number(value || 0) * 100).toFixed(2) + '%'
// 明细数量×单价自动计算行金额。
function syncItemAmount() {
  itemForm.amount = Number((Number(itemForm.qty || 0) * Number(itemForm.price || 0)).toFixed(2))
}
// 格式化供应商下拉选项显示文本。
const supplierLabel = id => {
  const x = supplierOptions.value.find(i => Number(i.id) === Number(id));
  return x ? optionLabel('suppliers', x) : ''
}

// 并行加载采购订单、明细、付款计划、发票和关联基础数据。
async function loadAll() {
  loading.value = true;
  try {
    const id = route.params.id;
    const [o, i, p, fp, v, supResponse, staff, dept, units, mat, plans, orders] = await Promise.all([
      getPurchaseOrder(id), getPurchaseItems(id), getPurchasePlans(id), getPurchaseFinanceProgress(id), getPurchaseInvoices(id),
      getEnabledSuppliers(), loadLookupData('staffs'), loadLookupData('depts'),
      loadLookupData('units'), loadLookupData('materials'), loadLookupData('prodPlans'), loadLookupData('orders')
    ]);
    Object.keys(order).forEach(k => delete order[k]);
    Object.assign(order, o.data.data || {});
    items.value = i.data.data || [];
    plans.value = p.data.data || [];
    financeProgress.value = fp.data?.data || emptyFinanceProgress();
    invoices.value = v.data.data || [];
    supplierOptions.value = supResponse.data?.data || [];
    staffOptions.value = staff;
    deptOptions.value = dept;
    unitOptions.value = units;
    materialOptions.value = mat;
    prodPlanOptions.value = plans;
    allOrders.value = orders;

    const user = getStoredUser() || {};
    if (!order.deptId) order.deptId = user.deptId ?? null;
    if (!order.buyerId) order.buyerId = user.id ?? null;

    currentSupplier.value = supplierOptions.value.find(item => Number(item.id) === Number(order.supplierId)) || null;
    if (order.supplierId && !currentSupplier.value) {
      try { currentSupplier.value = (await getSupplier(order.supplierId)).data?.data || null } catch {}
    }
    await loadEligibleOrders();
    currentOrder.value = eligibleOrders.value.find(item => Number(item.id) === Number(order.orderId)) || null;
    if (order.orderId && !currentOrder.value) {
      try {
        const response = await getOrderFlow(order.orderId)
        const found = response.data?.data?.order
        if (found) {
          currentOrder.value = {
            ...found,
            unitCode: unitOptions.value.find(unit => Number(unit.id) === Number(found.unitId))?.unitCode || '',
            unitName: unitOptions.value.find(unit => Number(unit.id) === Number(found.unitId))?.unitName || ''
          }
        }
      } catch {}
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '加载采购详情失败')
  } finally {
    loading.value = false
  }
}

// 需求来源变化时清理不相关的关联单据。
function onSourceTypeChange(value) {
  if (value !== 1) { order.orderId = null; currentOrder.value = null }
  if (value !== 2) { order.prodPlanId = null }
}

// 关联订单弹框：评审可做且状态在生产中之前。
async function loadEligibleOrders() {
  orderLoading.value = true
  try {
    const response = await getEligiblePurchaseOrders()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询可关联订单失败')
    eligibleOrders.value = response.data?.data || []
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '查询可关联订单失败')
  } finally {
    orderLoading.value = false
  }
}
function orderCustomer(row) {
  return row?.unitName || unitOptions.value.find(unit => Number(unit.id) === Number(row?.unitId))?.unitName || '—'
}

// 校验并保存当前采购订单基础信息。
async function saveOrder() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  saving.value = true;
  try {
    await updatePurchaseOrder(order.id, order);
    ElMessage.success('采购订单已保存');
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// 打开新增订单明细对话框并初始化空白表单。
function openItemCreate() {
  itemEditingId.value = null;
  Object.keys(itemForm).forEach(k => delete itemForm[k]);
  Object.assign(itemForm, {
    poId: order.id,
    deptId: order.deptId,
    materialId: null, materialCode: '', materialName: '', spec: '', color: '',
    part: '整件', unit: '米', qty: 0, price: 0, amount: 0, taxRate: order.taxRate ?? 0.13,
    qtyReceived: 0, arriveDate: '', batchNo: '', remark: ''
  });
  itemDialog.value = true
}

// 打开明细编辑对话框并回填当前行数据。
function openItemEdit(row) {
  itemEditingId.value = row.id;
  Object.keys(itemForm).forEach(k => delete itemForm[k]);
  Object.assign(itemForm, { taxRate: order.taxRate ?? 0.13, batchNo: '', ...row });
  itemDialog.value = true
}

// 选择物料后自动带出物料计量单位。
function syncMaterialUnit(id) {
  const x = materialOptions.value.find(i => Number(i.id) === Number(id));
  if (x) itemForm.unit = x.unit || itemForm.unit
}

// 新增或修改采购明细并刷新明细列表。
async function saveItem() {
  if (!itemForm.materialId) return ElMessage.warning('请选择物料')
  if (Number(itemForm.qty || 0) <= 0) return ElMessage.warning('采购数量必须大于0')
  syncItemAmount()
  saving.value = true;
  try {
    if (itemEditingId.value) await updatePurchaseItem(itemEditingId.value, itemForm); else await createPurchaseItem(itemForm);
    ElMessage.success('采购明细已保存');
    itemDialog.value = false;
    await loadAll()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// 确认后删除已保存明细并重新加载列表。
async function removeItem(row) {
  try {
    await ElMessageBox.confirm('确认删除该采购明细吗？', '删除确认', {type: 'warning'});
    await deletePurchaseItem(row.id);
    await loadAll()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

// 打开新增收款计划对话框并初始化空白表单。
function openPlanCreate() {
  planEditingId.value = null;
  Object.keys(planForm).forEach(k => delete planForm[k]);
  Object.assign(planForm, {
    planNo: '',
    deptId: order.deptId,
    direction: 2,
    sourceType: 2,
    sourceId: order.id,
    sourceNo: order.poNo,
    partnerType: 2,
    partnerId: order.supplierId,
    partnerName: supplierLabel(order.supplierId),
    seqNo: plans.value.length + 1,
    nodeType: 1,
    ratio: null,
    planDate: '',
    planAmount: 0,
    remark: ''
  });
  planDialog.value = true
}

// 打开编辑收付款计划对话框并回填当前行。
function openPlanEdit(row) {
  planEditingId.value = row.id;
  Object.keys(planForm).forEach(k => delete planForm[k]);
  Object.assign(planForm, row);
  planDialog.value = true
}

// 新增或修改付款计划并刷新计划列表。
async function savePlan() {
  saving.value = true;
  try {
    if (planEditingId.value) await updatePurchasePlan(planEditingId.value, planForm); else await createPurchasePlan(planForm);
    ElMessage.success('付款计划已保存');
    planDialog.value = false;
    const r = await getPurchasePlans(order.id);
    plans.value = r.data.data || []
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// 确认后删除已保存收付款计划并重新加载列表。
async function removePlan(row) {
  try {
    await ElMessageBox.confirm('确认删除该付款计划吗？', '删除确认', {type: 'warning'});
    await deletePurchasePlan(row.id);
    const r = await getPurchasePlans(order.id);
    plans.value = r.data.data || []
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') ElMessage.error(e?.response?.data?.message || '删除失败')
  }
}

onMounted(loadAll)
</script>

<style scoped>
.page-breadcrumb {
  margin: 0 0 7px;
  color: #2b6cb0;
  font-size: 12px
}

.detail-section {
  margin-bottom: 14px
}

.detail-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #edf0f4
}

.detail-title > span {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #eaf2fb;
  color: #2b6cb0;
  font-size: 11px;
  font-weight: 700
}

.detail-title strong {
  display: block;
  color: #1f3a5f;
  font-size: 15px
}

.detail-title small {
  display: block;
  margin-top: 3px;
  color: #98a2b3;
  font-size: 11px
}

.detail-title.compact {
  margin: 0;
  padding: 0;
  border: 0
}

.section-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px
}

.grid3 {
  display: grid;
  grid-template-columns:repeat(3, minmax(0, 1fr));
  gap: 0 18px
}

.grid2 {
  display: grid;
  grid-template-columns:repeat(2, minmax(0, 1fr));
  gap: 0 18px;
  max-height: 60vh;
  overflow-y: auto
}

.wide {
  grid-column: 1/-1
}

.grid3 :deep(.el-form-item__label), .grid2 :deep(.el-form-item__label) {
  justify-content: flex-start
}

.picker-field { display:flex; gap:8px; width:100% }
.picker-field .el-input { flex:1 }
.picker-toolbar { display:flex; align-items:center; gap:10px; flex-wrap:wrap; margin-bottom:12px }
.picker-tip { color:#909399; font-size:12px }
.finance-progress{padding:12px 14px;margin-bottom:12px;background:#f7f9fc;border:1px solid #e8edf3;border-radius:8px}
.finance-progress-cards{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px;margin-bottom:12px}
.finance-progress-cards>div{padding:10px 12px;background:#fff;border:1px solid #e8edf3;border-radius:6px}
.finance-progress-cards span{display:block;color:#7a8ba0;font-size:12px;margin-bottom:4px}
.finance-progress-cards strong{display:block;color:#1f3a5f;font-size:17px}
.finance-progress-label{margin-bottom:6px;color:#52657c;font-size:13px}
.danger-text{color:#c0392b!important}
@media(max-width:900px){.finance-progress-cards{grid-template-columns:repeat(2,minmax(0,1fr))}}

@media (max-width: 1050px) {
  .grid3 {
    grid-template-columns:repeat(2, minmax(0, 1fr))
  }
}

@media (max-width: 680px) {
  .grid3, .grid2 {
    grid-template-columns:1fr
  }
}
</style>
