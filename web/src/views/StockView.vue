<template>
  <section class="stock-page">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">仓库管理 / 库存管理</p>
        <h1 class="page-title">库存管理</h1>
        <p class="page-desc">查看各仓库材料和成品库存。新增库存时先选择仓库，再通过弹框选择物料或成品，系统自动带出编码、名称、规格、单位等信息，只需填写库存数量。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button v-if="canAdd" type="primary" @click="openCreate">新增库存</el-button>
      </div>
    </div>

    <section class="content-panel stock-filter-panel">
      <el-input v-model="query.keyword" clearable placeholder="物品编码 / 名称 / 规格" style="width:230px" @keyup.enter="search" @clear="search" />
      <el-select v-model="query.warehouseId" clearable filterable placeholder="全部仓库" style="width:190px" @change="search">
        <el-option v-for="item in warehouseOptions" :key="item.id" :label="warehouseLabel(item)" :value="item.id" />
      </el-select>
      <el-select v-model="query.itemType" clearable placeholder="物品类型" style="width:130px" @change="search">
        <el-option label="材料" :value="1" />
        <el-option label="成品" :value="2" />
      </el-select>
      <el-select v-model="query.status" clearable placeholder="库存状态" style="width:130px" @change="search">
        <el-option label="正常" :value="1" />
        <el-option label="冻结" :value="0" />
      </el-select>
      <el-button type="primary" plain @click="search">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
      <div class="stock-filter-actions"><span class="record-count">共 {{ total }} 条</span></div>
    </section>

    <section class="content-panel stock-table-panel">
      <el-table v-loading="loading" :data="rows" row-key="id" border stripe :empty-text="emptyText">
        <el-table-column label="仓库" min-width="140" show-overflow-tooltip fixed="left">
          <template #default="{ row }">{{ warehouseName(row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column label="物品类型" width="88" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="Number(row.itemType) === 2 ? 'success' : 'info'" effect="light">{{ itemTypeText(row.itemType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="itemCode" label="物品编码" min-width="125" show-overflow-tooltip />
        <el-table-column prop="itemName" label="物品名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="spec" label="规格" min-width="130" show-overflow-tooltip>
          <template #default="{ row }">{{ row.spec || '—' }}</template>
        </el-table-column>
        <el-table-column prop="color" label="颜色" width="90" show-overflow-tooltip>
          <template #default="{ row }">{{ row.color || '—' }}</template>
        </el-table-column>
        <el-table-column prop="size" label="尺码" width="85" show-overflow-tooltip>
          <template #default="{ row }">{{ row.size || '—' }}</template>
        </el-table-column>
        <el-table-column prop="unit" label="单位" width="70" align="center">
          <template #default="{ row }">{{ row.unit || '—' }}</template>
        </el-table-column>
        <el-table-column prop="qtyOnHand" label="现存数量" width="100" align="right">
          <template #default="{ row }">{{ formatNumber(row.qtyOnHand) }}</template>
        </el-table-column>
        <el-table-column prop="lockedQty" label="占用数量" width="100" align="right">
          <template #default="{ row }">{{ formatNumber(row.lockedQty) }}</template>
        </el-table-column>
        <el-table-column label="可用数量" width="100" align="right">
          <template #default="{ row }">
            <span :class="{ 'stock-zero': availableQty(row) <= 0 }">{{ formatNumber(availableQty(row)) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="avgPrice" label="结存均价" width="105" align="right">
          <template #default="{ row }">{{ formatMoney(row.avgPrice) }}</template>
        </el-table-column>
        <el-table-column prop="safetyQty" label="安全库存" width="100" align="right">
          <template #default="{ row }">{{ formatNumber(row.safetyQty) }}</template>
        </el-table-column>
        <el-table-column label="库存状态" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="stockStatusTag(row)" effect="light">{{ stockStatusText(row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">{{ row.remark || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="130" align="center">
          <template #default="{ row }">
            <el-button v-if="canEdit" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="canDelete" link type="danger" @click="removeRow(row)">删除</el-button>
            <span v-if="!canEdit && !canDelete" class="muted-text">—</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination v-model:current-page="current" v-model:page-size="size" class="pager" background
        layout="total, sizes, prev, pager, next, jumper" :page-sizes="[10, 20, 50, 100]" :total="total"
        @current-change="load" @size-change="search" />
    </section>

    <!-- 新增 / 编辑库存 -->
    <el-dialog v-model="formVisible" :title="editingId ? '编辑库存' : '新增库存'" width="760px" destroy-on-close :close-on-click-modal="false">
      <el-form label-width="96px" class="stock-form">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="仓库" required>
              <el-select v-model="form.warehouseId" filterable :disabled="!!editingId" placeholder="请选择仓库" style="width:100%" @change="form.warehouseId = $event">
                <el-option v-for="item in warehouseOptions" :key="item.id" :label="warehouseLabel(item)" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="物品类型" required>
              <el-radio-group v-model="form.itemType" :disabled="!!editingId" @change="handleItemTypeChange">
                <el-radio-button :value="1">材料</el-radio-button>
                <el-radio-button :value="2">成品</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="选择物品" required>
          <div class="item-select-box">
            <el-button type="primary" plain :disabled="!!editingId" @click="openItemPicker">
              {{ form.itemId ? '重新选择物品' : (form.itemType === 2 ? '弹框选择成品' : '弹框选择物料') }}
            </el-button>
            <span v-if="!form.itemId" class="muted-text">点击按钮从物料 / 成品资料中选择，不要手工填写编码</span>
          </div>
        </el-form-item>

        <div v-if="form.itemId" class="selected-item-card">
          <div class="selected-item-head">
            <span class="selected-item-name">{{ form.itemName }}</span>
            <el-tag size="small" :type="form.itemType === 2 ? 'success' : 'info'" effect="light">{{ itemTypeText(form.itemType) }}</el-tag>
          </div>
          <div class="selected-item-grid">
            <div><span class="field-label">物品编码</span><span>{{ form.itemCode || '—' }}</span></div>
            <div><span class="field-label">规格</span><span>{{ form.spec || '—' }}</span></div>
            <div><span class="field-label">单位</span><span>{{ form.unit || '—' }}</span></div>
            <div><span class="field-label">参考价</span><span>{{ formatMoney(selectedReferencePrice) }}</span></div>
          </div>
        </div>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="颜色">
              <el-input v-model="form.color" :disabled="!!editingId || form.itemType === 1" maxlength="30" :placeholder="form.itemType === 1 ? '物料资料中的颜色' : '选填，成品颜色'" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="尺码">
              <el-input v-model="form.size" :disabled="!!editingId || form.itemType === 1" maxlength="30" :placeholder="form.itemType === 1 ? '物料不区分尺码' : '选填，如 S / M / L'" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="现存数量" required>
              <el-input-number v-model="form.qtyOnHand" :min="0" :precision="2" :step="1" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="占用数量">
              <el-input-number v-model="form.lockedQty" :min="0" :max="Math.max(0, Number(form.qtyOnHand) || 0)" :precision="2" :step="1" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="可用数量">
              <div class="readonly-number" :class="{ 'stock-zero': formAvailable <= 0 }">{{ formatNumber(formAvailable) }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="安全库存">
              <el-input-number v-model="form.safetyQty" :min="0" :precision="2" :step="1" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="结存均价">
              <el-input-number v-model="form.avgPrice" :min="0" :precision="2" :step="1" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="库存状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">正常</el-radio>
                <el-radio :value="0">冻结</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="300" show-word-limit placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">{{ editingId ? '保存修改' : '确认新增' }}</el-button>
      </template>
    </el-dialog>

    <!-- 物品选单弹框：统一带查询、重置、匹配总数、显示全部数据 / 分页 -->
    <LookupPickerDialog
      v-model="itemPickerVisible"
      :title="form.itemType === 2 ? '选择成品' : '选择物料'"
      :rows="allItemOptions"
      :columns="itemPickerColumns"
      :filters="itemPickerFilters"
      row-key="rowKey"
      :selected-key="form.itemId ? form.itemType + '-' + form.itemId : null"
      @confirm="handlePickItem"
    />
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import LookupPickerDialog from '../components/LookupPickerDialog.vue'
import { getPage, createOne, updateOne, deleteOne } from '../api/crud'
import http from '../api/http'
import { loadLookupData } from '../api/lookups'
import { hasPermission } from '../utils/auth'
import { PERMISSION_ACTION } from '../constants/business'

const resource = '/warehouse?tab=stocks'
const api = '/st/stocks'
const canAdd = computed(() => hasPermission(resource, PERMISSION_ACTION.ADD))
const canEdit = computed(() => hasPermission(resource, PERMISSION_ACTION.EDIT))
const canDelete = computed(() => hasPermission(resource, PERMISSION_ACTION.DELETE))

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const current = ref(1)
const size = ref(20)
const query = reactive({ keyword: '', warehouseId: null, itemType: null, status: null })
const warehouseOptions = ref([])
const warehouseMap = computed(() => {
  const map = {}
  warehouseOptions.value.forEach(item => { map[String(item.id)] = warehouseLabel(item) })
  return map
})

const emptyText = computed(() => (String(query.keyword || '').trim() || query.warehouseId != null || query.itemType != null || query.status != null)
  ? '没有符合条件的库存记录，可调整筛选条件或点击「重置」'
  : '暂无库存记录，可点击右上角“新增库存”选择物料或成品录入')

const formVisible = ref(false)
const editingId = ref(null)
const form = reactive({
  warehouseId: null, itemType: 1, itemId: null, itemCode: '', itemName: '', spec: '', color: '', size: '', unit: '',
  qtyOnHand: 0, lockedQty: 0, avgPrice: 0, safetyQty: 0, status: 1, remark: ''
})
const selectedReferencePrice = ref(0)
const formAvailable = computed(() => (Number(form.qtyOnHand) || 0) - (Number(form.lockedQty) || 0))

const itemPickerVisible = ref(false)
const itemPickerLoading = ref(false)
const allItemOptions = ref([])
const itemPickerColumns = [
  { prop: 'itemTypeText', label: '物品类型', width: 90 },
  { prop: 'itemCode', label: '物品编码', width: 130 },
  { prop: 'itemName', label: '物品名称', minWidth: 170 },
  { prop: 'spec', label: '规格', minWidth: 140 },
  { prop: 'color', label: '颜色', width: 90 },
  { prop: 'size', label: '尺码', width: 80 },
  { prop: 'unit', label: '单位', width: 70 },
  { prop: 'price', label: '参考价', width: 100, render: row => formatMoney(row.price) }
]
const itemPickerFilters = [
  { prop: 'itemType', label: '物品类型', type: 'select', placeholder: '全部物品类型', options: [{ label: '材料', value: 1 }, { label: '成品', value: 2 }] },
  { prop: 'keyword', label: '物品', placeholder: '编码 / 名称 / 规格模糊查询', accessor: row => [row.itemCode, row.itemName, row.spec].join(' ') }
]

function warehouseLabel(item) {
  return [item.whCode, item.whName].filter(Boolean).join(' · ') || item.whName || item.whCode || ('仓库' + item.id)
}
function warehouseName(id) {
  return warehouseMap.value[String(id)] || (id ? '仓库' + id : '—')
}
function itemTypeText(value) {
  return Number(value) === 2 ? '成品' : Number(value) === 1 ? '材料' : '—'
}
function formatNumber(value) {
  const number = Number(value)
  return Number.isFinite(number) ? number.toLocaleString('zh-CN', { maximumFractionDigits: 2 }) : '0'
}
function formatMoney(value) {
  const number = Number(value)
  return Number.isFinite(number) ? '¥' + number.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) : '¥0.00'
}
function availableQty(row) {
  return (Number(row.qtyOnHand) || 0) - (Number(row.lockedQty) || 0)
}
function stockStatusText(row) {
  if (Number(row.status) === 0) return '冻结'
  const safety = Number(row.safetyQty) || 0
  if (safety > 0 && availableQty(row) <= safety) return '低库存'
  return '正常'
}
function stockStatusTag(row) {
  const text = stockStatusText(row)
  return text === '冻结' ? 'danger' : text === '低库存' ? 'warning' : 'success'
}

async function load() {
  loading.value = true
  try {
    const response = await getPage(api, {
      current: current.value,
      size: size.value,
      keyword: query.keyword?.trim() || undefined,
      warehouseId: query.warehouseId ?? undefined,
      itemType: query.itemType ?? undefined,
      status: query.status ?? undefined
    })
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '库存查询失败')
    rows.value = payload?.data?.records || []
    total.value = payload?.data?.total || 0
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '库存查询失败')
  } finally {
    loading.value = false
  }
}
function search() { current.value = 1; load() }
function resetSearch() {
  Object.assign(query, { keyword: '', warehouseId: null, itemType: null, status: null })
  search()
}

function resetForm() {
  Object.assign(form, {
    warehouseId: null, itemType: 1, itemId: null, itemCode: '', itemName: '', spec: '', color: '', size: '', unit: '',
    qtyOnHand: 0, lockedQty: 0, avgPrice: 0, safetyQty: 0, status: 1, remark: ''
  })
  selectedReferencePrice.value = 0
}
function openCreate() {
  editingId.value = null
  resetForm()
  formVisible.value = true
}
function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    warehouseId: row.warehouseId, itemType: Number(row.itemType) || 1, itemId: row.itemId, itemCode: row.itemCode || '',
    itemName: row.itemName || '', spec: row.spec || '', color: row.color || '', size: row.size || '', unit: row.unit || '',
    qtyOnHand: Number(row.qtyOnHand) || 0, lockedQty: Number(row.lockedQty) || 0, avgPrice: Number(row.avgPrice) || 0,
    safetyQty: Number(row.safetyQty) || 0, status: Number(row.status) === 0 ? 0 : 1, remark: row.remark || ''
  })
  selectedReferencePrice.value = Number(row.avgPrice) || 0
  formVisible.value = true
}
function handleItemTypeChange() {
  if (editingId.value) return
  Object.assign(form, { itemId: null, itemCode: '', itemName: '', spec: '', color: '', size: '', unit: '', avgPrice: 0, safetyQty: 0 })
  selectedReferencePrice.value = 0
}
async function loadItemOptions() {
  itemPickerLoading.value = true
  try {
    const [materialResponse, styleResponse] = await Promise.all([
      http.get(api + '/item-options', { params: { itemType: 1 } }),
      http.get(api + '/item-options', { params: { itemType: 2 } })
    ])
    if (materialResponse.data?.code !== 0) throw new Error(materialResponse.data?.message || '物料列表加载失败')
    if (styleResponse.data?.code !== 0) throw new Error(styleResponse.data?.message || '成品列表加载失败')
    const materials = (materialResponse.data?.data || []).map(item => ({
      ...item, itemType: 1, itemTypeText: '材料', color: item.color || '', size: '', rowKey: '1-' + item.itemId
    }))
    const styles = (styleResponse.data?.data || []).map(item => ({
      ...item, itemType: 2, itemTypeText: '成品', color: '', size: '', rowKey: '2-' + item.itemId
    }))
    allItemOptions.value = [...materials, ...styles]
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '物品选单加载失败')
    allItemOptions.value = []
  } finally {
    itemPickerLoading.value = false
  }
}
async function openItemPicker() {
  if (editingId.value) return
  itemPickerVisible.value = true
  await loadItemOptions()
}
function handlePickItem(item) {
  if (!item) return
  Object.assign(form, {
    itemType: Number(item.itemType),
    itemId: item.itemId,
    itemCode: item.itemCode || '',
    itemName: item.itemName || '',
    spec: item.spec || '',
    color: item.color || '',
    size: item.size || '',
    unit: item.unit || '',
    avgPrice: 0,
    safetyQty: Number(item.safetyQty) || 0
  })
  selectedReferencePrice.value = Number(item.price) || 0
}

function validateForm() {
  if (!form.warehouseId) return '请选择仓库'
  if (!form.itemId || !form.itemCode || !form.itemName) return '请通过弹框选择物品'
  const qty = Number(form.qtyOnHand) || 0
  const locked = Number(form.lockedQty) || 0
  if (qty < 0) return '现存数量不能小于 0'
  if (locked < 0) return '占用数量不能小于 0'
  if (locked > qty) return '占用数量不能大于现存数量'
  if ((Number(form.avgPrice) || 0) < 0) return '结存均价不能小于 0'
  if ((Number(form.safetyQty) || 0) < 0) return '安全库存不能小于 0'
  return ''
}
async function submitForm() {
  const message = validateForm()
  if (message) { ElMessage.warning(message); return }
  saving.value = true
  try {
    const payload = {
      warehouseId: form.warehouseId,
      itemType: Number(form.itemType),
      itemId: form.itemId,
      itemCode: form.itemCode,
      itemName: form.itemName,
      spec: form.spec || '',
      color: form.color || '',
      size: form.size || '',
      unit: form.unit || '',
      qtyOnHand: Number(form.qtyOnHand) || 0,
      lockedQty: Number(form.lockedQty) || 0,
      avgPrice: Number(form.avgPrice) || 0,
      safetyQty: Number(form.safetyQty) || 0,
      status: Number(form.status),
      remark: form.remark?.trim() || ''
    }
    const response = editingId.value
      ? await updateOne(api, editingId.value, payload)
      : await createOne(api, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || (editingId.value ? '保存失败' : '新增失败'))
    ElMessage.success(editingId.value ? '库存已更新' : '库存已新增')
    formVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally {
    saving.value = false
  }
}
async function removeRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除「${warehouseName(row.warehouseId)}」中「${row.itemName || row.itemCode}」的库存记录吗？删除后无法恢复。`, '删除库存', { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    const response = await deleteOne(api, row.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '删除失败')
    ElMessage.success('库存已删除')
    if (rows.value.length === 1 && current.value > 1) current.value -= 1
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '删除失败')
  }
}

onMounted(async () => {
  load()
  const warehouses = await loadLookupData('warehouses').catch(() => [])
  warehouseOptions.value = (warehouses || []).filter(item => item.status === undefined || Number(item.status) === 1)
})
</script>

<style scoped>
.stock-page { display: flex; flex-direction: column; gap: 14px; }
.page-heading { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; padding: 4px 2px; }
.order-breadcrumb { margin: 0 0 4px; color: #8b95a7; font-size: 12px; }
.page-title { margin: 0; color: var(--ct-navy, #1f2d3d); font-size: 20px; font-weight: 700; }
.page-desc { margin: 6px 0 0; color: #6b7280; font-size: 13px; line-height: 1.6; }
.page-actions { display: flex; gap: 8px; flex-shrink: 0; }
.stock-filter-panel { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; padding: 14px 16px; margin-bottom: 0; }
.stock-filter-actions { margin-left: auto; }
.stock-table-panel { padding: 16px; margin-bottom: 0; }
.muted-text { color: #9ca3af; font-size: 12px; }
.stock-zero { color: #dc2626; font-weight: 600; }
.item-select-box { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.selected-item-card { margin: 0 0 16px 96px; padding: 12px 14px; border: 1px solid #dbeafe; border-radius: 8px; background: #f8fbff; }
.selected-item-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.selected-item-name { font-weight: 700; color: #1f2d3d; font-size: 14px; }
.selected-item-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 6px 18px; color: #4b5563; font-size: 13px; }
.selected-item-grid > div { display: flex; gap: 8px; min-width: 0; }
.field-label { color: #8b95a7; flex-shrink: 0; }
.readonly-number { height: 32px; line-height: 32px; padding: 0 11px; border-radius: 4px; background: #f3f5f8; color: #303133; font-weight: 600; }
@media (max-width: 900px) {
  .page-heading { flex-direction: column; }
  .selected-item-card { margin-left: 0; }
  .selected-item-grid { grid-template-columns: 1fr; }
}
</style>