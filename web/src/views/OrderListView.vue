<template>
  <section class="order-list-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">订单管理 / 订单列表</p>
        <h1 class="page-title">订单列表</h1>
        <p class="page-desc">按客户、业务员、状态和交期查询货物订单，流程详情只读展示下游结果。</p>
      </div>
      <el-button v-if="canAdd" type="primary" @click="router.push('/orders/new')">新增订单</el-button>
    </div>

    <section class="content-panel filter-panel order-filter-panel">
      <div class="filter-grid">
        <div class="filter-item">
          <span class="filter-label">名称：</span>
          <el-input v-model="filters.keyword" clearable placeholder="订单号 / 客户名称 / 款号" @keyup.enter="search" />
        </div>
        <div class="filter-item">
          <span class="filter-label">客户单位：</span>
          <el-input :model-value="unitDisplay" readonly clearable placeholder="请选择客户单位" @click="openUnitPicker" @clear="clearUnit">
            <template #append><el-button @click.stop="openUnitPicker">选择</el-button></template>
          </el-input>
        </div>
        <div class="filter-item">
          <span class="filter-label">业务员：</span>
          <el-select v-model="filters.salesmanId" clearable filterable placeholder="请选择业务员" @change="search">
            <el-option v-for="item in staffOptions" :key="item.id" :label="item.staffName + '（' + item.staffCode + '）'" :value="item.id" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">订单状态：</span>
          <el-select v-model="filters.status" clearable placeholder="请选择订单状态" @change="search">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">归属部门：</span>
          <el-select v-model="filters.deptId" clearable filterable placeholder="请选择归属部门" @change="search">
            <el-option v-for="item in deptOptions" :key="item.id" :label="item.deptName" :value="item.id" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">交期开始：</span>
          <el-date-picker v-model="filters.deliveryStart" type="date" value-format="YYYY-MM-DD" placeholder="请选择开始日期" @change="search" />
        </div>
        <div class="filter-item">
          <span class="filter-label">交期结束：</span>
          <el-date-picker v-model="filters.deliveryEnd" type="date" value-format="YYYY-MM-DD" placeholder="请选择结束日期" @change="search" />
        </div>
        <div class="filter-item">
          <span class="filter-label">订单类型：</span>
          <el-select v-model="filters.orderType" clearable placeholder="请选择订单类型" @change="search">
            <el-option v-for="item in orderTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">订单评审：</span>
          <el-select v-model="filters.reviewResult" clearable placeholder="请选择评审结论" @change="search">
            <el-option v-for="item in reviewFilterOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">下单开始：</span>
          <el-date-picker v-model="filters.orderDateStart" type="date" value-format="YYYY-MM-DD" placeholder="请选择开始日期" @change="search" />
        </div>
        <div class="filter-item">
          <span class="filter-label">下单结束：</span>
          <el-date-picker v-model="filters.orderDateEnd" type="date" value-format="YYYY-MM-DD" placeholder="请选择结束日期" @change="search" />
        </div>
        <div class="filter-actions-cell">
          <el-button type="primary" plain @click="search">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </div>
      </div>
    </section>

    <LookupPickerDialog v-model="unitDialog" title="选择客户单位" :rows="unitOptions" :columns="unitColumns" :filters="unitFilters" :selected-key="filters.unitId" @confirm="confirmUnit" />

    <section class="content-panel table-panel">
      <el-table v-loading="loading" :data="rows" border stripe row-key="id" :empty-text="emptyText">
        <el-table-column label="订单号" width="155"><template #default="{ row }"><el-button link type="primary" @click="router.push('/orders/' + row.id)">{{ row.orderNo }}</el-button></template></el-table-column>
        <el-table-column label="状态" width="125">
          <template #default="{ row }"><StatusTag flow="ORDER" :value="row.status" /></template>
        </el-table-column>
        <el-table-column label="客户" width="160">
          <template #default="{ row }">{{ unitLabel(row.unitId) }}</template>
        </el-table-column>
        <el-table-column label="订单类型" width="100">
          <template #default="{ row }">{{ optionText(orderTypeOptions, row.orderType) }}</template>
        </el-table-column>
        <el-table-column label="业务员" width="135">
          <template #default="{ row }">{{ staffLabel(row.salesmanId) }}</template>
        </el-table-column>
        <el-table-column prop="orderDate" label="下单日期" width="110" />
        <el-table-column prop="deliveryDatePlan" label="预计交期" width="110" />
        <el-table-column prop="qtyTotal" label="数量" width="90" />
        <el-table-column label="订单金额" width="115">
          <template #default="{ row }">{{ money(row.amountTotal) }}</template>
        </el-table-column>
        <el-table-column label="预计成本" width="115">
          <template #default="{ row }">{{ money(row.costPlan) }}</template>
        </el-table-column>
        <el-table-column label="毛利率" width="95">
          <template #default="{ row }"><span :class="profitClass(row.grossProfit)">{{ percent(row.grossMarginRate) }}</span></template>
        </el-table-column>
        <el-table-column label="订单评审" width="110">
          <template #default="{ row }">
            <el-tag :type="reviewStatus(row).type">{{ reviewStatus(row).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="已收定金" width="110">
          <template #default="{ row }">{{ money(row.depositAmount) }}</template>
        </el-table-column>

        <el-table-column prop="delayDays" label="逾期天数" width="95" />
        <el-table-column label="操作" fixed="right" width="285" align="center">
          <template #default="{ row }">
            <el-button v-if="hasPermission('/orders', PERMISSION_ACTION.VIEW)" link type="primary" @click="openTracking(row)">跟踪</el-button>
            <!-- 按钮何时出现由 config/flowRules.js 的 ORDER 规则决定，页面只负责动作实现 -->
            <el-button
              v-for="action in rowActions(row)"
              :key="action.key"
              link
              :type="action.btn"
              :disabled="action.disabled"
              @click="handlers[action.key]?.(row)"
            >{{ action.text }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10,20,50,100]" :total="total" @current-change="load" @size-change="search" />
    </section>

    <el-dialog v-model="closeVisible" title="关闭订单" width="520px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="关闭原因"><el-select v-model="closeForm.closeReasonType" style="width:100%"><el-option v-for="item in closeTypeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
        <el-form-item label="原因说明"><el-input v-model="closeForm.closeReason" type="textarea" :rows="4" maxlength="200" show-word-limit /></el-form-item>
      </el-form>
      <template #footer><el-button @click="closeVisible=false">取消</el-button><el-button type="danger" :loading="closing" @click="submitClose">确认关闭</el-button></template>
    </el-dialog>

    <el-dialog v-model="auditVisible" title="订单审核 / 可做性评审" width="560px" destroy-on-close>
      <el-alert title="审核通过后订单进入已审核；审核不通过进入待复议。成本和毛利仍会重新核算用于经营分析，但不会自动关闭订单。" type="info" show-icon :closable="false" style="margin-bottom:14px" />
      <el-descriptions :column="2" border size="small" style="margin-bottom:14px">
        <el-descriptions-item label="订单金额">{{ money(actionRow?.amountTotal) }}</el-descriptions-item>
        <el-descriptions-item label="预计成本">{{ money(actionRow?.costPlan) }}</el-descriptions-item>
        <el-descriptions-item label="预计毛利"><span :class="profitClass(actionRow?.grossProfit)">{{ money(actionRow?.grossProfit) }}</span></el-descriptions-item>
        <el-descriptions-item label="预计毛利率"><span :class="profitClass(actionRow?.grossMarginRate)">{{ percent(actionRow?.grossMarginRate) }}</span></el-descriptions-item>
      </el-descriptions>
      <el-form label-width="100px">
        <el-form-item label="审核结果"><el-radio-group v-model="auditForm.auditResult"><el-radio :value="AUDIT_RESULT.PASS">通过</el-radio><el-radio :value="AUDIT_RESULT.REJECT">不通过，待复议</el-radio></el-radio-group></el-form-item>
        <el-form-item label="审核备注"><el-input v-model="auditForm.auditRemark" type="textarea" :rows="4" maxlength="200" show-word-limit /></el-form-item>
      </el-form>
      <template #footer><el-button @click="auditVisible=false">取消</el-button><el-button type="primary" :loading="actionSaving" @click="submitAudit">提交审核/评审</el-button></template>
    </el-dialog>

    <el-dialog v-model="samplesVisible" title="制作样衣" width="740px" destroy-on-close>
      <el-alert title="请选择需要制作样衣的订单明细" type="info" show-icon :closable="false" style="margin-bottom:14px" />
      <el-checkbox-group v-model="selectedItemIds"><el-table :data="orderItems" border stripe><el-table-column width="55"><template #default="{ row }"><el-checkbox :value="row.id" /></template></el-table-column><el-table-column prop="itemNo" label="行号" width="70" /><el-table-column label="款式" min-width="180"><template #default="{ row }">{{ row.styleCode || row.styleId }}</template></el-table-column><el-table-column prop="color" label="颜色" width="100" /><el-table-column prop="size" label="尺码" width="80" /><el-table-column prop="qty" label="数量" width="90" /></el-table></el-checkbox-group>
      <template #footer><el-button @click="samplesVisible=false">取消</el-button><el-button type="primary" :loading="actionSaving" @click="submitSamples">生成样衣</el-button></template>
    </el-dialog>

    <OrderTrackingDrawer v-model="trackingVisible" :order-id="trackingOrderId" />
  </section>
</template>

<script setup>
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { auditOrder, closeOrderFlow, createOrderSamples, deleteOrder, getOrderFlow, getOrderList } from '../api/orderDetail'
import { loadLookupData } from '../api/lookups'
import { dictOptions, enumOptions } from '../utils/options'
import StatusTag from '../components/StatusTag.vue'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import OrderTrackingDrawer from '../components/OrderTrackingDrawer.vue'
import { actionsOf } from '../config/flowRules'
import { AUDIT_RESULT, ORDER_STATUS } from '../constants/business'
import { hasPermission, getStoredUser } from '../utils/auth'
import { PERMISSION_ACTION } from '../constants/business'

const router = useRouter()
const loading = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const unitOptions = ref([])
const staffOptions = ref([])
const deptOptions = ref([])
const unitDialog = ref(false)
const auditVisible = ref(false)
const samplesVisible = ref(false)
const actionSaving = ref(false)
const actionRow = ref(null)
const trackingVisible = ref(false)
const trackingOrderId = ref(null)
const orderItems = ref([])
const selectedItemIds = ref([])
const auditForm = reactive({ auditResult: AUDIT_RESULT.PASS, auditRemark: '', closeReasonType: 1, closeReason: '' })
// 订单列表默认按当前登录员工和所属部门查询；跨公司/系统管理员默认查看全部订单，
// 避免自动带上“集团总部/当前员工”条件后把子公司业务订单全部过滤掉。
function defaultFilterValues() {
  const user = getStoredUser() || {}
  const globalScope = user.crossCompany === true
    || (user.companyId != null && Number(user.companyId) === 0)
    || (Array.isArray(user.roles) && user.roles.includes('ADMIN'))
  return {
    keyword: '',
    unitId: null,
    salesmanId: globalScope ? null : (user.id ?? null),
    status: null,
    deptId: globalScope ? null : (user.deptId ?? null),
    deliveryStart: '',
    deliveryEnd: '',
    orderType: null,
    reviewResult: null,
    orderDateStart: '',
    orderDateEnd: ''
  }
}
const filters = reactive(defaultFilterValues())
const unitColumns = [
  { prop: 'unitCode', label: '单位编码', width: 130 },
  { prop: 'unitName', label: '单位名称', minWidth: 190 },
  { prop: 'contact', label: '联系人', width: 120 },
  { prop: 'phone', label: '联系电话', width: 145 }
]
const unitFilters = [
  { prop: 'unitName', label: '客户单位名称' },
  { prop: 'unitCode', label: '客户单位编码' }
]
const unitDisplay = computed(() => {
  const unit = unitOptions.value.find(item => Number(item.id) === Number(filters.unitId))
  return unit ? [unit.unitCode, unit.unitName].filter(Boolean).join(' · ') : ''
})
// 下拉选项统一来自业务枚举与公共信息管理字典。
const orderTypeOptions = computed(() => dictOptions('ORDER_TYPE'))
const reviewFilterOptions = [
  { value: 0, label: '未评审' },
  { value: 1, label: '可做' },
  { value: 2, label: '不可做' }
]
const statusOptions = computed(() => enumOptions('ORDER_STATUS'))
const closeTypeOptions = computed(() => dictOptions('ORDER_CLOSE_REASON'))
const closeVisible = ref(false)
const closing = ref(false)
const closingRow = ref(null)
const closeForm = reactive({ closeReasonType: 3, closeReason: '' })

// 动作实现表：key 与 config/flowRules.js 中 ORDER 的 actions[].key 一一对应。
// 按钮的显示状态、文案、颜色都由规则文件决定，这里只放「点了做什么」。
const handlers = { audit: openAudit, samples: openSamples, plan: openPlan, close: openClose, delete: removeOrder }
// 行操作按接口实际需要的权限过滤，避免只读角色看到点了会 403 的按钮。
const ACTION_PERMISSIONS = {
  audit: ['/orders', PERMISSION_ACTION.APPROVE],
  samples: ['/orders', PERMISSION_ACTION.EDIT],
  plan: ['/orders', PERMISSION_ACTION.EDIT],
  close: ['/orders', PERMISSION_ACTION.APPROVE],
  delete: ['/orders', PERMISSION_ACTION.DELETE]
}
const canAdd = computed(() => hasPermission('/orders', PERMISSION_ACTION.ADD))
const rowActions = row => actionsOf('ORDER', row).filter(action => {
  const rule = ACTION_PERMISSIONS[action.key]
  return !rule || hasPermission(rule[0], rule[1])
})
const emptyText = computed(() => {
  const active = String(filters.keyword || '').trim() || filters.unitId || filters.salesmanId || filters.status || filters.deptId || filters.deliveryStart || filters.deliveryEnd
    || filters.orderType != null || filters.reviewResult != null || filters.orderDateStart || filters.orderDateEnd
  return active ? '没有符合条件的订单，可调整筛选或点击「重置」' : '暂无订单，点击右上角新增订单'
})

// 按当前筛选条件加载订单分页数据。
async function load() {
  loading.value = true
  try {
    const response = await getOrderList({ current: current.value, size: size.value, ...filters })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '查询订单失败')
    rows.value = payload.data?.records || []
    total.value = payload.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询订单失败')
  } finally { loading.value = false }
}
// 回到第一页重新查询。
function search() { current.value = 1; load() }
// 重置筛选条件：业务员和归属部门恢复为当前登录员工默认值。
function resetFilters() { Object.assign(filters, defaultFilterValues()); search() }
function openUnitPicker() { unitDialog.value = true }
function confirmUnit(unit) { filters.unitId = unit.id; unitDialog.value = false; search() }
function clearUnit() { filters.unitId = null; search() }
// 并行加载客户、业务员和部门筛选数据。
async function loadOptions() {
  try {
    const [units, staffs, depts] = await Promise.all([loadLookupData('units'), loadLookupData('staffs'), loadLookupData('depts')])
    unitOptions.value = units; staffOptions.value = staffs; deptOptions.value = depts
  } catch (error) { ElMessage.error(error?.message || '加载筛选数据失败') }
}
// 返回客户单位显示文本。
function unitLabel(id) { const item = unitOptions.value.find(x => Number(x.id) === Number(id)); return item?.unitName || '—' }
// 返回业务员显示文本。
function staffLabel(id) { const item = staffOptions.value.find(x => Number(x.id) === Number(id)); return item ? item.staffName + '（' + item.staffCode + '）' : '—' }
// 将枚举代码转换为中文。
function optionText(options, value) { return options.find(x => x.value === value)?.label || '—' }
// 订单评审状态：关闭优先显示不可做，其余按评审结果区分未评审、未通过和可做。
function reviewStatus(row) {
  if (Number(row?.status) === ORDER_STATUS.CLOSED) return { text: '不可做', type: 'danger' }
  const result = Number(row?.reviewResult)
  if (result === 1) return { text: '可做', type: 'success' }
  if (result === 2) return { text: '未通过', type: 'warning' }
  return { text: '未评审', type: 'info' }
}
// 格式化金额。
function money(value) { return value == null ? '¥0.00' : '¥' + Number(value).toFixed(2) }
// 将毛利率小数转为百分比。
function percent(value) { return (Number(value || 0) * 100).toFixed(2) + '%' }
// 返回毛利显示颜色。
function profitClass(value) { return Number(value || 0) < 0 ? 'profit-loss' : Number(value || 0) === 0 ? 'profit-even' : 'profit-good' }
// 打开订单跟踪抽屉：同时查看采购到货、委外加工、生产计划进度及异常提醒。
function openTracking(row) {
  trackingOrderId.value = row.id
  trackingVisible.value = true
}
// 打开订单审核弹框。
function openAudit(row) { actionRow.value = row; Object.assign(auditForm, { auditResult: AUDIT_RESULT.PASS, auditRemark: '', closeReasonType: 1, closeReason: '' }); auditVisible.value = true }
// 提交订单审核并刷新列表。
async function submitAudit() { actionSaving.value = true; try { const r = await auditOrder(actionRow.value.id, auditForm); if (r.data?.code !== 0) throw new Error(r.data?.message || '审核失败'); if (Number(r.data?.data?.status) === ORDER_STATUS.REAUDIT) ElMessage.warning(r.data?.message || '审核不通过，订单待复议'); else ElMessage.success(r.data?.message || '审核通过，订单进入已审核'); auditVisible.value = false; await load() } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '审核失败') } finally { actionSaving.value = false } }
// 加载订单明细并打开制作样衣弹框。
async function openSamples(row) { actionRow.value = row; selectedItemIds.value = []; try { const r = await getOrderFlow(row.id); orderItems.value = r.data?.data?.items || []; samplesVisible.value = true } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '加载订单明细失败') } }
// 批量生成样衣并刷新列表。
async function submitSamples() { if (!selectedItemIds.value.length) return ElMessage.warning('请至少选择一条订单明细'); actionSaving.value = true; try { const r = await createOrderSamples(actionRow.value.id, { selectedItemIds: selectedItemIds.value }); if (r.data?.code !== 0) throw new Error(r.data?.message || '生成样衣失败'); ElMessage.success('样衣生成成功'); samplesVisible.value = false; await load() } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '生成样衣失败') } finally { actionSaving.value = false } }
// 下发计划统一进入生产计划页，并自动打开同一套新增计划弹框。
function openPlan(row) {
  router.push({ path: '/production', query: { create: '1', orderId: String(row.id) } })
}
// 删除初始/待复议/已关闭订单。
async function removeOrder(row) {
  try {
    await ElMessageBox.confirm(`确认删除订单 ${row.orderNo || ''} 吗？`, '删除订单', { type: 'warning' })
    const response = await deleteOrder(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除订单失败')
    ElMessage.success('订单已删除')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除订单失败')
  }
}
// 打开订单关闭弹框。
function openClose(row) { closingRow.value = row; closeForm.closeReasonType = 3; closeForm.closeReason = ''; closeVisible.value = true }
// 提交订单关闭申请并刷新列表。
async function submitClose() {
  if (!closeForm.closeReason.trim()) return ElMessage.warning('请填写关闭原因')
  closing.value = true
  try {
    const response = await closeOrderFlow(closingRow.value.id, closeForm)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '关闭订单失败')
    ElMessage.success('订单已关闭'); closeVisible.value = false; await load()
  } catch (error) { ElMessage.error(error?.response?.data?.message || error.message || '关闭订单失败') }
  finally { closing.value = false }
}

onMounted(() => { loadOptions(); load() })
// 订单列表被 keep-alive 缓存，从详情页保存返回后自动重新拉取最新列表。
let firstActivate = true
onActivated(() => {
  if (firstActivate) { firstActivate = false; return }
  load()
})
</script>

<style scoped>
.order-breadcrumb{margin:0 0 7px;color:#2b6cb0;font-size:12px}.filter-panel{margin-bottom:14px}.order-filter-panel{padding:16px 18px}.filter-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px 20px;align-items:center;width:100%}.filter-item{display:flex;align-items:center;gap:8px;min-width:0}.filter-label{flex:0 0 80px;color:#606266;font-size:13px;white-space:nowrap;text-align:right}.filter-item :deep(.el-input),.filter-item :deep(.el-select),.filter-item :deep(.el-date-editor){flex:1;width:100%!important;min-width:0}.filter-actions-cell{display:flex;justify-content:flex-end;align-items:center;gap:10px;min-width:0}.table-panel{padding:0}.pager{margin:16px}.profit-good{color:#1d8a55;font-weight:700}.profit-even{color:#b7791f;font-weight:700}.profit-loss{color:#c53030;font-weight:700}@media(max-width:1400px){.filter-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:800px){.filter-grid{grid-template-columns:1fr}.filter-actions-cell{justify-content:flex-start}}
</style>
