<template>
  <el-dialog
    :model-value="modelValue"
    :title="role ? '页面与动作授权 · ' + role.roleName : '页面与动作授权'"
    width="920px"
    destroy-on-close
    @update:model-value="emit('update:modelValue', $event)"
  >
    <p class="form-hint">勾选页面以及允许执行的动作；保存后后端接口会按这些权限实时校验。</p>
    <div class="scope-bar">
      <div class="scope-head">
        <span class="scope-label">授权范围</span>
        <small class="scope-hint">{{ currentScopeHint }}</small>
      </div>
      <el-radio-group v-model="authScope" class="scope-options">
        <el-radio v-for="item in AUTH_SCOPE_OPTIONS" :key="item.value" :value="item.value" border>{{ item.label }}</el-radio>
      </el-radio-group>
    </div>
    <el-tabs v-model="activeTab" class="permission-tabs">
      <el-tab-pane :label="`Web 后台页面（${grantedPageCount}/${pages.length}）`" name="web">
        <div class="permission-toolbar">
          <span>
            已授权 {{ grantedPageCount }} / {{ pages.length }} 个页面
            <template v-if="keyword.trim() || moduleFilter"> · 匹配 {{ filteredPages.length }} 个</template>
          </span>
          <div class="permission-actions">
            <el-select v-model="moduleFilter" clearable placeholder="全部模块" class="permission-module">
              <el-option v-for="label in moduleOptions" :key="label" :label="label" :value="label" />
            </el-select>
            <el-input v-model="keyword" clearable placeholder="按页面名称搜索" class="permission-search" />
            <el-button size="small" @click="selectAll">全部选择</el-button>
            <el-button size="small" @click="clearAll">清空</el-button>
          </div>
        </div>
        <div v-if="filteredPages.length" class="permission-grid">
          <article v-for="page in filteredPages" :key="page.id" class="permission-item">
            <div class="permission-head">
              <el-checkbox :model-value="pageChecked(page.id)" @change="togglePage(page.id, $event)">可访问</el-checkbox>
              <div class="permission-title">
                <span class="permission-name">{{ page.pageName }}</span>
                <small>{{ moduleLabelOf(page) }} · {{ page.routePath }}</small>
              </div>
            </div>
            <el-checkbox-group :model-value="actionsOf(page.id)" class="action-grid" @change="setActions(page.id, $event)">
              <el-checkbox v-for="action in ACTIONS" :key="action.value" :value="action.value">{{ action.label }}</el-checkbox>
            </el-checkbox-group>
          </article>
        </div>
        <el-empty v-else description="没有匹配的页面" :image-size="60" />
      </el-tab-pane>
      <el-tab-pane :label="`小程序授权（${miniGrantedCount}/${miniPages.length}）`" name="miniapp">
        <div class="mini-tip">小程序与 Web 后台共用同一套页面权限：这里勾选等价于在「Web 后台页面」中勾选对应页面与动作，保存后两边同时生效。</div>
        <div class="permission-grid mini-grid">
          <article v-for="item in miniPages" :key="item.key" class="permission-item">
            <div class="permission-head">
              <el-checkbox :model-value="miniHasView(item)" :disabled="!item.pageId" @change="toggleMiniView(item, $event)">可访问</el-checkbox>
              <div class="permission-title">
                <span class="permission-name">{{ item.name }}</span>
                <small>{{ item.description }} · {{ item.routePath }}</small>
              </div>
            </div>
            <el-checkbox-group
              v-if="item.extras.length"
              :model-value="miniExtrasOf(item)"
              class="action-grid"
              :disabled="!item.pageId || !miniHasView(item)"
              @change="setMiniExtras(item, $event)"
            >
              <el-checkbox v-for="action in item.extras" :key="action.value" :value="action.value">{{ action.label }}</el-checkbox>
            </el-checkbox-group>
            <div v-if="!item.pageId" class="mini-missing">后台未配置页面资源 {{ item.routePath }}，请先在「页面管理」维护后再授权</div>
          </article>
        </div>
      </el-tab-pane>
    </el-tabs>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="emit('update:modelValue', false)">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存授权</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { saveRolePermissions, updateOne } from '../api/crud'
import { AUTH_SCOPE, AUTH_SCOPE_OPTIONS, PERMISSION_ACTION } from '../constants/business'

const ACTIONS = [
  { value: PERMISSION_ACTION.VIEW, label: '查看' },
  { value: PERMISSION_ACTION.ADD, label: '新增' },
  { value: PERMISSION_ACTION.EDIT, label: '修改' },
  { value: PERMISSION_ACTION.DELETE, label: '删除' },
  { value: PERMISSION_ACTION.APPROVE, label: '审批' }
]
const props = defineProps({
  modelValue: Boolean,
  role: { type: Object, default: null },
  pages: { type: Array, default: () => [] },
  permissions: { type: Array, default: () => [] }
})
const emit = defineEmits(['update:modelValue', 'saved'])
const activeTab = ref('web')
const selected = ref({})
const saving = ref(false)
const keyword = ref('')
const moduleFilter = ref('')

// 小程序授权页签：与 Web 共用同一批页面资源（routePath 对应 t_ct_page.route_path），
// 这里按小程序实际用到的模块和动作展示，读写同一份 selected，保存时仍走角色权限批量保存接口。
const MINIAPP_PAGES = [
  { key: 'plan', name: '生产计划', description: '计划列表、工序进度、下发生产', routePath: '/production', extras: [{ value: PERMISSION_ACTION.APPROVE, label: '下发生产（审批）' }] },
  { key: 'prodTasks', name: '工序任务', description: '各工序任务、进度与质检状态（授予任一工序页也可）', routePath: '/production/tasks', extras: [] },
  { key: 'report', name: '计件报工 / 我的工资', description: '提交报工、报工记录、我的工资', routePath: '/wage?tab=wage-reports', extras: [{ value: PERMISSION_ACTION.EDIT, label: '提交报工（修改）' }] },
  { key: 'reimburse', name: '报账管理', description: '报账单查询、详情、递交与审批', routePath: '/finance?tab=finance-reimbursements', extras: [{ value: PERMISSION_ACTION.EDIT, label: '递交审核（修改）' }, { value: PERMISSION_ACTION.APPROVE, label: '审核通过/驳回（审批）' }] },
  { key: 'device', name: '设备台账', description: '设备列表与设备详情', routePath: '/equipment?tab=devices', extras: [] },
  { key: 'deviceLogs', name: '设备保养维修', description: '保养维修记录查询', routePath: '/equipment?tab=device-logs', extras: [] },
  { key: 'deviceDispatches', name: '设备调度记录', description: '设备调度、拉货送达与维修处理', routePath: '/equipment?tab=device-dispatches', extras: [] },
  { key: 'deviceRepairs', name: '设备报修记录', description: '设备报修与维修处理', routePath: '/equipment?tab=device-repairs', extras: [] },
  { key: 'orders', name: '订单管理', description: '订单列表与订单详情', routePath: '/orders', extras: [] },
  { key: 'samples', name: '样衣管理', description: '样衣列表、寄送与客户确认状态', routePath: '/samples', extras: [] },
  { key: 'purchases', name: '采购管理', description: '采购订单列表与详情', routePath: '/purchases', extras: [] },
  { key: 'purchaseReceipts', name: '到货记录', description: '采购到货记录与入库状态', routePath: '/purchases?tab=purchase-receipts', extras: [] },
  { key: 'quality', name: '质检管理', description: '生产抽检记录与质检结果', routePath: '/quality', extras: [] },
  { key: 'shipping', name: '成品发货', description: '发货单、出库与签收状态', routePath: '/shipping', extras: [] },
  { key: 'outsourcing', name: '外部加工', description: '委外加工与受托加工单查询', routePath: '/outsourcing', extras: [] },
  { key: 'qrCodes', name: '生产二维码', description: '订单二维码、工序进度与预警', routePath: '/production/qr-codes', extras: [] },
  { key: 'miscOrders', name: '其他事项', description: '设备、固资、装修等费用单据', routePath: '/misc?tab=misc-orders', extras: [] },
  { key: 'miscItems', name: '其他事项明细', description: '其他事项的项目明细', routePath: '/misc?tab=misc-order-items', extras: [] },
  { key: 'warehouses', name: '仓库管理', description: '仓库台账与库位', routePath: '/warehouse?tab=warehouses', extras: [] },
  { key: 'stocks', name: '库存管理', description: '库存现存、占用与安全库存', routePath: '/warehouse?tab=stocks', extras: [] },
  { key: 'stockFlows', name: '出入库流水', description: '入库、出库流水与记账状态', routePath: '/warehouse?tab=stock-flows', extras: [] },
  { key: 'financeSettles', name: '结算管理', description: '客户/供应商对账结算', routePath: '/finance?tab=finance-settles', extras: [] },
  { key: 'financeReceivables', name: '应收管理', description: '应收单与未收余额', routePath: '/finance?tab=finance-receivables', extras: [] },
  { key: 'financePayables', name: '应付管理', description: '应付单与未付余额', routePath: '/finance?tab=finance-payables', extras: [] },
  { key: 'financeFlows', name: '资金流水', description: '收付款流水与审核状态', routePath: '/finance?tab=finance-flows', extras: [] },
  { key: 'financePlans', name: '收付款计划', description: '收付款节点与计划金额', routePath: '/finance?tab=finance-plans', extras: [] },
  { key: 'financeInvoices', name: '发票管理', description: '开票登记与关联单据', routePath: '/finance?tab=finance-invoices', extras: [] },
  { key: 'publicAccounts', name: '公共账户', description: '内部账户余额与当月收支', routePath: '/public-accounts', extras: [] }
]
function normalizeRoute(route) {
  return String(route || '').trim().toLowerCase()
}
// 授权范围（单选）：1 全公司 / 2 本公司全部 / 3 本部门及下级 / 4 仅本人。
const authScope = ref(AUTH_SCOPE.DEPT_SUB)

// 权限节点按模块归类展示：兼容历史数据中 module_code 编码不规范/乱码的页面，以路由前缀为准。
const MODULE_LABELS = {
  '基础资料': '基础信息管理',
  '系统': '员工与组织',
  business: '业务',
  equipment: '设备管理',
  finance: '财务管理',
  misc: '其他事项',
  order: '订单管理',
  production: '生产管理',
  purchase: '采购管理',
  quality: '质检管理',
  shipping: '成品发货',
  wage: '计件工资',
  warehouse: '仓库管理'
}
const MODULE_PRIORITY = ['基础信息管理', '员工与组织']

function moduleLabelOf(page) {
  const route = String(page?.routePath || '')
  if (route.startsWith('/basic') || route === '/styles' || route.startsWith('/styles/')) return '基础信息管理'
  if (route.startsWith('/organization')) return '员工与组织'
  const code = String(page?.moduleCode || '').trim()
  return MODULE_LABELS[code] || code || '系统'
}

const moduleOptions = computed(() => {
  const labels = [...new Set(props.pages.map(moduleLabelOf))]
  return labels.sort((a, b) => {
    const ai = MODULE_PRIORITY.indexOf(a)
    const bi = MODULE_PRIORITY.indexOf(b)
    if (ai !== -1 || bi !== -1) return (ai === -1 ? 99 : ai) - (bi === -1 ? 99 : bi)
    return a.localeCompare(b, 'zh-CN')
  })
})

const grantedPageCount = computed(() => props.pages.filter(page => actionsOf(page.id).length).length)
// 页面名称或模块名称模糊筛选：只过滤显示，不改变已勾选状态。
const filteredPages = computed(() => {
  const term = keyword.value.trim().toLowerCase()
  const module = moduleFilter.value
  return props.pages.filter(page => {
    const label = moduleLabelOf(page)
    if (module && label !== module) return false
    if (!term) return true
    return String(page.pageName || '').toLowerCase().includes(term) || label.toLowerCase().includes(term)
  })
})
const currentScopeHint = computed(() => {
  const hit = AUTH_SCOPE_OPTIONS.find(item => item.value === authScope.value)
  return hit ? hit.hint : ''
})

// 根据角色记录回显授权范围：优先用后端推导的 authScope，老数据按 dataScope + crossCompany 兜底。
function resolveAuthScope(role) {
  if (!role) return AUTH_SCOPE.DEPT_SUB
  if (role.authScope !== null && role.authScope !== undefined && role.authScope !== '') return Number(role.authScope)
  if (Number(role.crossCompany) === 1 && Number(role.dataScope) === 1) return AUTH_SCOPE.ALL_COMPANY
  if (Number(role.dataScope) === 1) return AUTH_SCOPE.COMPANY_ALL
  if (Number(role.dataScope) === 2) return AUTH_SCOPE.DEPT_SUB
  return AUTH_SCOPE.SELF
}

function currentPermissions() {
  if (!props.role) return []
  return props.permissions.filter(item =>
    Number(item.subjectType) === 1 &&
    Number(item.subjectId) === Number(props.role.id) &&
    Number(item.operState) === 1
  )
}

function pageChecked(pageId) {
  return actionsOf(pageId).length > 0
}

function actionsOf(pageId) {
  return selected.value[pageId] || []
}

function togglePage(pageId, checked) {
  selected.value = { ...selected.value, [pageId]: checked ? ACTIONS.map(item => item.value) : [] }
}

function setActions(pageId, actions) {
  selected.value = { ...selected.value, [pageId]: [...actions] }
}

// 把小程序条目按 routePath 关联到后台页面资源；环境里没配该页面时 pageId 为 null，页面上给出提示。
const miniPages = computed(() => MINIAPP_PAGES.map(item => {
  const target = normalizeRoute(item.routePath)
  const page = props.pages.find(p => normalizeRoute(p.routePath) === target)
  return { ...item, pageId: page ? Number(page.id) : null }
}))

function miniHasView(item) {
  return Boolean(item.pageId) && actionsOf(item.pageId).includes(PERMISSION_ACTION.VIEW)
}

const miniGrantedCount = computed(() => miniPages.value.filter(item => miniHasView(item)).length)

function miniExtrasOf(item) {
  const codes = item.extras.map(action => action.value)
  return actionsOf(item.pageId).filter(code => codes.includes(code))
}

// 勾选「可访问」只授予查看权限；取消时清空该页全部动作，与 Web 页签取消「可访问」的口径一致。
function toggleMiniView(item, checked) {
  if (!item.pageId) return
  const current = actionsOf(item.pageId)
  selected.value = {
    ...selected.value,
    [item.pageId]: checked
      ? (current.includes(PERMISSION_ACTION.VIEW) ? current : [...current, PERMISSION_ACTION.VIEW])
      : []
  }
}

function setMiniExtras(item, codes) {
  if (!item.pageId) return
  const actionCodes = item.extras.map(action => action.value)
  const kept = actionsOf(item.pageId).filter(code => !actionCodes.includes(code))
  selected.value = { ...selected.value, [item.pageId]: [...kept, ...codes] }
}

watch(() => props.modelValue, visible => {
  if (!visible) return
  activeTab.value = 'web'
  keyword.value = ''
  moduleFilter.value = ''
  authScope.value = resolveAuthScope(props.role)
  const next = {}
  for (const item of currentPermissions()) {
    const pageId = Number(item.pageId)
    next[pageId] = [...new Set([...(next[pageId] || []), item.actionCode])]
  }
  selected.value = next
})

// 全选只作用于当前显示的页面，搜索时不会误选到被筛选隐藏的页面。
function selectAll() {
  const next = { ...selected.value }
  filteredPages.value.forEach(page => { next[page.id] = ACTIONS.map(item => item.value) })
  selected.value = next
}

// 清空同样只作用于当前显示的页面，避免搜索后清空误删其他页面的授权。
function clearAll() {
  if (!keyword.value.trim() && !moduleFilter.value) {
    selected.value = {}
    return
  }
  const next = { ...selected.value }
  filteredPages.value.forEach(page => { delete next[page.id] })
  selected.value = next
}

async function save() {
  if (!props.role) return
  if (!authScope.value) {
    ElMessage.warning('请选择授权范围')
    return
  }
  saving.value = true
  try {
    // 授权范围随角色一起保存：后端按 authScope 统一换算 data_scope + cross_company 并校验。
    const roleResponse = await updateOne('/ct/roles', props.role.id, {
      roleCode: props.role.roleCode,
      roleName: props.role.roleName,
      roleType: props.role.roleType,
      inheritDept: props.role.inheritDept,
      status: props.role.status,
      sortNo: props.role.sortNo,
      remark: props.role.remark,
      authScope: authScope.value
    })
    if (roleResponse.data?.code !== 0) throw new Error(roleResponse.data?.message || '保存授权范围失败')
    // 一次性提交角色完整授权集合，由后端事务内批量替换，避免逐条新增/删除产生数百次请求。
    const items = []
    Object.entries(selected.value).forEach(([pageId, actions]) => {
      ;(actions || []).forEach(action => items.push({ pageId: Number(pageId), actionCode: action }))
    })
    const permissionResponse = await saveRolePermissions(props.role.id, items)
    if (permissionResponse.data?.code !== 0) {
      throw new Error(permissionResponse.data?.message || '保存角色权限失败')
    }
    ElMessage.success('角色权限已保存，员工重新登录后生效')
    emit('update:modelValue', false)
    emit('saved')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error?.message || '保存角色权限失败')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.scope-bar { margin-bottom: 14px; padding: 11px 12px; border: 1px solid #e4e7ed; border-radius: 8px; background: #fafbfc; }
.scope-head { display: flex; align-items: baseline; gap: 10px; margin-bottom: 9px; }
.scope-label { color: #334155; font-size: 13px; font-weight: 600; }
.scope-hint { color: #98a2b3; font-size: 12px; }
.scope-options { display: flex; flex-wrap: wrap; gap: 8px 10px; }
.scope-options :deep(.el-radio) { margin-right: 0; }
.scope-options :deep(.el-radio__label) { font-size: 13px; }
.permission-toolbar { display:flex; align-items:center; justify-content:space-between; gap:12px; margin-bottom:13px; color:#667085; font-size:12px; flex-wrap:wrap; }
.permission-actions { display:flex; align-items:center; gap:8px; flex-wrap:wrap; }
.permission-module { width:150px; }
.permission-search { width:200px; }
.permission-grid { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:10px; max-height:58vh; overflow-y:auto; padding:2px; }
.permission-item { min-width:0; padding:11px 12px; border:1px solid #e4e7ed; border-radius:8px; background:#fff; }
.permission-head { display:flex; align-items:flex-start; gap:8px; }
.permission-title { display:flex; min-width:0; flex:1; flex-direction:column; gap:3px; }
.permission-name { color:#334155; font-size:13px; font-weight:600; }
.permission-title small { overflow:hidden; color:#98a2b3; font-size:11px; text-overflow:ellipsis; white-space:nowrap; }
.permission-tabs :deep(.el-tabs__header) { margin-bottom: 12px; }
.mini-tip { margin-bottom: 10px; padding: 8px 11px; border: 1px dashed #d6e0f0; border-radius: 6px; background: #f5f9ff; color: #5b6b82; font-size: 12px; line-height: 1.6; }
.mini-grid { max-height: 52vh; }
.mini-missing { margin: 8px 0 0 24px; color: #d9534f; font-size: 12px; }
.action-grid { display:flex; flex-wrap:wrap; gap:4px 12px; margin:9px 0 0 24px; }
.action-grid :deep(.el-checkbox) { height:24px; margin-right:0; }
.action-grid :deep(.el-checkbox__label) { padding-left:4px; font-size:12px; color:#606266; }
@media (max-width:700px) { .permission-grid { grid-template-columns:1fr; } }
</style>
