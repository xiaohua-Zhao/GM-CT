<template>
  <section class="style-detail" v-loading="loading">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">基础管理 / 款式管理 / {{ isNew ? '新增款式' : (form.styleCode || '款式详情') }}</p>
        <h1 class="page-title">{{ isNew ? '新增款式' : [form.styleCode, form.styleName].filter(Boolean).join(' ') || '款式详情' }}</h1>
        <p class="page-desc">主档、报价、工序、用料都在这一页维护；工序工价直接决定生产计划与计件工资的取价依据。</p>
      </div>
      <div class="page-actions">
        <el-button @click="goBack">返回列表</el-button>
        <el-button v-if="isNew" type="primary" :loading="savingHeader" @click="createStyleAndOpen">保存并维护</el-button>
        <el-button v-else type="primary" :loading="savingHeader" @click="saveHeader">保存主档</el-button>
      </div>
    </div>

    <!-- 01 主档 -->
    <el-card shadow="never" class="panel detail-section">
      <div class="detail-section-title"><span>01</span><div><strong>款式主档</strong><small>款号由编码规则自动生成，其余字段手工维护</small></div></div>
      <el-form :model="form" label-position="top">
        <div class="detail-grid-3">
          <el-form-item label="款号" required>
            <el-input v-model="form.styleCode" readonly :placeholder="isNew ? '保存时自动生成' : ''" />
          </el-form-item>
          <el-form-item label="款式名称" required><el-input v-model="form.styleName" maxlength="60" /></el-form-item>
          <el-form-item label="客户款号"><el-input v-model="form.custStyleCode" maxlength="60" /></el-form-item>
          <el-form-item label="客户单位">
            <el-select v-model="form.unitId" filterable clearable placeholder="选择客户单位" style="width:100%">
              <el-option v-for="u in units" :key="u.id" :label="[u.unitCode, u.unitName].filter(Boolean).join(' ')" :value="u.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="品类"><el-input v-model="form.category" maxlength="30" placeholder="如 男夹克" /></el-form-item>
          <el-form-item label="季节"><el-input v-model="form.season" maxlength="20" placeholder="如 秋冬" /></el-form-item>
          <el-form-item label="年份"><el-input v-model="form.year" maxlength="10" placeholder="如 2026" /></el-form-item>
          <el-form-item label="适用性别">
            <el-select v-model="form.gender" clearable style="width:100%">
              <el-option label="男" :value="1" /><el-option label="女" :value="2" /><el-option label="男女同款" :value="3" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width:100%">
              <el-option label="启用" :value="1" /><el-option label="停用" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="工艺说明" class="detail-wide">
            <el-input v-model="form.techDesc" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="面料、工艺、尺寸表等关键要求" />
          </el-form-item>
          <el-form-item label="备注" class="detail-wide">
            <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="300" show-word-limit />
          </el-form-item>
        </div>
      </el-form>
    </el-card>

    <!-- 02 报价 -->
    <el-card shadow="never" class="panel detail-section">
      <div class="detail-section-title"><span>02</span><div><strong>报价</strong><small>报价与样衣费为主档字段；工序工价合计用于核对报价是否兜住成本</small></div></div>
      <el-form :model="form" label-position="top">
        <div class="detail-grid-3">
          <el-form-item label="报价单价（元/件）">
            <el-input-number v-model="form.quotePrice" :min="0" :precision="2" :step="0.01" style="width:100%" />
          </el-form-item>
          <el-form-item label="样衣费（元/件）">
            <el-input-number v-model="form.sampleFee" :min="0" :precision="2" :step="0.01" style="width:100%" />
          </el-form-item>
          <el-form-item label="工序工价合计（元/件）">
            <div class="money-readonly">{{ money(processTotal) }}</div>
          </el-form-item>
        </div>
      </el-form>
      <div class="profit-bar">
        <span class="profit-label">报价 - 工序工价</span>
        <span class="profit-value" :class="marginClass">{{ money(processMargin) }}</span>
        <span class="profit-tip" v-if="form.quotePrice">差额占报价 {{ marginRate }}</span>
        <span class="profit-tip" v-else>未填报价，暂不比较</span>
      </div>
      <div class="stage-chips" v-if="stageTotals.length">
        <el-tag v-for="s in stageTotals" :key="s.type" type="info" effect="plain">{{ s.label }} {{ money(s.total) }}</el-tag>
      </div>
    </el-card>

    <!-- 03 工序 -->
    <el-card shadow="never" class="panel detail-section">
      <div class="detail-section-heading">
        <div class="detail-section-title compact"><span>03</span><div><strong>工序</strong><small>按顺序维护，工序类别决定它在裁剪/缝制/剪线/整烫/包装/质检哪道流程出现</small></div></div>
        <div class="section-actions">
          <el-button :disabled="isNew" @click="addProcessRow">+ 添加工序</el-button>
          <el-button type="primary" :disabled="isNew" :loading="savingProcesses" @click="saveProcesses">保存工序</el-button>
        </div>
      </div>
      <el-alert v-if="isNew" type="info" :closable="false" show-icon title="先保存主档拿到款号，再维护工序与用料。" style="margin-bottom:12px" />
      <el-table :data="processRows" border size="small" :empty-text="isNew ? '保存主档后可维护' : '暂无工序，点击右上角添加工序'">
        <el-table-column label="#" type="index" width="48" />
        <el-table-column label="工序" min-width="180">
          <template #default="{ row }">
            <el-select v-model="row.processId" filterable placeholder="选择工序" :disabled="isNew" style="width:100%" @change="onProcessPick(row)">
              <el-option v-for="p in processes" :key="p.id" :label="[p.processCode, p.processName].filter(Boolean).join(' ')" :value="p.id" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="类别" min-width="100">
          <template #default="{ row }"><el-tag type="info" effect="plain">{{ stageLabel(row.processType) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="顺序" min-width="90">
          <template #default="{ row }"><el-input-number v-model="row.seqNo" :min="1" :precision="0" controls-position="right" :disabled="isNew" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="标准工时(分)" min-width="130">
          <template #default="{ row }"><el-input-number v-model="row.stdMinute" :min="0" :precision="2" controls-position="right" :disabled="isNew" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="计件单价(元)" min-width="140">
          <template #default="{ row }"><el-input-number v-model="row.piecePrice" :min="0" :precision="4" controls-position="right" :disabled="isNew" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="难度系数" min-width="120">
          <template #default="{ row }"><el-input-number v-model="row.difficultyRate" :min="0" :precision="2" :step="0.01" controls-position="right" :disabled="isNew" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="可外协" min-width="85" align="center">
          <template #default="{ row }"><el-switch v-model="row.isOutsource" :active-value="1" :inactive-value="0" :disabled="isNew" /></template>
        </el-table-column>
        <el-table-column label="操作" min-width="80" align="center">
          <template #default="{ $index }"><el-button link type="danger" :disabled="isNew" @click="removeProcessRow($index)">删除</el-button></template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 04 用料 -->
    <el-card shadow="never" class="panel detail-section">
      <div class="detail-section-heading">
        <div class="detail-section-title compact"><span>04</span><div><strong>所需物料</strong><small>单耗 × 损耗率用于生产计划领料，主辅料区分决定领料单行类型</small></div></div>
        <div class="section-actions">
          <el-button :disabled="isNew" @click="openMaterialPicker">+ 添加物料</el-button>
          <el-button type="primary" :disabled="isNew" :loading="savingMaterials" @click="saveMaterials">保存用料</el-button>
        </div>
      </div>
      <el-table :data="materialRows" border size="small" :empty-text="isNew ? '保存主档后可维护' : '暂无用料，点击右上角添加物料'">
        <el-table-column label="#" type="index" width="48" />
        <el-table-column label="主辅料" width="105">
          <template #default="{ row }">
            <el-select v-model="row.isMain" :disabled="isNew" style="width:100%">
              <el-option label="主料" :value="1" /><el-option label="辅料" :value="0" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="物料" min-width="220">
          <template #default="{ row }">
            <el-input :model-value="[row.materialCode, row.materialName].filter(Boolean).join(' ')" readonly placeholder="点右侧重新选择">
              <template #append><el-button :disabled="isNew" @click="reopenMaterialForRow(row)">选择</el-button></template>
            </el-input>
          </template>
        </el-table-column>
        <el-table-column label="部位" width="110">
          <template #default="{ row }"><el-input v-model="row.part" :disabled="isNew" placeholder="整件" /></template>
        </el-table-column>
        <el-table-column label="单位" width="80">
          <template #default="{ row }"><el-input v-model="row.unit" :disabled="isNew" /></template>
        </el-table-column>
        <el-table-column label="单耗" width="120">
          <template #default="{ row }"><el-input-number v-model="row.unitConsume" :min="0" :precision="4" controls-position="right" :disabled="isNew" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="损耗率" width="115">
          <template #default="{ row }"><el-input-number v-model="row.lossRate" :min="0" :precision="2" :step="0.01" controls-position="right" :disabled="isNew" style="width:100%" /></template>
        </el-table-column>
        <el-table-column label="备注" min-width="130">
          <template #default="{ row }"><el-input v-model="row.remark" :disabled="isNew" /></template>
        </el-table-column>
        <el-table-column label="操作" width="70" align="center">
          <template #default="{ $index }"><el-button link type="danger" :disabled="isNew" @click="removeMaterialRow($index)">删除</el-button></template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 物料选择弹框：从物料主数据里勾选，支持多选批量生成用料行 -->
    <el-dialog v-model="pickerVisible" :title="pickerSingle ? '选择物料' : '批量选择物料'" width="900px" append-to-body destroy-on-close>
      <div class="picker-toolbar">
        <el-input v-model="pickerKeyword" clearable placeholder="按物料编码或名称搜索" style="width:280px" />
        <span class="picker-tip">{{ pickerSingle ? '点一行即可替换当前物料' : '勾选多行后一次加入用料表' }}</span>
      </div>
      <el-table ref="pickerTable" :data="filteredMaterials" height="380" border
        :highlight-current-row="pickerSingle"
        @current-change="onPickerRowChange"
        @selection-change="onSelectionChange">
        <el-table-column v-if="!pickerSingle" type="selection" width="46" />
        <el-table-column prop="matCode" label="物料编码" width="150" />
        <el-table-column prop="matName" label="物料名称" min-width="180" />
        <el-table-column prop="spec" label="规格" min-width="130" />
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column label="标准价" width="100" align="right">
          <template #default="{ row }">{{ money(row.stdPrice) }}</template>
        </el-table-column>
        <el-table-column label="类别" width="90">
          <template #default="{ row }">{{ materialCategoryLabel(row.category) }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="pickerVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmPicker">{{ pickerSingle ? '确定' : '加入用料表' }}</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createOne, deleteOne, updateOne } from '../api/crud'
import { loadLookupData } from '../api/lookups'
import { createStyle, getStyle, listStyleMaterials, listStyleProcesses, updateStyle } from '../api/styles'

const route = useRoute()
const router = useRouter()

const isNew = computed(() => route.name === 'style-create')
const styleId = computed(() => (isNew.value ? null : Number(route.params.id)))

const loading = ref(false)
const savingHeader = ref(false)
const savingProcesses = ref(false)
const savingMaterials = ref(false)

const units = ref([])
const processes = ref([])
const materials = ref([])

const form = reactive({
  styleCode: '', styleName: '', custStyleCode: '', unitId: null, category: '', season: '', year: '',
  gender: null, techDesc: '', quotePrice: 0, sampleFee: 0, status: 1, remark: ''
})

const processRows = ref([])
const materialRows = ref([])
// 载入时的原始主键集合，保存时据此判断哪些行被删掉。
let originalProcessIds = []
let originalMaterialIds = []

const categoryOptions = [
  { value: 1, label: '裁剪' }, { value: 2, label: '缝制' }, { value: 6, label: '后道' }
]
const materialCategoryOptions = [
  { value: 1, label: '面料' }, { value: 2, label: '辅料' }, { value: 3, label: '包装' }, { value: 4, label: '其他' }
]

function stageLabel(value) {
  return categoryOptions.find(x => x.value === Number(value))?.label || '未分类'
}
function materialCategoryLabel(value) {
  return materialCategoryOptions.find(x => x.value === value)?.label || '—'
}
function money(value) {
  const number = Number(value || 0)
  return '¥' + number.toFixed(2)
}

// 工序工价合计：所有工序计件单价之和，用于和报价对比。
const processTotal = computed(() => processRows.value.reduce((sum, row) => sum + Number(row.piecePrice || 0), 0))
const processMargin = computed(() => Number(form.quotePrice || 0) - processTotal.value)
const marginRate = computed(() => {
  const quote = Number(form.quotePrice || 0)
  return quote > 0 ? (processMargin.value / quote * 100).toFixed(1) + '%' : '—'
})
const marginClass = computed(() => (processMargin.value >= 0 ? 'profit-good' : 'profit-loss'))
// 按工序类别汇总工价，方便判断哪道流程最吃工价。
const stageTotals = computed(() => {
  const map = {}
  processRows.value.forEach(row => {
    const type = row.processType || 0
    map[type] = (map[type] || 0) + Number(row.piecePrice || 0)
  })
  return Object.keys(map)
    .map(type => ({ type: Number(type), label: stageLabel(Number(type)), total: map[type] }))
    .filter(item => item.total > 0)
})

// 载入主档、工序、用料以及工序/物料/单位三张关联表。
async function load() {
  loading.value = true
  try {
    const [processList, materialList, unitList] = await Promise.all([
      loadLookupData('processes').catch(() => []),
      loadLookupData('materials').catch(() => []),
      loadLookupData('units').catch(() => [])
    ])
    processes.value = processList
    materials.value = materialList
    units.value = unitList
    if (isNew.value) return
    const [styleResponse] = await Promise.all([getStyle(styleId.value)])
    const style = styleResponse.data?.data
    if (!style) throw new Error('款式不存在')
    Object.keys(form).forEach(key => {
      if (style[key] !== undefined && style[key] !== null) form[key] = style[key]
    })
    const [processResponse, materialResponse] = await Promise.all([
      listStyleProcesses(styleId.value), listStyleMaterials(styleId.value)
    ])
    processRows.value = (processResponse.data?.data || []).map(row => ({
      id: row.id, processId: row.processId, processName: row.processName,
      processType: processTypeOf(row.processId, row.processType),
      seqNo: Number(row.seqNo || 1), stdMinute: Number(row.stdMinute || 0),
      piecePrice: Number(row.piecePrice || 0), difficultyRate: Number(row.difficultyRate || 1),
      isOutsource: Number(row.isOutsource || 0), effDate: row.effDate || '',
      status: Number(row.status || 1), remark: row.remark || ''
    }))
    originalProcessIds = processRows.value.map(row => row.id)
    materialRows.value = (materialResponse.data?.data || []).map(row => ({
      id: row.id, materialId: row.materialId,
      materialCode: materialCodeOf(row.materialId), materialName: materialNameOf(row.materialId),
      part: row.part || '整件', unit: row.unit || '米',
      unitConsume: Number(row.unitConsume || 0), lossRate: Number(row.lossRate || 0),
      isMain: Number(row.isMain || 0), seqNo: Number(row.seqNo || 0), remark: row.remark || ''
    }))
    originalMaterialIds = materialRows.value.map(row => row.id)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载款式详情失败')
  } finally {
    loading.value = false
  }
}

// 工序类别优先取库里存的，缺失时按工序主数据反查。
function processTypeOf(processId, fallback) {
  if (fallback) return Number(fallback)
  const process = processes.value.find(item => Number(item.id) === Number(processId))
  return process?.processType ? Number(process.processType) : null
}
function materialCodeOf(materialId) {
  return materials.value.find(item => Number(item.id) === Number(materialId))?.matCode || ''
}
function materialNameOf(materialId) {
  return materials.value.find(item => Number(item.id) === Number(materialId))?.matName || ''
}

// 主档字段组装：只提交主档列，避免把工序/用料混进 styles 接口。
function headerPayload() {
  return {
    styleCode: form.styleCode || null, styleName: form.styleName, custStyleCode: form.custStyleCode,
    unitId: form.unitId, category: form.category, season: form.season, year: form.year,
    gender: form.gender, techDesc: form.techDesc, quotePrice: Number(form.quotePrice || 0),
    sampleFee: Number(form.sampleFee || 0), status: form.status, remark: form.remark
  }
}

// 新增款式：保存后拿到主键，直接跳到详情地址继续维护工序与用料。
async function createStyleAndOpen() {
  if (!form.styleName) { ElMessage.warning('请填写款式名称'); return }
  savingHeader.value = true
  try {
    const response = await createStyle(headerPayload())
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '新增失败')
    const created = payload?.data
    const newId = created?.id
    if (!newId) throw new Error('新增成功但未返回款式主键')
    ElMessage.success('款式已创建：' + (created.styleCode || newId))
    await router.replace(`/styles/${newId}`)
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '新增失败')
  } finally {
    savingHeader.value = false
  }
}

// 已有款式：保存主档字段。
async function saveHeader() {
  if (!form.styleName) { ElMessage.warning('请填写款式名称'); return }
  savingHeader.value = true
  try {
    const response = await updateStyle(styleId.value, headerPayload())
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success('主档已保存')
    await load()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存失败')
  } finally {
    savingHeader.value = false
  }
}

// 工序行：新行按当前最大顺序号追加，默认难度系数 1。
function addProcessRow() {
  const maxSeq = processRows.value.reduce((max, row) => Math.max(max, Number(row.seqNo || 0)), 0)
  processRows.value.push({
    id: null, processId: null, processName: '', processType: null,
    seqNo: maxSeq + 1, stdMinute: 0, piecePrice: 0, difficultyRate: 1, isOutsource: 0,
    effDate: '', status: 1, remark: ''
  })
}
function removeProcessRow(index) { processRows.value.splice(index, 1) }
// 选中工序后自动带出名称、类别、标准工时和基础工价，可再手工改。
function onProcessPick(row) {
  const process = processes.value.find(item => Number(item.id) === Number(row.processId))
  if (!process) return
  row.processName = process.processName || ''
  row.processType = process.processType ? Number(process.processType) : null
  if (!row.stdMinute) row.stdMinute = Number(process.stdMinute || 0)
  if (!row.piecePrice) row.piecePrice = Number(process.basePrice || 0)
}

// 保存工序：先删掉被移除的行，再逐行新增或更新。
async function saveProcesses() {
  const rows = processRows.value
  for (let i = 0; i < rows.length; i++) {
    if (!rows[i].processId) { ElMessage.warning(`第 ${i + 1} 行未选择工序`); return }
  }
  savingProcesses.value = true
  try {
    const removed = originalProcessIds.filter(id => !rows.some(row => row.id === id))
    await Promise.all(removed.map(id => deleteOne('/sys/style-processes', id)))
    for (const row of rows) {
      const payload = {
        styleId: styleId.value, processId: row.processId, processName: row.processName,
        seqNo: Number(row.seqNo || 1), stdMinute: Number(row.stdMinute || 0),
        piecePrice: Number(row.piecePrice || 0), difficultyRate: Number(row.difficultyRate || 1),
        isOutsource: Number(row.isOutsource || 0), effDate: row.effDate || todayText(),
        status: Number(row.status || 1), remark: row.remark || ''
      }
      if (row.id) await updateOne('/sys/style-processes', row.id, payload)
      else await createOne('/sys/style-processes', payload)
    }
    ElMessage.success('工序已保存')
    const response = await listStyleProcesses(styleId.value)
    processRows.value = (response.data?.data || []).map(row => ({
      id: row.id, processId: row.processId, processName: row.processName,
      processType: processTypeOf(row.processId, row.processType),
      seqNo: Number(row.seqNo || 1), stdMinute: Number(row.stdMinute || 0),
      piecePrice: Number(row.piecePrice || 0), difficultyRate: Number(row.difficultyRate || 1),
      isOutsource: Number(row.isOutsource || 0), remark: row.remark || ''
    }))
    originalProcessIds = processRows.value.map(row => row.id)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存工序失败')
  } finally {
    savingProcesses.value = false
  }
}

// 生效率日期字符串，款式工序的 eff_date 非空，缺省用当天。
function todayText() {
  const now = new Date()
  const pad = value => String(value).padStart(2, '0')
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

function removeMaterialRow(index) { materialRows.value.splice(index, 1) }
// 保存用料：同工序，先删后增改。
async function saveMaterials() {
  const rows = materialRows.value
  for (let i = 0; i < rows.length; i++) {
    if (!rows[i].materialId) { ElMessage.warning(`第 ${i + 1} 行未选择物料`); return }
  }
  savingMaterials.value = true
  try {
    const removed = originalMaterialIds.filter(id => !rows.some(row => row.id === id))
    await Promise.all(removed.map(id => deleteOne('/sys/style-materials', id)))
    for (let i = 0; i < rows.length; i++) {
      const row = rows[i]
      const payload = {
        styleId: styleId.value, materialId: row.materialId, part: row.part || '整件',
        unit: row.unit || '米', unitConsume: Number(row.unitConsume || 0),
        lossRate: Number(row.lossRate || 0), isMain: Number(row.isMain || 0),
        seqNo: i + 1, remark: row.remark || ''
      }
      if (row.id) await updateOne('/sys/style-materials', row.id, payload)
      else await createOne('/sys/style-materials', payload)
    }
    ElMessage.success('用料已保存')
    const response = await listStyleMaterials(styleId.value)
    materialRows.value = (response.data?.data || []).map(row => ({
      id: row.id, materialId: row.materialId,
      materialCode: materialCodeOf(row.materialId), materialName: materialNameOf(row.materialId),
      part: row.part || '整件', unit: row.unit || '米',
      unitConsume: Number(row.unitConsume || 0), lossRate: Number(row.lossRate || 0),
      isMain: Number(row.isMain || 0), seqNo: Number(row.seqNo || 0), remark: row.remark || ''
    }))
    originalMaterialIds = materialRows.value.map(row => row.id)
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '保存用料失败')
  } finally {
    savingMaterials.value = false
  }
}

// 物料弹框：批量模式勾选多行加入，单行模式替换当前行。
const pickerVisible = ref(false)
const pickerKeyword = ref('')
const pickerSingle = ref(false)
const pickerSelected = ref([])
const pickerCurrent = ref(null)
const pickerTable = ref(null)
const pickerTargetRow = ref(null)
const filteredMaterials = computed(() => {
  const key = String(pickerKeyword.value || '').trim().toLowerCase()
  if (!key) return materials.value
  return materials.value.filter(m => String(m.matCode || '').toLowerCase().includes(key)
    || String(m.matName || '').toLowerCase().includes(key))
})
function openMaterialPicker() {
  pickerSingle.value = false
  pickerTargetRow.value = null
  pickerKeyword.value = ''
  pickerSelected.value = []
  pickerVisible.value = true
}
function reopenMaterialForRow(row) {
  pickerSingle.value = true
  pickerTargetRow.value = row
  pickerKeyword.value = ''
  pickerCurrent.value = null
  pickerVisible.value = true
}
function onPickerRowChange(row) { if (pickerSingle.value && row) pickerCurrent.value = row }
// 批量模式勾选变化时缓存选中行，点确定后统一加入用料表。
function onSelectionChange(rows) { pickerSelected.value = rows }
// 新增一行用料：单耗默认 1、损耗默认 5%、主料按物料类别（面料）判定。
function buildMaterialRow(material) {
  const exists = materialRows.value.some(row => Number(row.materialId) === Number(material.id))
  return {
    id: null, materialId: material.id, materialCode: material.matCode || '',
    materialName: material.matName || '', part: '整件', unit: material.unit || '米',
    unitConsume: exists ? 0 : 1, lossRate: 0.05,
    isMain: Number(material.category) === 1 ? 1 : 0, seqNo: materialRows.value.length + 1, remark: ''
  }
}
function confirmPicker() {
  if (pickerSingle.value) {
    const material = pickerCurrent.value
    if (!material) { ElMessage.warning('请先选中一条物料'); return }
    const row = pickerTargetRow.value
    if (!row) { pickerVisible.value = false; return }
    row.materialId = material.id
    row.materialCode = material.matCode || ''
    row.materialName = material.matName || ''
    if (!row.unit) row.unit = material.unit || '米'
    if (!row.isMain && Number(material.category) === 1) row.isMain = 1
    pickerVisible.value = false
    return
  }
  const selected = pickerSelected.value.length ? pickerSelected.value : []
  if (!selected.length) { ElMessage.warning('请先勾选物料'); return }
  selected.forEach(material => {
    const existing = materialRows.value.find(row => Number(row.materialId) === Number(material.id))
    if (existing) { ElMessage.warning(`${material.matName || material.matCode} 已在用料表中，未重复添加`); return }
    materialRows.value.push(buildMaterialRow(material))
  })
  pickerVisible.value = false
}

function goBack() {
  router.push({ path: '/basic', query: { tab: 'styles' } })
}

onMounted(load)
</script>

<style scoped>
.style-detail{padding-bottom:32px}
.order-breadcrumb{margin:0 0 7px;color:#2b6cb0;font-size:12px}
.detail-section{margin-bottom:14px}
.detail-section-title{display:flex;align-items:center;gap:12px;margin-bottom:16px;padding-bottom:12px;border-bottom:1px solid #edf0f4}
.detail-section-title>span{width:32px;height:32px;display:grid;place-items:center;border-radius:50%;background:#eaf2fb;color:#2b6cb0;font-size:11px;font-weight:700}
.detail-section-title strong{display:block;color:#1f3a5f;font-size:15px}
.detail-section-title small{display:block;margin-top:3px;color:#98a2b3;font-size:11px}
.detail-section-title.compact{margin:0;padding:0;border:0}
.detail-section-heading{display:flex;justify-content:space-between;align-items:flex-start;gap:12px;margin-bottom:14px}
.section-actions{display:flex;gap:8px;flex:0 0 auto}
.detail-grid-3{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:0 18px}
.detail-wide{grid-column:1/-1}
.detail-grid-3 :deep(.el-form-item__label){justify-content:flex-start}
.money-readonly{height:32px;line-height:32px;padding:0 12px;background:#f5f7fa;border:1px solid #e4e7ed;border-radius:4px;color:#1f3a5f;font-weight:600;width:100%}
.profit-bar{display:flex;align-items:center;gap:10px;padding:10px 12px;background:#f7f9fc;border:1px dashed #d8e0ea;border-radius:8px;flex-wrap:wrap}
.profit-label{color:#6b7280;font-size:13px}
.profit-value{font-size:16px;font-weight:700}
.profit-good{color:#1d8a55}
.profit-loss{color:#c53030}
.profit-tip{color:#98a2b3;font-size:12px}
.stage-chips{display:flex;gap:8px;flex-wrap:wrap;margin-top:10px}
.picker-toolbar{display:flex;align-items:center;gap:12px;margin-bottom:10px;flex-wrap:wrap}
.picker-tip{color:#909399;font-size:12px}
@media(max-width:1050px){.detail-grid-3{grid-template-columns:repeat(2,minmax(0,1fr))}.detail-section-heading{flex-direction:column}.section-actions{width:100%}}
@media(max-width:680px){.detail-grid-3{grid-template-columns:1fr}}
</style>
