<template>
  <section class="style-detail" v-loading="loading">
    <div class="page-heading">
      <div>
        <p class="order-breadcrumb">基础管理 / 款式管理 / {{ isNew ? '新增款式' : (form.styleCode || '款式详情') }}</p>
        <h1 class="page-title">{{ isNew ? '新增款式' : [form.styleCode, form.styleName].filter(Boolean).join(' ') || '款式详情' }}</h1>
        <p class="page-desc">主档、报价、工序、用料都在这一页维护；工序工价直接决定生产计划与计件工资的取价依据。</p>
      </div>
      </div>

    <!-- 操作栏吸顶：页面下滑时返回列表、保存主档按钮仍可见 -->
    <div class="sticky-action-bar">
      <el-button @click="goBack">返回列表</el-button>
      <el-button v-if="isNew" type="primary" :loading="savingHeader" @click="createStyleAndOpen">保存并维护</el-button>
      <el-button v-else type="primary" :loading="savingHeader" @click="saveHeader">保存主档</el-button>
    </div>

    <!-- 01 主档 -->
    <el-card shadow="never" class="panel detail-section">
      <div class="detail-section-title"><span>01</span><div><strong>款式主档</strong><small>款号由编码规则自动生成，其余字段手工维护</small></div></div>
      <el-form :model="form" label-position="right" label-width="170px">
        <div class="detail-grid-3">
          <el-form-item label="款号" required>
            <el-input v-model="form.styleCode" disabled placeholder="由系统自动生成，无需填写" />
          </el-form-item>
          <el-form-item label="款式名称" required><el-input v-model="form.styleName" maxlength="60" /></el-form-item>
          <el-form-item label="客户款号"><el-input v-model="form.custStyleCode" maxlength="60" /></el-form-item>
          <el-form-item label="品类"><el-input v-model="form.category" maxlength="30" placeholder="如 男夹克" /></el-form-item>
          <el-form-item label="季节">
            <el-select v-model="seasonSelected" multiple filterable clearable placeholder="请选择季节（可多选）" style="width:100%">
              <el-option v-for="s in seasonOptions" :key="s" :label="s" :value="s" />
            </el-select>
          </el-form-item>
          <el-form-item label="年份">
            <el-date-picker v-model="form.year" type="year" value-format="YYYY" placeholder="请选择年份" style="width:100%" />
          </el-form-item>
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
            <el-input :model-value="displayTechDesc" type="textarea" :rows="5" readonly placeholder="填写工序说明后，系统按裁剪、缝制、剪线、整烫、包装、质检自动汇总" />
            <div class="tech-desc-tip">按工序类别每类一行；同类有多道工序时自动编号汇总。</div>
          </el-form-item>
          <el-form-item label="备注" class="detail-wide">
            <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="300" show-word-limit />
          </el-form-item>
        </div>
      </el-form>
    </el-card>

    <!-- 02 报价 -->
    <el-card shadow="never" class="panel detail-section">
      <div class="detail-section-title"><span>02</span><div><strong>报价与成本</strong><small>报价与两个损耗率为主档字段；物料成本=单耗×(1+物料损耗率)×标准价，用工成本=计件单价×难度系数×(1+用工损耗率)，二者合计为单件总成本，与订单预计成本同口径</small></div></div>
      <el-form :model="form" label-position="right" label-width="170px">
        <div class="detail-grid-3">
          <el-form-item label="报价单价（元/件）">
            <el-input-number v-model="form.quotePrice" :min="0" :precision="2" :step="0.01" style="width:100%" />
          </el-form-item>
          <el-form-item label="物料损耗率(%)">
            <el-input-number v-model="materialLossPercent" :min="0" :max="100" :precision="2" :step="1" controls-position="right" style="width:100%" />
          </el-form-item>
          <el-form-item label="用工损耗率(%)">
            <el-input-number v-model="laborLossPercent" :min="0" :max="100" :precision="2" :step="1" controls-position="right" style="width:100%" />
          </el-form-item>
          <el-form-item label="物料成本（元/件）">
            <div class="money-readonly">{{ money(materialTotal) }}</div>
          </el-form-item>
          <el-form-item label="用工成本（元/件）">
            <div class="money-readonly">{{ money(laborTotal) }}</div>
          </el-form-item>
          <el-form-item label="单件总成本（元/件）">
            <div class="money-readonly cost-total">{{ money(unitCostTotal) }}</div>
          </el-form-item>
        </div>
      </el-form>
    </el-card>

    <!-- 03 工序 -->
    <el-card shadow="never" class="panel detail-section">
      <div class="detail-section-heading">
        <div class="detail-section-title compact"><span>03</span><div><strong>工序</strong><small>按顺序维护，工序类别决定它在裁剪/缝制/剪线/整烫/包装/质检哪道流程出现</small></div></div>
        <div class="section-actions">
          <el-button :disabled="isNew" @click="openProcessPicker()">+ 添加工序</el-button>
          <el-button type="primary" :disabled="isNew" :loading="savingProcesses" @click="saveProcesses">保存工序</el-button>
        </div>
      </div>
      <el-alert v-if="isNew" type="info" :closable="false" show-icon title="先保存主档拿到款号，再维护工序与用料。" style="margin-bottom:12px" />
      <el-table :data="processRows" border size="small" :row-class-name="newRowClass" :empty-text="isNew ? '保存主档后可维护' : '暂无工序，点击右上角添加工序'">
        <el-table-column label="#" width="96">
          <template #default="{ $index, row }">
            <div class="row-index">
              <span>{{ $index + 1 }}</span>
              <el-tag v-if="row._isNew" type="warning" size="small" effect="dark">未保存</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="工序" min-width="220">
          <template #default="{ row }">
            <el-input :model-value="processDisplay(row)" readonly placeholder="点击选择工序" @click="openProcessPicker(row)">
              <template #append><el-button :disabled="isNew" @click.stop="openProcessPicker(row)">选择</el-button></template>
            </el-input>
          </template>
        </el-table-column>
        <el-table-column label="工序说明" min-width="250">
          <template #default="{ row }">
            <el-tooltip :content="row.processDesc || '暂无工序说明'" placement="top" :disabled="!row.processDesc">
              <div class="process-desc-cell" @click="openProcessDescDialog(row)">
                <span :class="{ 'is-empty': !row.processDesc }">{{ row.processDesc || '点击填写工序说明' }}</span>
                <el-button link type="primary" :disabled="isNew" @click.stop="openProcessDescDialog(row)">编辑</el-button>
              </div>
            </el-tooltip>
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
      <el-table :data="materialRows" border size="small" :row-class-name="newRowClass" :empty-text="isNew ? '保存主档后可维护' : '暂无用料，点击右上角添加物料'">
        <el-table-column label="#" width="96">
          <template #default="{ $index, row }">
            <div class="row-index">
              <span>{{ $index + 1 }}</span>
              <el-tag v-if="row._isNew" type="warning" size="small" effect="dark">未保存</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="主辅料" width="105">
          <template #default="{ row }">
            <el-select v-model="row.isMain" :disabled="isNew" style="width:100%">
              <el-option label="主料" :value="1" /><el-option label="辅料" :value="0" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="工序类型" width="120">
          <template #default="{ row }">
            <el-select v-model="row.processStage" :disabled="isNew" style="width:100%">
              <el-option v-for="item in processTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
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
        <el-table-column label="标准价(元)" width="105" align="right">
          <template #default="{ row }">{{ money(materialPriceOf(row.materialId)) }}</template>
        </el-table-column>
        <el-table-column label="单件成本(元)" width="115" align="right">
          <template #default="{ row }"><span class="material-row-cost">{{ money(materialRowCost(row)) }}</span></template>
        </el-table-column>
        <el-table-column label="备注" min-width="130">
          <template #default="{ row }"><el-input v-model="row.remark" :disabled="isNew" /></template>
        </el-table-column>
        <el-table-column label="操作" width="70" align="center">
          <template #default="{ $index }"><el-button link type="danger" :disabled="isNew" @click="removeMaterialRow($index)">删除</el-button></template>
        </el-table-column>
      </el-table>
      <div class="material-cost-footer">
        <span class="material-cost-label">单件物料成本合计（元/件）</span>
        <strong class="material-cost-value">{{ money(materialTotal) }}</strong>
        <span class="material-cost-formula">= Σ 单耗 × (1 + 损耗率) × 物料标准价；标准价在「基础信息管理 → 物料管理」维护</span>
      </div>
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

    <!-- 工序选择弹框：名称/编码模糊查询 + 类别筛选；工序管理 Tab 可直接新增基础工序 -->
    <el-dialog v-model="processPickerVisible" title="选择工序" width="960px" append-to-body destroy-on-close>
      <el-tabs v-model="processPickerTab">
        <el-tab-pane label="选择工序" name="select">
          <div class="picker-toolbar">
            <el-input v-model="processNameKeyword" clearable placeholder="工序名称模糊查询" style="width:230px" />
            <el-input v-model="processCodeKeyword" clearable placeholder="工序编码模糊查询" style="width:230px" />
            <el-select v-model="processCategoryFilter" clearable filterable placeholder="全部类别" style="width:150px">
              <el-option v-for="item in processTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <span class="picker-tip">点击一行选中，再点“确定回填”</span>
          </div>
          <el-table ref="processPickerTable" :data="filteredProcesses" height="380" border highlight-current-row
            empty-text="没有匹配的工序" @current-change="onProcessPickerChange" @row-dblclick="onProcessDblClick">
            <el-table-column prop="processCode" label="工序编码" width="130" />
            <el-table-column prop="processName" label="工序名称" min-width="170" />
            <el-table-column prop="processDesc" label="工序说明" min-width="220" show-overflow-tooltip />
            <el-table-column label="类别" width="90">
              <template #default="{ row }"><el-tag type="info" effect="plain">{{ stageLabel(row.processType) }}</el-tag></template>
            </el-table-column>
            <el-table-column label="基础单价" width="110" align="right">
              <template #default="{ row }">{{ money(row.basePrice) }}</template>
            </el-table-column>
            <el-table-column label="难度系数" width="100" align="right">
              <template #default="{ row }">{{ difficultyText(row.difficultyRate) }}</template>
            </el-table-column>
            <el-table-column label="标准工时(分)" width="120" align="right">
              <template #default="{ row }">{{ numberText(row.stdMinute) }}</template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="工序管理" name="manage">
          <el-alert type="info" :closable="false" show-icon title="可直接新增基础工序；工序编码由系统按编码规则自动生成。新增成功后会自动回填到当前款式工序行。" style="margin-bottom:14px" />
          <el-form :model="processCreateForm" label-position="top">
            <div class="process-create-grid">
              <el-form-item label="工序名称" required>
                <el-input v-model="processCreateForm.processName" maxlength="40" placeholder="如 上领缝合" />
              </el-form-item>
              <el-form-item label="工序类别" required>
                <el-select v-model="processCreateForm.processType" style="width:100%">
                  <el-option v-for="item in processTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
              <el-form-item label="基础单价（元/件）">
                <el-input-number v-model="processCreateForm.basePrice" :min="0" :precision="4" :step="0.0001" controls-position="right" style="width:100%" />
              </el-form-item>
              <el-form-item label="默认难度系数">
                <el-input-number v-model="processCreateForm.difficultyRate" :min="0" :precision="2" :step="0.01" controls-position="right" style="width:100%" />
              </el-form-item>
              <el-form-item label="标准工时（分钟/件）">
                <el-input-number v-model="processCreateForm.stdMinute" :min="0" :precision="2" :step="0.01" controls-position="right" style="width:100%" />
              </el-form-item>
              <el-form-item label="工序说明" class="detail-wide">
                <el-input v-model="processCreateForm.processDesc" type="textarea" :rows="2" maxlength="500" show-word-limit placeholder="填写该基础工序的默认操作说明" />
              </el-form-item>
            </div>
          </el-form>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <template v-if="processPickerTab === 'select'">
          <el-button @click="processPickerVisible = false">取消</el-button>
          <el-button type="primary" @click="confirmProcessPicker">确定回填</el-button>
        </template>
        <template v-else>
          <el-button @click="processPickerTab = 'select'">返回选择</el-button>
          <el-button type="primary" :loading="creatingProcess" @click="createProcessFromPicker">新增并回填</el-button>
        </template>
      </template>
    </el-dialog>

    <!-- 工序说明弹框：列表只展示摘要，完整内容在弹框中查看和编辑 -->
    <el-dialog v-model="processDescVisible" title="查看 / 填写工序说明" width="640px" append-to-body destroy-on-close>
      <el-descriptions :column="2" border size="small" style="margin-bottom:14px">
        <el-descriptions-item label="工序">{{ processDescTargetRow?.processName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="类别">{{ stageLabel(processDescTargetRow?.processType) }}</el-descriptions-item>
      </el-descriptions>
      <el-input v-model="processDescForm.processDesc" type="textarea" :rows="10" maxlength="500" show-word-limit placeholder="填写本款该工序的具体操作、质量或尺寸要求" />
      <div class="tech-desc-tip" style="margin-top:8px">确定后请点击外层“保存工序”，工序说明会同步汇总到款式主档工艺说明。</div>
      <template #footer>
        <el-button @click="processDescVisible = false">取消</el-button>
        <el-button type="primary" @click="saveProcessDesc">确定</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createOne, deleteOne, updateOne } from '../api/crud'
import { loadLookupData } from '../api/lookups'
import { createStyle, getStyle, listStyleMaterials, listStyleProcesses, updateStyle } from '../api/styles'
import { dictOptions, enumOptions } from '../utils/options'

const route = useRoute()
const router = useRouter()

const isNew = computed(() => route.name === 'style-create')
const styleId = computed(() => (isNew.value ? null : Number(route.params.id)))

const loading = ref(false)
const savingHeader = ref(false)
const savingProcesses = ref(false)
const savingMaterials = ref(false)

const processes = ref([])
const materials = ref([])

// 季节仅春夏秋冬四个单字，支持多选；库内以逗号分隔字符串存储，seasonSelected 负责数组与字符串互转。
const seasonOptions = ['春', '夏', '秋', '冬']

const form = reactive({
  styleCode: '', styleName: '', custStyleCode: '', category: '', season: '', year: null,
  gender: null, techDesc: '', quotePrice: 0, materialLossRate: 0.05, laborLossRate: 0, status: 1, remark: ''
})

// 多选下拉绑定数组，提交/回显仍走 form.season 逗号字符串，后端与表结构无需改动。
const seasonSelected = computed({
  get: () => (form.season ? String(form.season).split(',').map(s => s.trim()).filter(Boolean) : []),
  set: (value) => { form.season = (value || []).join(',') }
})

const processRows = ref([])
const materialRows = ref([])
const processPickerVisible = ref(false)
const processPickerTab = ref('select')
const processNameKeyword = ref('')
const processCodeKeyword = ref('')
const processCategoryFilter = ref(null)
const processPickerTargetRow = ref(null)
const processPickerCurrent = ref(null)
const processPickerTable = ref(null)
const processDescVisible = ref(false)
const processDescTargetRow = ref(null)
const processDescForm = reactive({ processDesc: '' })
const creatingProcess = ref(false)
const processCreateForm = reactive({
  processName: '', processType: 2, basePrice: 0, difficultyRate: 1, stdMinute: 0, processDesc: ''
})
// 载入时的原始主键集合，保存时据此判断哪些行被删掉。
let originalProcessIds = []
let originalMaterialIds = []

// 工序阶段归组规则（非值集，仅用于详情页把工序归类成裁剪/缝制/后道）。
const STAGE_GROUPS = { 1: '裁剪', 2: '缝制', 3: '剪线', 4: '整烫', 5: '包装', 6: '质检' }
// 物料类别下拉统一取公共信息管理字典。
const materialCategoryOptions = computed(() => dictOptions('MATERIAL_CATEGORY'))
const processTypeOptions = computed(() => enumOptions('PROCESS_STAGE'))

function stageLabel(value) {
  return STAGE_GROUPS[Number(value)] || '未分类'
}
// 按类别汇总工序说明：单条工序不编号，同类多条按顺序显示 1、2、3。
function buildProcessTechSummary(rows) {
  const groups = {}
  ;(rows || []).forEach(row => {
    const desc = String(row.processDesc || '').replace(/\s+/g, ' ').trim()
    if (!desc) return
    const type = Number(row.processType || row.processStage || 0)
    if (!groups[type]) groups[type] = []
    groups[type].push({ processName: row.processName || '工序', desc })
  })
  return Object.keys(groups)
    .map(Number)
    .sort((a, b) => a - b)
    .map(type => {
      const items = groups[type]
      if (items.length === 1) return stageLabel(type) + '：' + items[0].desc
      return stageLabel(type) + '：' + items.map((item, index) => String(index + 1) + '、' + item.processName + '：' + item.desc).join('，')
    })
    .join('\n')
}
const displayTechDesc = computed(() => processRows.value.length ? buildProcessTechSummary(processRows.value) : (form.techDesc || ''))
function materialCategoryLabel(value) {
  return materialCategoryOptions.value.find(x => x.value === value)?.label || '—'
}
function money(value) {
  const number = Number(value || 0)
  return '¥' + number.toFixed(2)
}
function numberText(value) {
  return Number(value || 0).toFixed(2)
}
function difficultyText(value) {
  return Number(value ?? 1).toFixed(2)
}

// 物料标准价取自物料主数据（款式用料行不冗余价格）；物料被删除时主数据查不到按 0 计，与订单成本 SQL 的 INNER JOIN 口径一致。
function materialPriceOf(materialId) {
  return Number(materials.value.find(item => Number(item.id) === Number(materialId))?.stdPrice || 0)
}
// 款式级损耗率用百分比控件录入（5 表示 5%），库里存小数 0.05；与订单成本 SQL 的 (1+损耗率) 口径一致。
const materialLossPercent = computed({
  get: () => Number(((form.materialLossRate ?? 0) * 100).toFixed(2)),
  set: value => { form.materialLossRate = Number(value || 0) / 100 }
})
const laborLossPercent = computed({
  get: () => Number(((form.laborLossRate ?? 0) * 100).toFixed(2)),
  set: value => { form.laborLossRate = Number(value || 0) / 100 }
})
// 单行物料成本 = 单耗 × (1 + 款式级物料损耗率) × 标准价，与订单预计成本的物料口径完全一致。
function materialRowCost(row) {
  return Number((Number(row.unitConsume || 0) * (1 + Number(form.materialLossRate || 0)) * materialPriceOf(row.materialId)).toFixed(2))
}
// 单件物料成本合计（元/件）：先按原始单耗/损耗/标准价求和再统一保留两位，与后端 SUM 后 money 口径一致（表格行内展示才逐行四舍五入）。
const materialTotal = computed(() => Number(materialRows.value.reduce((sum, row) => sum + Number(row.unitConsume || 0) * (1 + Number(form.materialLossRate || 0)) * materialPriceOf(row.materialId), 0).toFixed(2)))
// 单件用工成本 = Σ 计件单价 × 难度系数 × (1 + 款式级用工损耗率)，与订单预计成本的用工口径一致。
const laborTotal = computed(() => Number(processRows.value.reduce((sum, row) => sum + Number(row.piecePrice || 0) * Number(row.difficultyRate ?? 1) * (1 + Number(form.laborLossRate || 0)), 0).toFixed(2)))
// 单件总成本 = 物料成本 + 用工成本。
const unitCostTotal = computed(() => Number((materialTotal.value + laborTotal.value).toFixed(2)))

// 载入主档、工序、用料以及工序/物料/单位三张关联表。
async function load() {
  loading.value = true
  try {
    const [processList, materialList] = await Promise.all([
      loadLookupData('processes').catch(() => []),
      loadLookupData('materials').catch(() => [])
    ])
    processes.value = processList
    materials.value = materialList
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
      processStage: Number(row.processStage || processTypeOf(row.processId, row.processType)),
      processDesc: row.processDesc || '',
      seqNo: Number(row.seqNo || 1), stdMinute: Number(row.stdMinute || 0),
      piecePrice: Number(row.piecePrice || 0), difficultyRate: Number(row.difficultyRate || 1),
      isOutsource: Number(row.isOutsource || 0), effDate: row.effDate || '',
      status: Number(row.status || 1), remark: row.remark || ''
    })).sort((a, b) => a.seqNo - b.seqNo)
    form.techDesc = buildProcessTechSummary(processRows.value)
    originalProcessIds = processRows.value.map(row => row.id)
    materialRows.value = (materialResponse.data?.data || []).map(row => ({
      id: row.id, materialId: row.materialId,
      materialCode: materialCodeOf(row.materialId), materialName: materialNameOf(row.materialId),
      part: row.part || '整件', unit: row.unit || '米',
      unitConsume: Number(row.unitConsume || 0), lossRate: Number(row.lossRate || 0),
      isMain: Number(row.isMain || 0), processStage: Number(row.processStage || (Number(row.isMain || 0) === 1 ? 1 : 2)),
      seqNo: Number(row.seqNo || 0), remark: row.remark || ''
    })).sort((a, b) => a.seqNo - b.seqNo)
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
    category: form.category, season: form.season, year: form.year,
    gender: form.gender, techDesc: processRows.value.length ? buildProcessTechSummary(processRows.value) : form.techDesc, quotePrice: Number(form.quotePrice || 0),
    materialLossRate: Number(form.materialLossRate || 0), laborLossRate: Number(form.laborLossRate || 0), status: form.status, remark: form.remark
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

// 工序行显示“编码 + 名称”，未匹配到主档时退化为已保存的名称快照。
function processDisplay(row) {
  const process = processes.value.find(item => Number(item.id) === Number(row.processId))
  return process ? [process.processCode, process.processName].filter(Boolean).join(' ') : (row.processName || '')
}
// 名称、编码模糊匹配 + 类别精确筛选，停用工序不进入选择列表。
const filteredProcesses = computed(() => {
  const nameKey = String(processNameKeyword.value || '').trim().toLowerCase()
  const codeKey = String(processCodeKeyword.value || '').trim().toLowerCase()
  const category = processCategoryFilter.value === null || processCategoryFilter.value === '' ? null : Number(processCategoryFilter.value)
  return processes.value.filter(process => {
    if (Number(process.status ?? 1) !== 1) return false
    if (category !== null && Number(process.processType) !== category) return false
    const name = String(process.processName || '').toLowerCase()
    const code = String(process.processCode || '').toLowerCase()
    return (!nameKey || name.includes(nameKey)) && (!codeKey || code.includes(codeKey))
  })
})
// 打开工序弹框：传 row 表示替换当前行，不传表示新增款式工序行。
function openProcessPicker(row = null) {
  if (isNew.value) return
  processPickerTargetRow.value = row || null
  processPickerCurrent.value = row?.processId
    ? processes.value.find(item => Number(item.id) === Number(row.processId)) || null
    : null
  processPickerTab.value = 'select'
  processNameKeyword.value = ''
  processCodeKeyword.value = ''
  processCategoryFilter.value = null
  processPickerVisible.value = true
  nextTick(() => processPickerTable.value?.setCurrentRow(processPickerCurrent.value))
}
function onProcessPickerChange(row) {
  processPickerCurrent.value = row || null
}
function onProcessDblClick(row) {
  processPickerCurrent.value = row || null
  confirmProcessPicker()
}
function removeProcessRow(index) { processRows.value.splice(index, 1) }
// 打开工序说明弹框，列表仅展示摘要，完整内容在此查看和编辑。
function openProcessDescDialog(row) {
  if (isNew.value) return
  processDescTargetRow.value = row
  processDescForm.processDesc = row.processDesc || ''
  processDescVisible.value = true
}
// 确定工序说明：先回填当前工序行，再由“保存工序”统一提交。
function saveProcessDesc() {
  if (!processDescTargetRow.value) return
  processDescTargetRow.value.processDesc = processDescForm.processDesc.trim()
  processDescVisible.value = false
}
// 未保存的新行整行浅黄底 + 首列“未保存”标记：新增后插在首行，一眼就能找到刚加的那一行。
function newRowClass({ row }) { return row?._isNew ? 'is-new-row' : '' }
// 从工序主档构造一条新的款式工序行。
function buildProcessRow(process) {
  const maxSeq = processRows.value.reduce((max, row) => Math.max(max, Number(row.seqNo || 0)), 0)
  return {
    id: null, processId: process.id, processName: process.processName || '',
    processType: Number(process.processType || 2), processStage: Number(process.processStage || process.processType || 2),
    processDesc: process.processDesc || '', seqNo: maxSeq + 1,
    stdMinute: Number(process.stdMinute || 0), piecePrice: Number(process.basePrice || 0),
    difficultyRate: Number(process.difficultyRate ?? 1), isOutsource: 0,
    effDate: '', status: 1, remark: '', _isNew: true
  }
}
// 选择工序后覆盖回填名称、类别、标准工时、基础单价和难度系数。
function applyProcessToRow(row, process) {
  row.processId = process.id
  row.processName = process.processName || ''
  row.processType = Number(process.processType || 2)
  row.processStage = Number(process.processStage || process.processType || 2)
  row.processDesc = process.processDesc || ''
  row.stdMinute = Number(process.stdMinute || 0)
  row.piecePrice = Number(process.basePrice || 0)
  row.difficultyRate = Number(process.difficultyRate ?? 1)
}
// 确认回填：同一款式不允许重复选择同一道基础工序。
function confirmProcessPicker() {
  const process = processPickerCurrent.value
  if (!process) { ElMessage.warning('请先选择一条工序'); return }
  const target = processPickerTargetRow.value
  const duplicate = processRows.value.find(row => row !== target && Number(row.processId) === Number(process.id))
  if (duplicate) { ElMessage.warning('该工序已在当前款式中，请勿重复添加'); return }
  if (target) applyProcessToRow(target, process)
  else {
    // 新行插到首行，配合“未保存”标记让用户立刻看到刚加的是哪一行；顺序号顺延到末尾，
    // 保存成功后表格会按顺序号重新排列，所以新行最终落在它自己的序号位置。
    const row = buildProcessRow(process)
    processRows.value.unshift(row)
    ElMessage.success(`已加入首行：${row.processName || ''}（顺序号 ${row.seqNo}），保存后按顺序号排列`)
  }
  processPickerVisible.value = false
}
function resetProcessCreateForm() {
  Object.assign(processCreateForm, { processName: '', processType: 2, basePrice: 0, difficultyRate: 1, stdMinute: 0, processDesc: '' })
}
// 工序管理 Tab：直接新增基础工序，成功后重新加载主档并回填到当前款式工序行。
async function createProcessFromPicker() {
  const processName = String(processCreateForm.processName || '').trim()
  if (!processName) { ElMessage.warning('请填写工序名称'); return }
  creatingProcess.value = true
  try {
    const response = await createOne('/sys/processes', {
      processName,
      processType: Number(processCreateForm.processType || 2),
      processStage: Number(processCreateForm.processType || 2),
      processDesc: processCreateForm.processDesc || '',
      basePrice: Number(processCreateForm.basePrice || 0),
      difficultyRate: Number(processCreateForm.difficultyRate ?? 1),
      stdMinute: Number(processCreateForm.stdMinute || 0),
      isKey: 0, sortNo: 0, status: 1
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '新增工序失败')
    const created = response.data?.data
    try {
      processes.value = await loadLookupData('processes')
    } catch (reloadError) {
      // 新增已经成功时，即使主档刷新失败也先把返回记录并入本地，避免重复新增。
      if (created) processes.value = [...processes.value, created]
    }
    const selected = processes.value.find(item => Number(item.id) === Number(created?.id)) || created
    if (!selected) throw new Error('工序已新增，但未能加载工序主档')
    processPickerCurrent.value = selected
    confirmProcessPicker()
    resetProcessCreateForm()
    ElMessage.success('工序已新增并回填')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '新增工序失败')
  } finally {
    creatingProcess.value = false
  }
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
        processStage: Number(row.processStage || row.processType || 2), processDesc: row.processDesc || '',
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
    // 保存成功后按“顺序”列重排，新增行从临时首行回到它自己的序号位置。
    processRows.value = (response.data?.data || []).map(row => ({
      id: row.id, processId: row.processId, processName: row.processName,
      processType: processTypeOf(row.processId, row.processType),
      processStage: Number(row.processStage || processTypeOf(row.processId, row.processType)),
      processDesc: row.processDesc || '',
      seqNo: Number(row.seqNo || 1), stdMinute: Number(row.stdMinute || 0),
      piecePrice: Number(row.piecePrice || 0), difficultyRate: Number(row.difficultyRate || 1),
      isOutsource: Number(row.isOutsource || 0), remark: row.remark || ''
    })).sort((a, b) => a.seqNo - b.seqNo)
    form.techDesc = buildProcessTechSummary(processRows.value)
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
        lossRate: Number(form.materialLossRate || 0), isMain: Number(row.isMain || 0),
        processStage: Number(row.processStage || (Number(row.isMain || 0) === 1 ? 1 : 2)),
        seqNo: i + 1, remark: row.remark || ''
      }
      if (row.id) await updateOne('/sys/style-materials', row.id, payload)
      else await createOne('/sys/style-materials', payload)
    }
    ElMessage.success('用料已保存')
    const response = await listStyleMaterials(styleId.value)
    // 保存时按表格显示顺序重编号 seq_no，保存后按顺序号重排，保证新增行落在它显示的位置。
    materialRows.value = (response.data?.data || []).map(row => ({
      id: row.id, materialId: row.materialId,
      materialCode: materialCodeOf(row.materialId), materialName: materialNameOf(row.materialId),
      part: row.part || '整件', unit: row.unit || '米',
      unitConsume: Number(row.unitConsume || 0), lossRate: Number(row.lossRate || 0),
      isMain: Number(row.isMain || 0), processStage: Number(row.processStage || (Number(row.isMain || 0) === 1 ? 1 : 2)),
      seqNo: Number(row.seqNo || 0), remark: row.remark || ''
    })).sort((a, b) => a.seqNo - b.seqNo)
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
  const maxSeq = materialRows.value.reduce((max, row) => Math.max(max, Number(row.seqNo || 0)), 0)
  return {
    id: null, materialId: material.id, materialCode: material.matCode || '',
    materialName: material.matName || '', part: '整件', unit: material.unit || '米',
    unitConsume: exists ? 0 : 1, lossRate: Number(form.materialLossRate || 0.05),
    isMain: Number(material.category) === 1 ? 1 : 0,
    processStage: Number(material.category) === 1 ? 1 : Number(material.category) === 3 ? 5 : 2,
    seqNo: maxSeq + 1, remark: '', _isNew: true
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
  const added = []
  selected.forEach(material => {
    const existing = materialRows.value.find(row => Number(row.materialId) === Number(material.id))
    if (existing) { ElMessage.warning(`${material.matName || material.matCode} 已在用料表中，未重复添加`); return }
    added.push(buildMaterialRow(material))
  })
  // 批量新增时整批插到首行（保持勾选顺序），未保存标记帮用户认出刚加的行。
  if (added.length) {
    materialRows.value = [...added, ...materialRows.value]
    ElMessage.success(`已加入首行 ${added.length} 行，保存后按顺序号排列`)
  }
  pickerVisible.value = false
}

function goBack() {
  router.push({ path: '/basic', query: { tab: 'styles' } })
}

onMounted(load)
</script>

<style scoped>
.style-detail{padding-bottom:32px}
.sticky-action-bar{position:sticky;top:0;z-index:30;display:flex;justify-content:flex-end;align-items:center;gap:8px;flex-wrap:wrap;margin:0 0 12px;padding:10px 14px;border:1px solid #e4e7ed;border-radius:10px;background:rgba(255,255,255,.97);box-shadow:0 2px 10px rgba(31,58,95,.08)}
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
.detail-grid-3 :deep(.el-form-item__label){justify-content:flex-end}
.money-readonly{height:32px;line-height:32px;padding:0 12px;background:#f5f7fa;border:1px solid #e4e7ed;border-radius:4px;color:#1f3a5f;font-weight:600;width:100%}
.material-row-cost{font-weight:600;color:#1f3a5f}
.material-cost-footer{display:flex;align-items:center;gap:10px;justify-content:flex-end;flex-wrap:wrap;margin-top:12px;padding:10px 14px;background:#f7f9fc;border:1px solid #e4e7ed;border-radius:8px}
.material-cost-label{color:#4b5563;font-size:13px}
.material-cost-value{font-size:18px;font-weight:700;color:#1f3a5f}
.material-cost-formula{color:#98a2b3;font-size:12px}
.cost-total{background:#eef4ff;border-color:#c6d8ff;color:#1d4ed8}
.picker-toolbar{display:flex;align-items:center;gap:12px;margin-bottom:10px;flex-wrap:wrap}
.picker-tip{color:#909399;font-size:12px}
.process-create-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 18px}
.process-desc-cell{display:flex;align-items:center;gap:8px;min-height:28px;cursor:pointer;color:#52657c}.process-desc-cell>span{flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.process-desc-cell>span.is-empty{color:#a8abb2}.tech-desc-tip{color:#909399;font-size:12px;line-height:1.5}
.row-index{display:flex;align-items:center;justify-content:center;gap:6px}
.row-index>span{color:#98a2b3;min-width:14px;text-align:right}
/* 未保存的新行：整行浅黄底，配合首列“未保存”标签，避免新增后找不到是哪一行。 */
:deep(.el-table__row.is-new-row>td.el-table__cell){background:#fff7e0!important}
@media(max-width:680px){.process-create-grid{grid-template-columns:1fr}}
@media(max-width:1050px){.detail-grid-3{grid-template-columns:repeat(2,minmax(0,1fr))}.detail-section-heading{flex-direction:column}.section-actions{width:100%}}
@media(max-width:680px){.detail-grid-3{grid-template-columns:1fr}}
</style>
