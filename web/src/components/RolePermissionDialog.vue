<template>
  <el-dialog
    :model-value="modelValue"
    :title="role ? '页面与动作授权 · ' + role.roleName : '页面与动作授权'"
    width="920px"
    destroy-on-close
    @update:model-value="emit('update:modelValue', $event)"
  >
    <p class="form-hint">勾选页面以及允许执行的动作；保存后后端接口会按这些权限实时校验。</p>
    <div class="permission-toolbar">
      <span>已授权 {{ grantedPageCount }} / {{ pages.length }} 个页面</span>
      <div>
        <el-button size="small" @click="selectAll">全部选择</el-button>
        <el-button size="small" @click="clearAll">清空</el-button>
      </div>
    </div>
    <div class="permission-grid">
      <article v-for="page in pages" :key="page.id" class="permission-item">
        <div class="permission-head">
          <el-checkbox :model-value="pageChecked(page.id)" @change="togglePage(page.id, $event)">可访问</el-checkbox>
          <div class="permission-title">
            <span class="permission-name">{{ page.pageName }}</span>
            <small>{{ page.moduleCode || '系统' }} · {{ page.routePath }}</small>
          </div>
        </div>
        <el-checkbox-group :model-value="actionsOf(page.id)" class="action-grid" @change="setActions(page.id, $event)">
          <el-checkbox v-for="action in ACTIONS" :key="action.value" :value="action.value">{{ action.label }}</el-checkbox>
        </el-checkbox-group>
      </article>
    </div>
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
import { createOne, deleteOne } from '../api/crud'
import { PERMISSION_ACTION } from '../constants/business'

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

const grantedPageCount = computed(() => props.pages.filter(page => actionsOf(page.id).length).length)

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
  const next = {}
  for (const item of currentPermissions()) {
    const pageId = Number(item.pageId)
    next[pageId] = [...new Set([...(next[pageId] || []), item.actionCode])]
  }
  selected.value = next
})

function selectAll() {
  const next = {}
  props.pages.forEach(page => { next[page.id] = ACTIONS.map(item => item.value) })
  selected.value = next
}

function clearAll() {
  selected.value = {}
}

async function save() {
  if (!props.role) return
  saving.value = true
  try {
    const current = currentPermissions()
    const currentKeys = new Set(current.map(item => `${item.pageId}:${item.actionCode}`))
    const desiredKeys = new Set()
    Object.entries(selected.value).forEach(([pageId, actions]) => {
      actions.forEach(action => desiredKeys.add(`${pageId}:${action}`))
    })
    const removals = current.filter(item => !desiredKeys.has(`${item.pageId}:${item.actionCode}`))
    const additions = []
    Object.entries(selected.value).forEach(([pageId, actions]) => {
      actions.forEach(action => {
        if (!currentKeys.has(`${pageId}:${action}`)) additions.push({ pageId: Number(pageId), action })
      })
    })
    await Promise.all(removals.map(item => deleteOne('/ct/permissions', item.id)))
    await Promise.all(additions.map(item => createOne('/ct/permissions', {
      subjectType: 1,
      subjectId: props.role.id,
      pageId: item.pageId,
      actionCode: item.action,
      operState: 1,
      grantSource: 1,
      remark: '角色页面动作授权'
    })))
    ElMessage.success('角色权限已保存，员工重新登录后生效')
    emit('update:modelValue', false)
    emit('saved')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '保存角色权限失败')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.permission-toolbar { display:flex; align-items:center; justify-content:space-between; gap:12px; margin-bottom:13px; color:#667085; font-size:12px; }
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
