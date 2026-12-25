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
const selected = ref({})
const saving = ref(false)
const keyword = ref('')
const moduleFilter = ref('')
// 授权范围（单选）：1 全公司 / 2 本公司全部 / 3 本部门及下级 / 4 仅本人。
const authScope = ref(AUTH_SCOPE.DEPT_SUB)

// 权限节点按模块归类展示：兼容历史数据中 module_code 编码不规范/乱码的页面，以路由前缀为准。
const MODULE_LABELS = {
  '基础资料': '基础信息管理',
  '系统': '员工与组织',
  equipment: '设备管理',
  finance: '财务管理',
  misc: '其他订单',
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

watch(() => props.modelValue, visible => {
  if (!visible) return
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
.action-grid { display:flex; flex-wrap:wrap; gap:4px 12px; margin:9px 0 0 24px; }
.action-grid :deep(.el-checkbox) { height:24px; margin-right:0; }
.action-grid :deep(.el-checkbox__label) { padding-left:4px; font-size:12px; color:#606266; }
@media (max-width:700px) { .permission-grid { grid-template-columns:1fr; } }
</style>
