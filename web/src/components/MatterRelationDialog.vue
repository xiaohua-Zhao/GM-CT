<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="920px" top="6vh" destroy-on-close append-to-body>
    <el-alert
      title="报账单可直接选择单号关联，报账管理里手工关联的报账单也会同步显示；应收单、应付单从财务流水选择单号关联。保存后立即生效。"
      type="info"
      show-icon
      :closable="false"
      style="margin-bottom: 12px"
    />

    <div class="relation-subtitle">已关联单据（{{ rows.length }} 条）</div>
    <el-table v-loading="loading" :data="rows" border size="small" height="200" empty-text="暂未关联财务单据">
      <el-table-column label="单据类型" width="105">
        <template #default="{ row }">{{ typeLabel(row.targetType) }}</template>
      </el-table-column>
      <el-table-column prop="targetNo" label="单号" width="160" />
      <el-table-column prop="targetName" label="名称/说明" min-width="180" show-overflow-tooltip />
      <el-table-column label="金额" width="110" align="right">
        <template #default="{ row }">{{ money(row.amount) }}</template>
      </el-table-column>
      <el-table-column prop="extra" label="说明" min-width="200" show-overflow-tooltip />
      <el-table-column label="操作" width="76" align="center">
        <template #default="{ $index }">
          <el-button link type="danger" @click="rows.splice($index, 1)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="relation-subtitle" style="margin-top: 16px">添加关联单据</div>
    <div class="relation-toolbar">
      <el-radio-group v-model="optionType" @change="loadOptions">
        <el-radio-button :value="1">报账单</el-radio-button>
        <el-radio-button :value="2">应收单</el-radio-button>
        <el-radio-button :value="3">应付单</el-radio-button>
      </el-radio-group>
      <el-input
        v-model="keyword"
        clearable
        :placeholder="optionType === 1 ? '按报账单号、报销事项、报账人模糊查询' : '按单号、往来对象、款项说明模糊查询'"
        style="width: 360px"
        @keyup.enter="loadOptions"
      />
      <el-button type="primary" plain :loading="optionLoading" @click="loadOptions">查询</el-button>
      <el-button :loading="optionLoading" @click="reloadOptions">重置</el-button>
    </div>
    <el-table v-loading="optionLoading" :data="options" border size="small" height="300" empty-text="没有可选单据">
      <el-table-column label="单据类型" width="100">
        <template #default="{ row }">{{ typeLabel(row.targetType) }}</template>
      </el-table-column>
      <el-table-column prop="targetNo" label="单号" width="165" />
      <el-table-column prop="targetName" label="名称/说明" min-width="190" show-overflow-tooltip />
      <el-table-column prop="extra" label="详情" min-width="230" show-overflow-tooltip />
      <el-table-column label="操作" width="88" align="center">
        <template #default="{ row }">
          <el-button v-if="!isLinked(row)" link type="primary" @click="addOption(row)">关联</el-button>
          <el-tag v-else type="success" size="small">已关联</el-tag>
        </template>
      </el-table-column>
    </el-table>

    <template #footer>
      <span class="relation-count">已选择 {{ rows.length }} 张单据</span>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存关联</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const emit = defineEmits(['saved'])
const visible = ref(false)
const loading = ref(false)
const saving = ref(false)
const optionLoading = ref(false)
const matter = ref(null)
const rows = ref([])
const options = ref([])
const optionType = ref(1)
const keyword = ref('')
const dialogTitle = computed(() => `关联财务单据 · ${matter.value?.miscNo || ''}`)

function typeLabel(type) {
  if (Number(type) === 1) return '报账单'
  if (Number(type) === 2) return '应收单'
  if (Number(type) === 3) return '应付单'
  return '财务单据'
}
function money(value) {
  return Number(value || 0).toFixed(2)
}
function relatedKey(row) {
  return `${Number(row.targetType)}:${Number(row.targetId ?? row.id)}`
}
function isLinked(option) {
  return rows.value.some(row => relatedKey(row) === relatedKey({ ...option, targetId: option.targetId ?? option.id }))
}

async function open(row) {
  matter.value = row
  rows.value = []
  optionType.value = 1
  keyword.value = ''
  options.value = []
  visible.value = true
  await Promise.all([loadRelations(), loadOptions()])
}

async function loadRelations() {
  if (!matter.value?.id) return
  loading.value = true
  try {
    const response = await http.get(`/ms/orders/${matter.value.id}/relations`)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询关联单据失败')
    rows.value = (response.data?.data || []).map(row => ({ ...row, targetId: row.targetId ?? row.id }))
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询关联单据失败')
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  optionLoading.value = true
  try {
    const response = await http.get('/ms/orders/relation-options', {
      params: { targetType: optionType.value, keyword: keyword.value || undefined }
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询可关联单据失败')
    options.value = (response.data?.data || []).map(row => ({ ...row, targetId: row.targetId ?? row.id }))
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询可关联单据失败')
  } finally {
    optionLoading.value = false
  }
}

async function reloadOptions() {
  keyword.value = ''
  await loadOptions()
}

function addOption(option) {
  const item = { ...option, targetId: option.targetId ?? option.id }
  if (isLinked(item)) return
  rows.value.push(item)
}

async function save() {
  if (!matter.value?.id || saving.value) return
  saving.value = true
  try {
    const payload = rows.value.map(row => ({ targetType: Number(row.targetType), targetId: Number(row.targetId) }))
    const response = await http.put(`/ms/orders/${matter.value.id}/relations`, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存关联单据失败')
    ElMessage.success('关联单据已保存')
    visible.value = false
    emit('saved')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存关联单据失败')
  } finally {
    saving.value = false
  }
}

defineExpose({ open })
</script>

<style scoped>
.relation-subtitle { margin-bottom: 8px; color: #40546d; font-size: 14px; font-weight: 600; }
.relation-toolbar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 10px; }
.relation-count { margin-right: 12px; color: #66788d; font-size: 13px; }
</style>