<template>
  <section class="content-panel approval-flow-panel">
    <div class="panel-heading">
      <div>
        <h3>审批流配置</h3>
        <p>配置报账、公共账户等业务单据的审批节点（整条流按角色/按人员，或节点自定义混合配置）；刚创建的审批流为初始状态，启动后才能被单据选用。</p>
      </div>
      <div class="panel-heading-actions">
        <el-button v-if="canAdd" type="primary" @click="openCreate">新增审批流</el-button>
      </div>
    </div>

    <div class="table-toolbar">
      <el-input v-model="query.keyword" class="search-input" clearable placeholder="搜索审批编码、审批流程名称" @keyup.enter="search" @clear="search" />
      <el-select v-model="query.flowType" clearable placeholder="使用类型" style="width: 140px" @change="search">
        <el-option v-for="item in bizTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="query.status" clearable placeholder="状态" style="width: 130px" @change="search">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-if="isAllCompaniesView" v-model="query.companyId" clearable placeholder="所属公司" style="width: 150px" @change="search">
        <el-option v-for="item in formCompanyOptions" :key="item.id" :label="item.name" :value="Number(item.id)" />
      </el-select>
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
      <div class="table-toolbar-actions"><span class="record-count">共 {{ total }} 条</span></div>
    </div>

    <el-table v-loading="loading" :data="rows" row-key="id" border stripe :empty-text="emptyText">
      <el-table-column prop="flowCode" label="审批流程编码" width="170" />
      <el-table-column prop="flowName" label="审批流程名称" min-width="150" show-overflow-tooltip />
      <el-table-column label="使用类型" width="100" align="center">
        <template #default="{ row }">
          <el-tag effect="plain" type="info">{{ bizTypeLabel(row.flowType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="companyName" label="所属公司" width="120" align="center">
        <template #default="{ row }">{{ row.companyName || '—' }}</template>
      </el-table-column>
      <el-table-column label="配置方式" width="110" align="center">
        <template #default="{ row }">
          <el-tag effect="plain" :type="Number(row.assignMode) === 2 ? 'success' : (Number(row.assignMode) === 3 ? 'primary' : 'warning')">{{ assignModeLabel(row.assignMode) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="审批节点" min-width="320">
        <template #default="{ row }">
          <div v-if="row.nodes && row.nodes.length" class="node-chain">
            <template v-for="(node, index) in row.nodes" :key="node.id || index">
              <el-popover v-if="node.assignType === 1" trigger="click" placement="top" :width="300">
                <template #reference>
                  <span class="node-chip node-chip-role" title="点击查看该角色人员">
                    <b>{{ node.nodeName }}</b>
                    <em>{{ node.roleName }}</em>
                  </span>
                </template>
                <div class="role-popover">
                  <div class="role-popover-title">角色：{{ node.roleName }}（{{ roleStaffs(node.roleId).length }} 人）</div>
                  <div v-if="roleStaffs(node.roleId).length" class="role-popover-list">
                    <el-tag v-for="staff in roleStaffs(node.roleId)" :key="staff.id" size="small" effect="plain">
                      {{ staff.staffName }}{{ staff.staffCode ? '（' + staff.staffCode + '）' : '' }}
                    </el-tag>
                  </div>
                  <div v-else class="role-popover-empty">该角色下暂无可用人员</div>
                </div>
              </el-popover>
              <span v-else class="node-chip node-chip-staff">
                <b>{{ node.nodeName }}</b>
                <em>{{ node.staffName }}</em>
              </span>
              <span v-if="index < row.nodes.length - 1" class="node-arrow">→</span>
            </template>
          </div>
          <span v-else class="muted-text">未配置节点</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" effect="light">{{ flowStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="使用情况" width="130">
        <template #default="{ row }">
          <div class="usage-cell">
            <span>{{ row.usedCount > 0 ? '已使用 ' + row.usedCount + ' 张' : '未使用' }}</span>
            <span v-if="row.runningCount > 0" class="usage-running">审批中 {{ row.runningCount }} 张</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="creatorName" label="创建人" width="90" />
      <el-table-column label="创建时间" width="165">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="250" align="center">
        <template #default="{ row }">
          <div class="flow-actions">
            <el-button v-if="canEdit" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status !== 1 && canEdit" link type="success" @click="enableRow(row)">{{ row.status === 0 ? '启动' : '启用' }}</el-button>
            <el-button v-if="row.status === 1 && canEdit" link type="warning" @click="disableRow(row)">停用</el-button>
            <el-button v-if="row.status !== 1 && canDelete" link type="danger" @click="removeRow(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
      layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50]" :total="total"
      @current-change="load" @size-change="search" />

    <el-dialog v-model="formVisible" :title="editingId ? '编辑审批流' : '新增审批流'" width="820px" top="5vh" destroy-on-close>
      <p class="form-hint">带 * 的字段为必填项；审批流创建后为初始状态，点击“启动”后才可被单据选用。</p>
      <el-form :model="form" label-width="110px">
        <el-row :gutter="18">
          <el-col :span="12">
            <el-form-item label="审批流程编码">
              <el-input v-model="form.flowCode" disabled :placeholder="editingId ? '' : '保存后自动生成'" />
              <div class="form-hint code-hint">自动生成，规则：业务类型前缀 + 流程名简称 + APPROVAL</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="审批流程名称" required>
              <el-input v-model="form.flowName" maxlength="100" placeholder="例如：报账通用审批流程" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="使用类型" required>
              <el-select v-model="form.flowType" placeholder="请选择使用类型" style="width: 100%" :disabled="editingUsed">
                <el-option v-for="item in bizTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适用公司" required>
              <el-select v-model="form.companyId" placeholder="请选择适用公司" style="width: 100%" :disabled="editingUsed || !isCrossCompanyUserLogin">
                <el-option v-for="item in formCompanyOptions" :key="item.id" :label="item.name" :value="Number(item.id)" />
              </el-select>
              <div class="form-hint code-hint">{{ editingUsed ? '该审批流已被单据使用，不能修改适用公司' : '每条审批流只归属一家公司，单据只使用所属公司的启用流程' }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="配置方式" required>
              <el-radio-group v-model="form.assignMode" @change="onModeChange">
                <el-radio-button v-for="item in assignModeOptions" :key="item.value" :value="item.value">{{ item.label }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="审批节点" required>
          <div class="node-editor">
            <div v-if="!form.nodes.length" class="node-editor-empty">请添加审批节点，审批时按节点顺序依次流转（第一个节点先审批）。</div>
            <div v-for="(node, index) in form.nodes" :key="node.key" class="node-editor-row">
              <span class="node-order">{{ index + 1 }}</span>
              <el-select v-if="Number(form.assignMode) === 3" v-model="node.assignType" class="node-type-select" style="width: 104px" @change="onNodeTypeChange(node)">
                <el-option label="按角色" :value="1" />
                <el-option label="按人员" :value="2" />
              </el-select>
              <el-select v-if="nodeAssignType(node) === 1" v-model="node.roleId" filterable placeholder="请选择角色" class="node-select"
                @change="value => onNodeTargetChange(node, value)">
                <el-option v-for="role in options.roles" :key="role.id" :label="role.roleName + '（' + role.staffs.length + '人）'" :value="role.id" />
              </el-select>
              <!-- 按人员：点击弹框选择，支持按姓名、工号、登录名模糊查询 -->
              <div v-else class="node-staff-picker">
                <el-input
                  :model-value="staffDisplay(node.staffId)"
                  readonly
                  placeholder="点击选择人员"
                  class="node-staff-trigger"
                  @click="openStaffPicker(node)"
                />
                <el-button v-if="node.staffId" link type="primary" @click="clearNodeStaff(node)">清空</el-button>
              </div>
              <el-input v-model="node.nodeName" maxlength="100" class="node-name-input"
                :placeholder="nodeAssignType(node) === 1 ? '节点名称（默认取角色名）' : '节点名称（默认取人员名）'" />
              <el-button link type="primary" :disabled="index === 0" @click="moveNode(index, -1)">上移</el-button>
              <el-button link type="primary" :disabled="index === form.nodes.length - 1" @click="moveNode(index, 1)">下移</el-button>
              <el-button link type="danger" @click="removeNode(index)">移除</el-button>
            </div>
            <el-button type="primary" plain size="small" :disabled="form.nodes.length >= 20" @click="addNode">添加节点</el-button>
            <div v-if="previewNames.length" class="node-preview">
              <span class="node-preview-label">流程预览：</span>
              <template v-for="(name, index) in previewNames" :key="index">
                <span class="node-preview-chip">{{ name }}</span>
                <span v-if="index < previewNames.length - 1" class="node-arrow">→</span>
              </template>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveForm">保存</el-button>
      </template>
    </el-dialog>

    <LookupPickerDialog
      v-model="staffPickerVisible"
      title="选择审批人员"
      :rows="options.staffs"
      :columns="staffPickerColumns"
      :filters="staffPickerFilters"
      :selected-key="staffPickerNode?.staffId"
      @confirm="selectNodeStaff"
    />
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { enumOptions, dictOptions } from '../utils/options'
import {
  getApprovalFlows, getApprovalFlowOptions, createApprovalFlow, updateApprovalFlow,
  deleteApprovalFlow, enableApprovalFlow, disableApprovalFlow
} from '../api/approvalFlows'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import { hasPermission, getStoredUser } from '../utils/auth'
import { PERMISSION_ACTION } from '../constants/business'
import { getSelectableCompanies, getSelectedCompanyId, isCrossCompanyUser } from '../utils/company'

// 当前登录人与公司上下文：审批流按公司归属，跨公司用户在「全部公司」视图可按公司筛选。
const loginUser = getStoredUser()
const isCrossCompanyUserLogin = isCrossCompanyUser(loginUser)
const selectedCompanyId = getSelectedCompanyId(loginUser)
const isAllCompaniesView = isCrossCompanyUserLogin && selectedCompanyId === 0
const formCompanyOptions = computed(() => getSelectableCompanies(loginUser))
// 新增审批流默认归属：当前选中公司 > 登录人所属公司 > 第一个可选公司
function defaultCompanyId() {
  if (selectedCompanyId && selectedCompanyId > 0) return selectedCompanyId
  const homeCompanyId = Number(loginUser?.companyId || 0)
  if (homeCompanyId > 0) return homeCompanyId
  return formCompanyOptions.value.length ? Number(formCompanyOptions.value[0].id) : null
}

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(10)
const query = reactive({ keyword: '', flowType: null, status: null, companyId: null })
const canAdd = computed(() => hasPermission('/basic?tab=approval-flows', PERMISSION_ACTION.ADD))
const canEdit = computed(() => hasPermission('/basic?tab=approval-flows', PERMISSION_ACTION.EDIT))
const canDelete = computed(() => hasPermission('/basic?tab=approval-flows', PERMISSION_ACTION.DELETE))
const emptyText = computed(() => (String(query.keyword || '').trim() || query.flowType != null || query.status != null || query.companyId != null)
  ? '没有符合条件的审批流，可调整筛选或点击「重置」'
  : '暂无审批流，点击右上角“新增审批流”开始配置')
const options = reactive({ roles: [], staffs: [] })
const bizTypeOptions = computed(() => dictOptions('APPROVAL_BIZ_TYPE'))
const statusOptions = computed(() => enumOptions('APPROVAL_FLOW_STATUS'))
const assignModeOptions = computed(() => enumOptions('APPROVAL_ASSIGN_MODE'))

const formVisible = ref(false)
const editingId = ref(null)
const editingUsed = ref(false)
const form = reactive({ flowCode: '', flowName: '', flowType: 1, companyId: null, assignMode: 1, remark: '', nodes: [] })
let nodeKeySeed = 0

function formatTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 19)
}

function bizTypeLabel(value) {
  return bizTypeOptions.value.find(item => String(item.value) === String(value))?.label || value || '—'
}

function assignModeLabel(value) {
  return assignModeOptions.value.find(item => String(item.value) === String(value))?.label
    || ({ 1: '按角色', 2: '按人员', 3: '节点自定义' }[Number(value)] || '按角色')
}

// 节点实际配置类型：节点自定义模式下取节点自身 assignType，否则统一取审批流配置方式。
function nodeAssignType(node) {
  if (Number(form.assignMode) === 3) return Number(node.assignType) === 2 ? 2 : 1
  return Number(form.assignMode) === 2 ? 2 : 1
}

// 节点自定义模式下切换节点审批人类型：清空原角色/人员与自动带出的节点名称。
function onNodeTypeChange(node) {
  node.roleId = null
  node.staffId = null
  node.nodeName = ''
}

function flowStatusLabel(value) {
  return statusOptions.value.find(item => String(item.value) === String(value))?.label || value || '—'
}

function statusTagType(value) {
  return { 0: 'info', 1: 'success', 2: 'warning' }[Number(value)] || 'info'
}

function staffLabel(staff) {
  const dept = staff.deptName ? ' · ' + staff.deptName : ''
  return staff.staffName + (staff.staffCode ? '（' + staff.staffCode + '）' : '') + dept
}

// 按人员配置：人员通过弹框选择，支持按姓名、工号、登录名模糊查询。
const staffPickerVisible = ref(false)
const staffPickerNode = ref(null)
const staffPickerColumns = [
  { prop: 'staffCode', label: '工号', width: 110 },
  { prop: 'staffName', label: '姓名', width: 110 },
  { prop: 'loginName', label: '登录名', width: 140 },
  { prop: 'deptName', label: '所属部门', minWidth: 140 }
]
const staffPickerFilters = [
  {
    prop: 'keyword',
    label: '姓名/工号/登录名',
    placeholder: '输入姓名、工号或登录名模糊查询',
    accessor: row => [row.staffName, row.staffCode, row.loginName].filter(Boolean).join(' ')
  }
]
// 节点输入框展示已选人员：姓名（工号） · 部门
function staffDisplay(staffId) {
  const staff = options.staffs.find(item => item.id === staffId)
  return staff ? staffLabel(staff) : ''
}
function openStaffPicker(node) {
  staffPickerNode.value = node
  staffPickerVisible.value = true
}
function selectNodeStaff(staff) {
  const node = staffPickerNode.value
  if (!node || !staff) return
  const previous = options.staffs.find(item => item.id === node.staffId)
  node.staffId = staff.id
  // 节点名称为空或仍是上一位人员姓名时，自动带出本次选择的人员姓名
  if (!node.nodeName?.trim() || node.nodeName === previous?.staffName) node.nodeName = staff.staffName || ''
}
function clearNodeStaff(node) {
  node.staffId = null
}

// 角色下的有效人员（含部门继承角色），用于列表点击角色时查看。
function roleStaffs(roleId) {
  return options.roles.find(role => role.id === roleId)?.staffs || []
}

const previewNames = computed(() => form.nodes.map(node => {
  if (node.nodeName?.trim()) return node.nodeName.trim()
  if (nodeAssignType(node) === 1) {
    return options.roles.find(role => role.id === node.roleId)?.roleName || '未选择角色'
  }
  return options.staffs.find(staff => staff.id === node.staffId)?.staffName || '未选择人员'
}))

async function load() {
  loading.value = true
  try {
    const response = await getApprovalFlows({
      current: current.value, size: size.value, keyword: query.keyword || undefined,
      flowType: query.flowType ?? undefined, status: query.status ?? undefined,
      companyId: isAllCompaniesView ? (query.companyId ?? undefined) : undefined
    })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '审批流查询失败')
    rows.value = payload?.data?.records || []
    total.value = payload?.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '审批流查询失败')
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  try {
    const response = await getApprovalFlowOptions()
    if (response.data?.code !== 0) throw new Error(response.data?.message || '审批流选项加载失败')
    options.roles = response.data.data?.roles || []
    options.staffs = response.data.data?.staffs || []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '审批流选项加载失败')
  }
}

function search() {
  current.value = 1
  load()
}

function resetSearch() {
  query.keyword = ''
  query.flowType = null
  query.status = null
  query.companyId = null
  current.value = 1
  load()
}

function newNode() {
  nodeKeySeed += 1
  return { key: nodeKeySeed, nodeName: '', assignType: 1, roleId: null, staffId: null }
}

async function openCreate() {
  await loadOptions()
  editingId.value = null
  editingUsed.value = false
  Object.assign(form, { flowCode: '', flowName: '', flowType: bizTypeOptions.value[0]?.value ?? 1, companyId: defaultCompanyId(), assignMode: 1, remark: '', nodes: [newNode()] })
  formVisible.value = true
}

function openEdit(row) {
  if (Number(row.runningCount) > 0) {
    ElMessage.warning('该审批流存在 ' + row.runningCount + ' 张正在审批中的单据，暂不能编辑')
    return
  }
  editingId.value = row.id
  editingUsed.value = Number(row.usedCount) > 0
  const editMode = Number(row.assignMode) === 3 ? 3 : (Number(row.assignMode) === 2 ? 2 : 1)
  const defaultType = editMode === 2 ? 2 : 1
  Object.assign(form, {
    flowCode: row.flowCode || '', flowName: row.flowName || '', flowType: row.flowType,
    companyId: row.companyId ? Number(row.companyId) : defaultCompanyId(),
    assignMode: editMode, remark: row.remark || '',
    nodes: (row.nodes || []).map(node => ({
      key: (nodeKeySeed += 1), nodeName: node.nodeName || '',
      assignType: editMode === 3 ? (Number(node.assignType) === 2 ? 2 : 1) : defaultType,
      roleId: node.roleId || null, staffId: node.staffId || null
    }))
  })
  if (!form.nodes.length) form.nodes.push(newNode())
  loadOptions()
  formVisible.value = true
}

// 切换配置方式时的节点处理：切到节点自定义时尽量保留已选目标，切回整条按角色/按人员时清空已选。
function onModeChange() {
  if (Number(form.assignMode) === 3) {
    form.nodes.forEach(node => {
      node.assignType = node.roleId ? 1 : (node.staffId ? 2 : 1)
    })
    return
  }
  const type = Number(form.assignMode) === 2 ? 2 : 1
  form.nodes.forEach(node => {
    node.assignType = type
    node.roleId = null
    node.staffId = null
    node.nodeName = ''
  })
}

function addNode() {
  if (form.nodes.length >= 20) return ElMessage.warning('审批节点最多 20 个')
  form.nodes.push(newNode())
}

function removeNode(index) {
  form.nodes.splice(index, 1)
}

function moveNode(index, offset) {
  const target = index + offset
  if (target < 0 || target >= form.nodes.length) return
  const list = [...form.nodes]
  const [moved] = list.splice(index, 1)
  list.splice(target, 0, moved)
  form.nodes = list
}

// 选择角色/人员后，如果节点名称未手填，默认带出名称。
function onNodeTargetChange(node, value) {
  if (node.nodeName?.trim()) return
  if (nodeAssignType(node) === 1) {
    node.nodeName = options.roles.find(role => role.id === value)?.roleName || ''
  } else {
    node.nodeName = options.staffs.find(staff => staff.id === value)?.staffName || ''
  }
}

function validateForm() {
  if (!form.flowName.trim()) return '请填写审批流程名称'
  if (!form.flowType) return '请选择使用类型'
  if (!form.companyId) return '请选择适用公司'
  if (!form.assignMode) return '请选择配置方式'
  if (!form.nodes.length) return '请至少添加一个审批节点'
  for (let i = 0; i < form.nodes.length; i += 1) {
    const node = form.nodes[i]
    const type = nodeAssignType(node)
    if (type === 1 && !node.roleId) return `第 ${i + 1} 个节点请选择角色`
    if (type === 2 && !node.staffId) return `第 ${i + 1} 个节点请选择人员`
  }
  return ''
}

async function saveForm() {
  const errorText = validateForm()
  if (errorText) return ElMessage.warning(errorText)
  saving.value = true
  try {
    const payload = {
      flowName: form.flowName.trim(), flowType: form.flowType,
      companyId: Number(form.companyId), assignMode: form.assignMode, remark: form.remark,
      nodes: form.nodes.map(node => {
        const type = nodeAssignType(node)
        return {
          nodeName: node.nodeName?.trim() || null,
          assignType: type,
          roleId: type === 1 ? node.roleId : null,
          staffId: type === 2 ? node.staffId : null
        }
      })
    }
    const response = editingId.value
      ? await updateApprovalFlow(editingId.value, payload)
      : await createApprovalFlow(payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success(editingId.value ? '审批流已修改' : '审批流已创建，启动后可使用')
    formVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function enableRow(row) {
  try {
    await ElMessageBox.confirm(`确认${row.status === 0 ? '启动' : '启用'}审批流【${row.flowName}】吗？启用后单据可选择该审批流。`, '启用审批流', { type: 'warning' })
    const response = await enableApprovalFlow(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '启用失败')
    ElMessage.success('审批流已启用')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '启用失败')
  }
}

async function disableRow(row) {
  try {
    await ElMessageBox.confirm(`确认停用审批流【${row.flowName}】吗？停用后新单据不能选用，正在审批中的单据继续按原节点流转。`, '停用审批流', { type: 'warning' })
    const response = await disableApprovalFlow(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '停用失败')
    ElMessage.success('审批流已停用')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '停用失败')
  }
}

async function removeRow(row) {
  if (Number(row.usedCount) > 0) {
    ElMessage.warning('该审批流已被 ' + row.usedCount + ' 张单据使用，只能停用，不能删除')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除审批流【${row.flowName}】吗？删除后不可恢复。`, '删除审批流', { type: 'warning' })
    const response = await deleteApprovalFlow(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除失败')
    ElMessage.success('审批流已删除')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除失败')
  }
}

onMounted(async () => {
  await loadOptions()
  await load()
})
</script>

<style scoped>
.code-hint {
  font-size: 12px;
  line-height: 18px;
  color: #909399;
  margin-top: 2px;
}

.node-chain {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 6px;
}

.node-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  line-height: 20px;
  border: 1px solid transparent;
}

.node-chip b {
  font-weight: 600;
}

.node-chip em {
  font-style: normal;
  opacity: 0.85;
}

.node-chip-role {
  color: #8a5300;
  background: #fdf3e2;
  border-color: #f3d19e;
  cursor: pointer;
}

.node-chip-staff {
  color: #1f6f4a;
  background: #e9f7f0;
  border-color: #a8dcc2;
}

.node-arrow {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.muted-text {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.role-popover-title {
  margin-bottom: 8px;
  font-weight: 600;
  color: var(--ct-navy, #1f3556);
}

.role-popover-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.role-popover-empty {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.usage-cell {
  display: flex;
  flex-direction: column;
  line-height: 20px;
  font-size: 12px;
}

.usage-running {
  color: var(--el-color-warning);
  font-weight: 600;
}

.flow-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 2px 6px;
}

.node-editor {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.node-editor-empty {
  padding: 10px 12px;
  border: 1px dashed var(--el-border-color);
  border-radius: 4px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.node-editor-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.node-order {
  width: 22px;
  height: 22px;
  flex: 0 0 22px;
  border-radius: 50%;
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
  font-size: 12px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.node-select {
  width: 200px;
  flex: 0 0 200px;
}

.node-staff-picker {
  width: 200px;
  flex: 0 0 200px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.node-staff-trigger {
  flex: 1;
  cursor: pointer;
}

.node-name-input {
  flex: 1;
  min-width: 160px;
}

.node-preview {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 6px;
  padding: 8px 10px;
  background: var(--el-fill-color-light);
  border-radius: 4px;
  font-size: 12px;
}

.node-preview-label {
  color: var(--el-text-color-secondary);
}

.node-preview-chip {
  padding: 2px 8px;
  border-radius: 4px;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  color: var(--el-text-color-primary);
}
</style>
