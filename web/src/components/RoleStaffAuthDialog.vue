<template>
  <el-dialog
    :model-value="modelValue"
    :title="dialogTitle"
    width="1080px"
    destroy-on-close
    append-to-body
    class="role-staff-dialog"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div v-loading="loading" class="role-staff-body">
      <div class="role-summary">
        <div class="role-title">
          <strong>{{ info.roleName || role?.roleName || '角色' }}</strong>
          <el-tag size="small" effect="plain">{{ info.roleCode || role?.roleCode || '—' }}</el-tag>
          <el-tag size="small" type="info" effect="plain">授权范围：{{ authScopeLabel(info.authScope ?? role?.authScope) }}</el-tag>
        </div>
        <div class="role-stats">
          <span>当前选择 <strong>{{ selectedIds.size }}</strong> 人</span>
          <span>本次新增 <strong class="stat-added">{{ addedCount }}</strong> 人</span>
          <span>本次解除 <strong class="stat-removed">{{ removedCount }}</strong> 人</span>
        </div>
      </div>

      <div class="filter-bar">
        <el-input
          v-model="filterForm.keyword"
          clearable
          placeholder="工号 / 姓名 / 登录名 / 电话"
          class="filter-keyword"
          @keyup.enter="applyFilters"
          @clear="applyFilters"
        />
        <el-select v-model="filterForm.deptId" clearable filterable placeholder="全部部门" class="filter-dept">
          <el-option v-for="dept in deptOptions" :key="dept.id" :label="dept.name" :value="dept.id" />
        </el-select>
        <el-select v-model="filterForm.status" class="filter-status">
          <el-option label="全部状态" value="" />
          <el-option label="试用 + 在职" value="employed" />
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="filterForm.grantState" class="filter-grant">
          <el-option label="全部授权状态" value="" />
          <el-option label="该角色已授权" value="granted" />
          <el-option label="该角色未授权" value="ungranted" />
        </el-select>
        <el-button type="primary" @click="applyFilters">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <div class="list-toolbar">
        <span class="list-tip">
          共 {{ staffs.length }} 名员工，当前匹配 <strong>{{ filteredStaff.length }}</strong> 人
          <template v-if="originalIds.size"> · 原已授权 {{ originalIds.size }} 人</template>
          <template v-if="hiddenSelectedCount"> · 另有 {{ hiddenSelectedCount }} 名已授权员工不在当前公司范围，保持不变</template>
        </span>
        <div class="list-actions">
          <el-button link type="primary" :disabled="!selectableFiltered.length" @click="selectFiltered">全选当前筛选结果</el-button>
          <el-button link type="primary" :disabled="!selectableFiltered.length" @click="clearFiltered">取消当前筛选选择</el-button>
          <el-button link type="primary" @click="toggleShowAll">{{ showAll ? '分页显示' : '显示全部数据' }}</el-button>
        </div>
      </div>

      <el-table :data="pagedStaff" border height="420" row-key="id" class="staff-table" empty-text="没有匹配的员工">
        <el-table-column width="52" align="center">
          <template #header>
            <el-checkbox
              :model-value="allFilteredSelected"
              :indeterminate="someFilteredSelected && !allFilteredSelected"
              :disabled="!selectableFiltered.length"
              @change="toggleAllFiltered"
            />
          </template>
          <template #default="{ row }">
            <el-checkbox
              :model-value="isSelected(row)"
              :disabled="!canSelect(row)"
              @change="checked => toggleRow(row, checked)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="staffCode" label="工号" width="110" show-overflow-tooltip />
        <el-table-column prop="staffName" label="姓名" width="105" show-overflow-tooltip />
        <el-table-column prop="loginName" label="登录名" width="115" show-overflow-tooltip />
        <el-table-column label="部门" min-width="135" show-overflow-tooltip>
          <template #default="{ row }">{{ row.deptName || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="86" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="当前已有角色" min-width="190" show-overflow-tooltip>
          <template #default="{ row }">
            <div v-if="row.roleNames?.length" class="role-tags">
              <el-tag v-for="name in row.roleNames" :key="name" size="small" type="info" effect="plain">{{ name }}</el-tag>
            </div>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="电话" width="125" show-overflow-tooltip />
        <el-table-column prop="post" label="岗位" width="110" show-overflow-tooltip />
        <el-table-column label="该角色" width="92" align="center">
          <template #default="{ row }">
            <el-tag :type="isSelected(row) ? 'success' : 'info'" size="small" effect="light">
              {{ isSelected(row) ? '已授权' : '未授权' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-if="!showAll"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        background
        class="staff-pager"
        layout="total, sizes, prev, pager, next"
        :page-sizes="[10, 20, 50, 100]"
        :total="filteredStaff.length"
      />
    </div>

    <template #footer>
      <div class="dialog-footer">
        <span class="footer-tip">
          保存只更新「{{ info.roleName || role?.roleName || '当前角色' }}」角色授权，不影响员工的其他角色
        </span>
        <el-button @click="emit('update:modelValue', false)">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="loading" @click="save">保存授权</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRoleStaffAuth, saveRoleStaffAuth } from '../api/crud'
import { authScopeLabel, isEmployedStaffStatus, STAFF_STATUS } from '../constants/business'
import { enumOptions } from '../utils/options'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  role: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const loading = ref(false)
const saving = ref(false)
const staffs = ref([])
const selectedIds = ref(new Set())
const originalIds = ref(new Set())
const info = reactive({ roleId: null, roleCode: '', roleName: '', authScope: null })
const showAll = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)

const DEFAULT_FILTERS = { keyword: '', deptId: '', status: 'employed', grantState: '' }
const filterForm = reactive({ ...DEFAULT_FILTERS })
const appliedFilters = reactive({ ...DEFAULT_FILTERS })

const statusOptions = computed(() => enumOptions('STAFF_STATUS'))
const STATUS_FALLBACK = { 0: '未启用', 1: '试用', 2: '在职', 3: '离职', 4: '停用' }

const dialogTitle = computed(() => {
  const name = info.roleName || props.role?.roleName
  return name ? `人员授权 · ${name}` : '人员授权'
})

// 部门下拉按员工当前归属部门去重生成，展示名称优先取部门表 deptName。
const deptOptions = computed(() => {
  const map = new Map()
  staffs.value.forEach(staff => {
    if (!staff.deptId || map.has(Number(staff.deptId))) return
    map.set(Number(staff.deptId), staff.deptName || `部门 #${staff.deptId}`)
  })
  return [...map.entries()]
    .map(([id, name]) => ({ id, name }))
    .sort((left, right) => left.name.localeCompare(right.name, 'zh-CN'))
})

// 按已应用的查询条件过滤员工清单；授权状态按进入弹框时的已保存关系判断，勾选过程中列表不跳动。
const filteredStaff = computed(() => staffs.value.filter(staff => {
  const keyword = String(appliedFilters.keyword || '').trim().toLowerCase()
  if (keyword) {
    const haystack = [staff.staffCode, staff.staffName, staff.loginName, staff.phone]
      .filter(Boolean).join(' ').toLowerCase()
    if (!haystack.includes(keyword)) return false
  }
  if (appliedFilters.deptId !== '' && appliedFilters.deptId !== null && appliedFilters.deptId !== undefined) {
    if (Number(staff.deptId) !== Number(appliedFilters.deptId)) return false
  }
  if (appliedFilters.status === 'employed') {
    if (!isEmployedStaffStatus(staff.status)) return false
  } else if (appliedFilters.status !== '' && appliedFilters.status !== null && appliedFilters.status !== undefined) {
    if (Number(staff.status) !== Number(appliedFilters.status)) return false
  }
  if (appliedFilters.grantState === 'granted' && !originalIds.value.has(Number(staff.id))) return false
  if (appliedFilters.grantState === 'ungranted' && originalIds.value.has(Number(staff.id))) return false
  return true
}))

const selectableFiltered = computed(() => filteredStaff.value.filter(canSelect))
const pagedStaff = computed(() => {
  if (showAll.value) return filteredStaff.value
  const start = (currentPage.value - 1) * pageSize.value
  return filteredStaff.value.slice(start, start + pageSize.value)
})
const allFilteredSelected = computed(() => selectableFiltered.value.length > 0 &&
  selectableFiltered.value.every(row => selectedIds.value.has(Number(row.id))))
const someFilteredSelected = computed(() => selectableFiltered.value.some(row => selectedIds.value.has(Number(row.id))))
const addedCount = computed(() => [...selectedIds.value].filter(id => !originalIds.value.has(id)).length)
const removedCount = computed(() => [...originalIds.value].filter(id => !selectedIds.value.has(id)).length)
const hiddenSelectedCount = computed(() => {
  const visibleIds = new Set(staffs.value.map(staff => Number(staff.id)))
  return [...selectedIds.value].filter(id => !visibleIds.has(id)).length
})
const removedNames = computed(() => {
  const nameMap = new Map(staffs.value.map(staff => [Number(staff.id), staff.staffName || `#${staff.id}`]))
  return [...originalIds.value]
    .filter(id => !selectedIds.value.has(id))
    .map(id => nameMap.get(id) || `员工 #${id}`)
})

function statusLabel(status) {
  const hit = statusOptions.value.find(item => Number(item.value) === Number(status))
  return hit ? hit.label : (STATUS_FALLBACK[Number(status)] || '—')
}
function statusTagType(status) {
  if (Number(status) === STAFF_STATUS.UNENABLED) return 'info'
  if (Number(status) === STAFF_STATUS.PROBATION) return 'warning'
  if (Number(status) === STAFF_STATUS.ACTIVE) return 'success'
  if (Number(status) === STAFF_STATUS.RESIGNED) return 'info'
  return 'danger'
}
function isSelected(row) {
  return selectedIds.value.has(Number(row.id))
}
function canSelect(row) {
  return isEmployedStaffStatus(row.status) || isSelected(row)
}
function setSelected(next) {
  selectedIds.value = next
}
function toggleRow(row, checked) {
  const next = new Set(selectedIds.value)
  const id = Number(row.id)
  if (checked) next.add(id)
  else next.delete(id)
  setSelected(next)
}
function toggleAllFiltered(checked) {
  const next = new Set(selectedIds.value)
  selectableFiltered.value.forEach(row => {
    const id = Number(row.id)
    if (checked) next.add(id)
    else next.delete(id)
  })
  setSelected(next)
}
function selectFiltered() {
  toggleAllFiltered(true)
}
function clearFiltered() {
  toggleAllFiltered(false)
}
function applyFilters() {
  Object.assign(appliedFilters, {
    keyword: filterForm.keyword,
    deptId: filterForm.deptId,
    status: filterForm.status,
    grantState: filterForm.grantState
  })
  currentPage.value = 1
}
function resetFilterState() {
  Object.assign(filterForm, { ...DEFAULT_FILTERS })
  Object.assign(appliedFilters, { ...DEFAULT_FILTERS })
  currentPage.value = 1
  pageSize.value = 10
  showAll.value = false
}
function resetFilters() {
  resetFilterState()
}
function toggleShowAll() {
  showAll.value = !showAll.value
  if (!showAll.value) currentPage.value = 1
}

watch([filteredStaff, pageSize], () => {
  currentPage.value = 1
})

async function loadData() {
  if (!props.role?.id) return
  loading.value = true
  staffs.value = []
  selectedIds.value = new Set()
  originalIds.value = new Set()
  try {
    const response = await getRoleStaffAuth(props.role.id)
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '加载角色人员授权失败')
    const data = payload.data || {}
    info.roleId = data.roleId ?? props.role.id
    info.roleCode = data.roleCode || props.role.roleCode || ''
    info.roleName = data.roleName || props.role.roleName || ''
    info.authScope = data.authScope ?? props.role.authScope ?? null
    staffs.value = Array.isArray(data.staffs) ? data.staffs : []
    const granted = Array.isArray(data.grantedStaffIds)
      ? data.grantedStaffIds
      : staffs.value.filter(staff => staff.granted).map(staff => staff.id)
    const normalized = granted.map(Number).filter(Number.isFinite)
    originalIds.value = new Set(normalized)
    selectedIds.value = new Set(normalized)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载角色人员授权失败')
  } finally {
    loading.value = false
  }
}

watch(() => props.modelValue, visible => {
  if (!visible) return
  info.roleId = props.role?.id ?? null
  info.roleCode = props.role?.roleCode || ''
  info.roleName = props.role?.roleName || ''
  info.authScope = props.role?.authScope ?? null
  resetFilterState()
  loadData()
})

async function save() {
  if (!props.role?.id || saving.value) return
  const added = addedCount.value
  const removed = removedCount.value
  if (!added && !removed) {
    ElMessage.info('人员授权没有变化')
    return
  }
  const roleName = info.roleName || props.role.roleName || '当前角色'
  try {
    if (info.roleCode === 'ADMIN') {
      await ElMessageBox.confirm(
        `正在修改系统管理员角色：本次新增 ${added} 人、解除 ${removed} 人。` +
        '请确认不会解除当前登录管理员自己或系统最后一个管理员。确认保存吗？',
        '系统管理员授权确认',
        { type: 'warning', confirmButtonText: '确认保存', cancelButtonText: '取消' }
      )
    } else if (removed > 0) {
      const preview = removedNames.value.slice(0, 8).join('、') + (removedNames.value.length > 8 ? ' 等' : '')
      await ElMessageBox.confirm(
        `本次新增 ${added} 人，解除 ${removed} 人的「${roleName}」角色${preview ? '（' + preview + '）' : ''}。确认保存吗？`,
        '解除授权确认',
        { type: 'warning', confirmButtonText: '确认保存', cancelButtonText: '取消' }
      )
    } else {
      await ElMessageBox.confirm(
        `本次将为 ${added} 名员工授予「${roleName}」角色。确认保存吗？`,
        '授权确认',
        { type: 'info', confirmButtonText: '确认保存', cancelButtonText: '取消' }
      )
    }
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
    return
  }

  saving.value = true
  try {
    const response = await saveRoleStaffAuth(props.role.id, [...selectedIds.value])
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '保存人员授权失败')
    ElMessage.success(`人员授权已保存，本次变更 ${payload?.data ?? (added + removed)} 条`)
    emit('update:modelValue', false)
    emit('saved')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存人员授权失败')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.role-staff-body { min-height: 520px; }
.role-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 12px;
  padding: 12px 14px;
  border: 1px solid #e4e7ed;
  border-radius: 10px;
  background: #f8fafc;
}
.role-title { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; color: #1f2937; }
.role-title strong { font-size: 15px; }
.role-stats { display: flex; align-items: center; gap: 18px; color: #64748b; font-size: 13px; white-space: nowrap; }
.role-stats strong { color: #1f2937; font-size: 15px; }
.role-stats .stat-added { color: #16a34a; }
.role-stats .stat-removed { color: #dc2626; }
.filter-bar {
  display: grid;
  grid-template-columns: minmax(220px, 1.4fr) repeat(3, minmax(145px, 1fr)) auto auto;
  gap: 10px;
  align-items: center;
  margin-bottom: 10px;
}
.list-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 8px; }
.list-tip { color: #64748b; font-size: 12px; }
.list-tip strong { color: #1f2937; }
.list-actions { display: flex; align-items: center; gap: 4px; flex-wrap: wrap; }
.staff-table { width: 100%; }
.role-tags { display: flex; align-items: center; gap: 4px; flex-wrap: wrap; }
.staff-pager { margin-top: 12px; justify-content: flex-end; }
.dialog-footer { display: flex; align-items: center; justify-content: flex-end; gap: 8px; }
.footer-tip { margin-right: auto; color: #94a3b8; font-size: 12px; text-align: left; }
@media (max-width: 900px) {
  .filter-bar { grid-template-columns: 1fr 1fr; }
  .footer-tip { display: none; }
}
</style>
