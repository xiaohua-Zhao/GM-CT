<template>
  <section class="content-panel sys-config-panel">
    <div class="panel-heading">
      <div>
        <h3>公共信息配置</h3>
        <p>维护业务参数定义和固定选项；报账上级审核人通过配置值维护。</p>
      </div>
      <div class="panel-heading-actions">
        <el-button type="primary" @click="openDefineCreate">新增配置</el-button>
      </div>
    </div>

    <div class="table-toolbar">
      <el-input v-model="defineQuery.keyword" class="search-input" clearable placeholder="搜索业务类型或模块名称" @keyup.enter="loadDefines" />
      <el-button type="primary" plain @click="loadDefines">查询</el-button>
    </div>

    <el-table v-loading="loading" :data="defines" border stripe empty-text="暂无配置定义">
      <el-table-column prop="moduleId" label="模块代码" width="150" />
      <el-table-column prop="moduleName" label="模块说明" min-width="130" />
      <el-table-column prop="bizType" label="业务类型" width="190" />
      <el-table-column prop="bizTypeName" label="业务类型说明" min-width="150" />
      <el-table-column label="设置类型" width="115"><template #default="{ row }">{{ setTypeLabel(row.setType) }}</template></el-table-column>
      <el-table-column prop="setDesc" label="设置说明" min-width="200" show-overflow-tooltip />
      <el-table-column label="状态" width="80" align="center"><template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '停用' }}</el-tag></template></el-table-column>
      <el-table-column label="操作" fixed="right" width="220" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="openValues(row)">配置值</el-button>
          <el-button link type="primary" @click="openDefineEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="removeDefine(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="defineVisible" :title="defineId ? '编辑配置定义' : '新增配置定义'" width="620px" destroy-on-close>
      <el-form :model="defineForm" label-width="100px">
        <el-form-item label="模块代码" required><el-input v-model="defineForm.moduleId" /></el-form-item>
        <el-form-item label="模块说明" required><el-input v-model="defineForm.moduleName" /></el-form-item>
        <el-form-item label="业务类型" required><el-input v-model="defineForm.bizType" /></el-form-item>
        <el-form-item label="业务类型说明" required><el-input v-model="defineForm.bizTypeName" /></el-form-item>
        <el-form-item label="设置类型" required><el-select v-model="defineForm.setType" style="width:100%"><el-option v-for="item in setTypeOptions" :key="item.value" :label="item.label" :value="item.value" /></el-select></el-form-item>
        <el-form-item label="设置说明"><el-input v-model="defineForm.setDesc" type="textarea" :rows="2" maxlength="200" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="defineForm.sortNo" :min="0" :max="9999" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="defineForm.status" :active-value="1" :inactive-value="0" active-text="启用" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="defineVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="saveDefine">保存</el-button></template>
    </el-dialog>

    <el-dialog v-model="valuesVisible" :title="'配置值 · ' + (activeDefine?.bizTypeName || '')" width="680px" top="8vh" destroy-on-close>
      <div class="value-dialog-summary">
        <div>
          <span>业务类型</span>
          <strong>{{ activeDefine?.bizTypeName || '—' }}</strong>
        </div>
        <el-tag effect="plain">{{ activeDefine?.bizType || '—' }}</el-tag>
      </div>
      <div class="value-dialog-toolbar">
        <el-input v-model="valueQuery.keyword" class="search-input" clearable placeholder="搜索设置编码或设置值" @keyup.enter="loadValues" />
        <el-button type="primary" plain @click="loadValues">查询</el-button>
        <el-button type="primary" @click="openValueCreate">新增配置值</el-button>
      </div>
      <el-table v-loading="valueLoading" :data="values" class="config-value-table" border stripe empty-text="暂无配置值">
        <el-table-column prop="setCode" label="设置编码" min-width="180" show-overflow-tooltip />
        <el-table-column prop="setValue" label="设置值" min-width="280" show-overflow-tooltip />
        <el-table-column label="操作" width="120" align="center"><template #default="{ row }"><el-button link type="primary" @click="openValueEdit(row)">编辑</el-button><el-button link type="danger" @click="removeValue(row)">删除</el-button></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="valueQuery.current" v-model:page-size="valueQuery.size" class="pager" layout="total, prev, pager, next" :total="valueTotal" @current-change="loadValues" />
      <template #footer><el-button @click="valuesVisible=false">关闭</el-button></template>
    </el-dialog>

    <el-dialog v-model="valueVisible" :title="valueId ? '编辑配置值' : '新增配置值'" width="460px" destroy-on-close>
      <el-form :model="valueForm" label-position="top" class="config-value-form">
        <el-form-item label="业务类型编码"><el-input :model-value="activeDefine?.bizType || ''" disabled /></el-form-item>
        <el-form-item label="设置编码" required><el-input v-model="valueForm.setCode" maxlength="100" /></el-form-item>
        <el-form-item label="设置值" required>
          <el-input v-model="valueForm.setValue" maxlength="200" placeholder="可直接自定义输入设置值" />
        </el-form-item>
      </el-form>
      <div class="value-form-tip">业务类型编码取自主项配置，设置编码和设置值均手工填写。</div>
      <template #footer><el-button @click="valueVisible=false">取消</el-button><el-button type="primary" :loading="saving" @click="saveValue">保存</el-button></template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getSysConfigDefines, createSysConfigDefine, updateSysConfigDefine, deleteSysConfigDefine,
  getSysConfigValues, createSysConfigValue, updateSysConfigValue, deleteSysConfigValue
} from '../api/sysConfig'

const setTypeOptions = [
  { value: 'STAFF', label: '员工/审核人' }, { value: 'TEXT', label: '文本' },
  { value: 'NUMBER', label: '数字' }, { value: 'BOOLEAN', label: '开关' }
]
const loading = ref(false)
const saving = ref(false)
const defines = ref([])
const defineQuery = reactive({ keyword: '' })
const defineVisible = ref(false)
const defineId = ref(null)
const defineForm = reactive({ moduleId: '', moduleName: '', bizType: '', bizTypeName: '', setType: 'STAFF', setDesc: '', status: 1, sortNo: 0 })
const valuesVisible = ref(false)
const activeDefine = ref(null)
const valueLoading = ref(false)
const values = ref([])
const valueTotal = ref(0)
const valueQuery = reactive({ keyword: '', current: 1, size: 10 })
const valueVisible = ref(false)
const valueId = ref(null)
const valueForm = reactive({ defineId: null, setCode: '', setValue: '' })

function setTypeLabel(value) { return setTypeOptions.find(item => item.value === value)?.label || value || '—' }

async function loadDefines() {
  loading.value = true
  try {
    const response = await getSysConfigDefines({ current: 1, size: 200, keyword: defineQuery.keyword || undefined })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '配置定义加载失败')
    defines.value = payload?.data?.records || []
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '配置定义加载失败')
  } finally { loading.value = false }
}

function openDefineCreate() {
  defineId.value = null
  Object.assign(defineForm, { moduleId: '', moduleName: '', bizType: '', bizTypeName: '', setType: 'STAFF', setDesc: '', status: 1, sortNo: 0 })
  defineVisible.value = true
}

function openDefineEdit(row) {
  defineId.value = row.id
  Object.assign(defineForm, { moduleId: row.moduleId || '', moduleName: row.moduleName || '', bizType: row.bizType || '', bizTypeName: row.bizTypeName || '', setType: row.setType || 'STAFF', setDesc: row.setDesc || '', status: row.status ?? 1, sortNo: row.sortNo ?? 0 })
  defineVisible.value = true
}

async function saveDefine() {
  if (!defineForm.moduleId || !defineForm.moduleName || !defineForm.bizType || !defineForm.bizTypeName) return ElMessage.warning('请填写模块和业务类型信息')
  saving.value = true
  try {
    const response = defineId.value ? await updateSysConfigDefine(defineId.value, { ...defineForm }) : await createSysConfigDefine({ ...defineForm })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success('配置定义已保存')
    defineVisible.value = false
    await loadDefines()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally { saving.value = false }
}

async function removeDefine(row) {
  try {
    await ElMessageBox.confirm('确认删除该配置定义吗？', '删除配置定义', { type: 'warning' })
    const response = await deleteSysConfigDefine(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除失败')
    ElMessage.success('配置定义已删除')
    await loadDefines()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除失败')
  }
}

function openValues(row) {
  activeDefine.value = row
  valueQuery.keyword = ''
  valueQuery.current = 1
  valuesVisible.value = true
  loadValues()
}

async function loadValues() {
  if (!activeDefine.value) return
  valueLoading.value = true
  try {
    const response = await getSysConfigValues({ defineId: activeDefine.value.id, current: valueQuery.current, size: valueQuery.size, keyword: valueQuery.keyword || undefined })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '配置值加载失败')
    values.value = payload?.data?.records || []
    valueTotal.value = payload?.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '配置值加载失败')
  } finally { valueLoading.value = false }
}

function openValueCreate() {
  valueId.value = null
  Object.assign(valueForm, { defineId: activeDefine.value.id, setCode: '', setValue: '' })
  valueVisible.value = true
}

function openValueEdit(row) {
  valueId.value = row.id
  Object.assign(valueForm, { defineId: row.defineId, setCode: row.setCode || '', setValue: row.setValue || '' })
  valueVisible.value = true
}

async function saveValue() {
  if (!valueForm.setCode?.trim()) return ElMessage.warning('请输入设置编码')
  if (!valueForm.setValue?.trim()) return ElMessage.warning('请输入设置值')
  saving.value = true
  try {
    const response = valueId.value ? await updateSysConfigValue(valueId.value, { ...valueForm }) : await createSysConfigValue({ ...valueForm })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success('配置值已保存')
    valueVisible.value = false
    await loadValues()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally { saving.value = false }
}

async function removeValue(row) {
  try {
    await ElMessageBox.confirm('确认删除该配置值吗？', '删除配置值', { type: 'warning' })
    const response = await deleteSysConfigValue(row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除失败')
    ElMessage.success('配置值已删除')
    await loadValues()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.response?.data?.message || error.message || '删除失败')
  }
}

onMounted(async () => {
  await loadDefines()
})
</script>

<style scoped>
.sys-config-panel .search-input { width: 300px; }

.value-dialog-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
  padding: 11px 14px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  background: linear-gradient(90deg, var(--el-fill-color-lighter), var(--el-fill-color-extra-light));
}

.value-dialog-summary span {
  margin-right: 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.value-dialog-summary strong {
  color: var(--el-text-color-primary);
  font-size: 13px;
}

.value-dialog-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  margin-bottom: 12px;
}

.value-dialog-toolbar .search-input {
  flex: 1;
  width: auto;
  min-width: 180px;
}

.config-value-table {
  width: 100%;
}

.config-value-table :deep(.el-table__header-wrapper th) {
  background: var(--el-fill-color-light);
  color: var(--el-text-color-primary);
  font-weight: 600;
}

.config-value-form .el-form-item {
  margin-bottom: 16px;
}

.config-value-form :deep(.el-form-item__label) {
  padding-bottom: 4px;
  line-height: 20px;
}

.value-form-tip {
  color: var(--el-text-color-placeholder);
  font-size: 12px;
  line-height: 1.6;
}
</style>
