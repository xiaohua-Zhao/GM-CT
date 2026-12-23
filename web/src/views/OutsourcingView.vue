<template>
  <section class="workspace-page">
    <div class="page-heading">
      <div>
        <h1 class="page-title">委外受托加工</h1>
        <p class="page-desc">委外加工管理外发成品、送出材料与回货；受托加工管理客户来料、加工工序单价与成品交付，并联动仓库与财务流水。</p>
      </div>
      <div class="page-actions">
        <el-button @click="loadList">刷新</el-button>
        <el-button type="primary" @click="openCreate">新增{{ activeTab === 'out' ? '委外加工' : '受托加工' }}</el-button>
      </div>
    </div>

    <div class="workspace-tabs">
      <button type="button" class="workspace-tab" :class="{ active: activeTab === 'out' }" @click="switchTab('out')">委外加工</button>
      <button type="button" class="workspace-tab" :class="{ active: activeTab === 'in' }" @click="switchTab('in')">受托加工</button>
    </div>

    <section class="content-panel detail-section">
      <div class="section-heading">
        <div class="filter-row">
          <el-input v-model="keyword" clearable placeholder="搜索单号 / 加工厂或委托单位 / 款式" style="width:280px" @keyup.enter="loadList" />
          <el-select v-model="statusFilter" clearable placeholder="全部状态" style="width:150px">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-button type="primary" plain @click="loadList">查询</el-button>
        </div>
        <span class="picker-tip">共 {{ rows.length }} 条</span>
      </div>

      <el-table v-if="activeTab === 'out'" v-loading="loading" :data="rows" border empty-text="暂无委外加工单">
        <el-table-column label="委外单号" width="150">
          <template #default="{ row }"><el-button link type="primary" @click="goDetail(row)">{{ row.outNo }}</el-button></template>
        </el-table-column>
        <el-table-column prop="supplierName" label="加工厂" min-width="140" show-overflow-tooltip />
        <el-table-column prop="orderNo" label="来源订单" width="130" />
        <el-table-column prop="styleName" label="款式/成品" min-width="130" show-overflow-tooltip />
        <el-table-column prop="qtyOut" label="发出数量" width="90" />
        <el-table-column prop="qtyBack" label="回货数量" width="90" />
        <el-table-column label="加工单价" width="100"><template #default="{ row }">{{ money(row.price) }}</template></el-table-column>
        <el-table-column label="加工金额" width="110"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column prop="sendDate" label="发出日期" width="105" />
        <el-table-column label="状态" width="95">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openReceive(row)">回货登记</el-button>
            <el-button link @click="goDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-table v-else v-loading="loading" :data="rows" border empty-text="暂无受托加工单">
        <el-table-column label="受托单号" width="150">
          <template #default="{ row }"><el-button link type="primary" @click="goDetail(row)">{{ row.inNo }}</el-button></template>
        </el-table-column>
        <el-table-column prop="unitName" label="委托单位" min-width="140" show-overflow-tooltip />
        <el-table-column prop="clientNo" label="客户单号" width="130" />
        <el-table-column prop="styleName" label="加工款式" min-width="130" show-overflow-tooltip />
        <el-table-column prop="qtyIn" label="受托数量" width="90" />
        <el-table-column prop="qtyDelivered" label="已交付" width="90" />
        <el-table-column label="加工金额" width="110"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column prop="receiveDate" label="接单日期" width="105" />
        <el-table-column prop="deliverDatePlan" label="约定交付" width="105" />
        <el-table-column label="状态" width="95">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDeliver(row)">交付登记</el-button>
            <el-button link @click="goDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <!-- 新增委外加工 -->
    <el-dialog v-model="outDialog" title="新增委外加工" width="1080px" destroy-on-close>
      <el-form label-position="top">
        <div class="grid3">
          <el-form-item label="外协加工厂" required>
            <el-select v-model="outForm.supplierId" filterable placeholder="请选择加工厂" style="width:100%">
              <el-option v-for="s in suppliers" :key="s.id" :label="[s.supCode, s.supName].filter(Boolean).join(' · ')" :value="s.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="来源订单号"><el-input v-model="outForm.orderNo" placeholder="选填，如 OD2026..." /></el-form-item>
          <el-form-item label="发出日期"><el-date-picker v-model="outForm.sendDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="预计回货日"><el-date-picker v-model="outForm.expectBackDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="备注" class="wide"><el-input v-model="outForm.remark" placeholder="特殊工艺、交期等说明" /></el-form-item>
        </div>
      </el-form>

      <div class="section-heading">
        <strong>外发加工成品/半成品</strong>
        <el-button size="small" type="primary" plain @click="outForm.items.push(newOutItem())">新增一行</el-button>
      </div>
      <el-table :data="outForm.items" border size="small">
        <el-table-column label="款式" min-width="180">
          <template #default="{ row }">
            <el-select v-model="row.styleId" filterable clearable placeholder="选择款式" style="width:100%" @change="id => onOutStyleChange(row, id)">
              <el-option v-for="s in styles" :key="s.id" :label="[s.styleCode, s.styleName].filter(Boolean).join(' ')" :value="s.id" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="成品名称" min-width="130"><template #default="{ row }"><el-input v-model="row.itemName" placeholder="名称" /></template></el-table-column>
        <el-table-column label="颜色" width="85"><template #default="{ row }"><el-input v-model="row.color" /></template></el-table-column>
        <el-table-column label="尺码" width="75"><template #default="{ row }"><el-input v-model="row.size" /></template></el-table-column>
        <el-table-column label="加工范围（行级）" min-width="170"><template #default="{ row }"><el-input v-model="row.processScope" placeholder="如：挂里、上袖、整烫" /></template></el-table-column>
        <el-table-column label="数量" width="105"><template #default="{ row }"><el-input-number v-model="row.qty" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="加工单价" width="105"><template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="4" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" :disabled="outForm.items.length === 1" @click="outForm.items.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>

      <div class="section-heading" style="margin-top:16px">
        <strong>送出材料明细</strong>
        <el-button size="small" type="primary" plain @click="outForm.materials.push(newOutMaterial())">新增材料</el-button>
      </div>
      <el-table :data="outForm.materials" border size="small" empty-text="可先保存单据，后续补录送料明细">
        <el-table-column label="物料" min-width="190">
          <template #default="{ row }">
            <el-select v-model="row.materialId" filterable clearable placeholder="选择物料" style="width:100%" @change="id => onMaterialPick(row, id)">
              <el-option v-for="m in materials" :key="m.id" :label="[m.matCode, m.matName].filter(Boolean).join(' ')" :value="m.id" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="编码" width="105"><template #default="{ row }"><el-input v-model="row.materialCode" /></template></el-table-column>
        <el-table-column label="名称" min-width="120"><template #default="{ row }"><el-input v-model="row.materialName" /></template></el-table-column>
        <el-table-column label="规格/颜色" min-width="125"><template #default="{ row }"><el-input v-model="row.spec" /></template></el-table-column>
        <el-table-column label="单位" width="70"><template #default="{ row }"><el-input v-model="row.unit" /></template></el-table-column>
        <el-table-column label="送出数量" width="105"><template #default="{ row }"><el-input-number v-model="row.qtyOut" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="损耗率(%)" width="100"><template #default="{ row }"><el-input-number v-model="row.lossRate" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" @click="outForm.materials.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="outDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitOut">保存并进入详情</el-button>
      </template>
    </el-dialog>

    <!-- 新增受托加工 -->
    <el-dialog v-model="inDialog" title="新增受托加工" width="1120px" destroy-on-close>
      <el-form label-position="top">
        <div class="grid3">
          <el-form-item label="委托单位" required>
            <el-select v-model="inForm.unitId" filterable placeholder="请选择客户单位" style="width:100%">
              <el-option v-for="u in units" :key="u.id" :label="[u.unitCode, u.unitName].filter(Boolean).join(' · ')" :value="u.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="客户委托单号"><el-input v-model="inForm.clientNo" placeholder="选填" /></el-form-item>
          <el-form-item label="款式">
            <el-select v-model="inForm.styleId" filterable clearable placeholder="选择款式" style="width:100%" @change="onInStyleChange">
              <el-option v-for="s in styles" :key="s.id" :label="[s.styleCode, s.styleName].filter(Boolean).join(' ')" :value="s.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="来料方式">
            <el-select v-model="inForm.materialSource" style="width:100%">
              <el-option label="客供料" :value="1" /><el-option label="我方采购" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item label="接单日期"><el-date-picker v-model="inForm.receiveDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="约定交付日"><el-date-picker v-model="inForm.deliverDatePlan" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item label="备注" class="wide2"><el-input v-model="inForm.remark" /></el-form-item>
        </div>
      </el-form>

      <div class="section-heading">
        <strong>加工成品明细</strong>
        <el-button size="small" type="primary" plain @click="inForm.items.push(newInItem())">新增一行</el-button>
      </div>
      <el-table :data="inForm.items" border size="small">
        <el-table-column label="款式" min-width="175">
          <template #default="{ row }">
            <el-select v-model="row.styleId" filterable clearable placeholder="选择款式" style="width:100%" @change="id => onInItemStyle(row, id)">
              <el-option v-for="s in styles" :key="s.id" :label="[s.styleCode, s.styleName].filter(Boolean).join(' ')" :value="s.id" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="成品名称" min-width="120"><template #default="{ row }"><el-input v-model="row.itemName" /></template></el-table-column>
        <el-table-column label="颜色" width="80"><template #default="{ row }"><el-input v-model="row.color" /></template></el-table-column>
        <el-table-column label="尺码" width="70"><template #default="{ row }"><el-input v-model="row.size" /></template></el-table-column>
        <el-table-column label="加工范围" min-width="150"><template #default="{ row }"><el-input v-model="row.processScope" /></template></el-table-column>
        <el-table-column label="数量" width="100"><template #default="{ row }"><el-input-number v-model="row.qty" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" :disabled="inForm.items.length === 1" @click="inForm.items.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>

      <div class="section-heading" style="margin-top:16px">
        <strong>客户来料明细</strong>
        <el-button size="small" type="primary" plain @click="inForm.materials.push(newInMaterial())">新增来料</el-button>
      </div>
      <el-table :data="inForm.materials" border size="small" empty-text="可先保存单据，后续登记来料">
        <el-table-column label="来料" min-width="180">
          <template #default="{ row }">
            <el-select v-model="row.materialId" filterable clearable placeholder="选择物料" style="width:100%" @change="id => onMaterialPick(row, id)">
              <el-option v-for="m in materials" :key="m.id" :label="[m.matCode, m.matName].filter(Boolean).join(' ')" :value="m.id" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="来料编码" width="105"><template #default="{ row }"><el-input v-model="row.materialCode" /></template></el-table-column>
        <el-table-column label="名称" min-width="110"><template #default="{ row }"><el-input v-model="row.materialName" /></template></el-table-column>
        <el-table-column label="规格/颜色" min-width="115"><template #default="{ row }"><el-input v-model="row.spec" /></template></el-table-column>
        <el-table-column label="单位" width="65"><template #default="{ row }"><el-input v-model="row.unit" /></template></el-table-column>
        <el-table-column label="收到数量" width="100"><template #default="{ row }"><el-input-number v-model="row.qtyReceived" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="定额耗用" width="100"><template #default="{ row }"><el-input-number v-model="row.quotaUse" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="损耗率(%)" width="95"><template #default="{ row }"><el-input-number v-model="row.lossRate" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" @click="inForm.materials.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>

      <div class="section-heading" style="margin-top:16px">
        <strong>加工工序及单价</strong>
        <el-button size="small" type="primary" plain @click="inForm.processes.push(newInProcess())">新增工序</el-button>
      </div>
      <el-table :data="inForm.processes" border size="small">
        <el-table-column label="工序" min-width="180">
          <template #default="{ row }">
            <el-select v-model="row.processName" filterable allow-create default-first-option placeholder="选择或输入工序" style="width:100%" @change="name => onProcessPick(row, name)">
              <el-option v-for="p in processes" :key="p.id" :label="p.processName" :value="p.processName" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column label="加工数量" width="115"><template #default="{ row }"><el-input-number v-model="row.qty" :min="0" :precision="2" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="工序单价" width="115"><template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="4" :controls="false" style="width:100%" /></template></el-table-column>
        <el-table-column label="金额" width="105"><template #default="{ row }">{{ money(Number(row.qty || 0) * Number(row.price || 0)) }}</template></el-table-column>
        <el-table-column width="55"><template #default="{ $index }"><el-button link type="danger" :disabled="inForm.processes.length === 1" @click="inForm.processes.splice($index, 1)">删</el-button></template></el-table-column>
      </el-table>
      <div class="arrive-summary">工序金额合计 <b>{{ money(processTotal) }}</b></div>
      <template #footer>
        <el-button @click="inDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitIn">保存并进入详情</el-button>
      </template>
    </el-dialog>

    <!-- 回货 / 交付登记 -->
    <el-dialog v-model="receiveDialog" :title="activeTab === 'out' ? '委外回货登记' : '受托成品交付登记'" width="480px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="单据"><el-input :model-value="receiveTargetNo" disabled /></el-form-item>
        <el-form-item label="本次数量" required><el-input-number v-model="receiveForm.qty" :min="0.01" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="业务日期"><el-date-picker v-model="receiveForm.date" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="receiveForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="receiveDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReceive">确认登记</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { loadLookupData } from '../api/lookups'
import {
  createInOrder, createOutOrder, deliverInOrder, listInOrders, listOutOrders, receiveOutOrder
} from '../api/outsourcing'

const router = useRouter()
const activeTab = ref('out')
const keyword = ref('')
const statusFilter = ref(null)
const loading = ref(false)
const saving = ref(false)
const rows = ref([])

const suppliers = ref([])
const styles = ref([])
const materials = ref([])
const units = ref([])
const processes = ref([])

const outDialog = ref(false)
const inDialog = ref(false)
const receiveDialog = ref(false)
const receiveTarget = ref(null)
const receiveTargetNo = ref('')
const receiveForm = reactive({ qty: 0, date: today(), remark: '' })

const OUT_STATUS = { 1: '待发出', 2: '已发出', 3: '加工中', 4: '已回货', 5: '结算完成', 6: '取消' }
const IN_STATUS = { 1: '待接单', 2: '已接单', 3: '生产中', 4: '已交付', 5: '结算完成', 6: '取消' }

const statusOptions = computed(() => Object.entries(activeTab.value === 'out' ? OUT_STATUS : IN_STATUS)
  .map(([value, label]) => ({ value: Number(value), label })))
const processTotal = computed(() => (inForm.processes || []).reduce((sum, p) => sum + Number(p.qty || 0) * Number(p.price || 0), 0))

const outForm = reactive({ supplierId: null, orderNo: '', sendDate: today(), expectBackDate: '', remark: '', items: [newOutItem()], materials: [] })
const inForm = reactive({
  unitId: null, clientNo: '', styleId: null, styleName: '', materialSource: 1,
  receiveDate: today(), deliverDatePlan: '', remark: '', items: [newInItem()], materials: [], processes: [newInProcess()]
})

function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
function newOutItem() { return { styleId: null, itemName: '', styleCode: '', color: '', size: '', processScope: '', qty: 1, price: 0 } }
function newOutMaterial() { return { materialId: null, materialCode: '', materialName: '', spec: '', unit: '', qtyOut: 0, lossRate: 0, remark: '' } }
function newInItem() { return { styleId: null, itemName: '', styleCode: '', color: '', size: '', processScope: '', qty: 1, price: 0 } }
function newInMaterial() { return { materialId: null, materialCode: '', materialName: '', spec: '', unit: '', qtyReceived: 0, quotaUse: 0, lossRate: 0, remark: '' } }
function newInProcess() { return { processName: '', qty: 1, price: 0, remark: '' } }

function money(value) { return Number(value || 0).toFixed(2) }
function statusLabel(status) { return (activeTab.value === 'out' ? OUT_STATUS : IN_STATUS)[status] || status || '—' }
function statusTag(status) {
  const map = { 1: 'info', 2: 'warning', 3: 'primary', 4: 'success', 5: 'success', 6: 'info' }
  return map[Number(status)] || 'info'
}

function switchTab(tab) {
  activeTab.value = tab
  statusFilter.value = null
  loadList()
}

async function loadList() {
  loading.value = true
  try {
    const params = { keyword: keyword.value || undefined, status: statusFilter.value ?? undefined }
    const response = activeTab.value === 'out' ? await listOutOrders(params) : await listInOrders(params)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载失败')
    rows.value = response.data.data || []
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function goDetail(row) {
  if (activeTab.value === 'out') router.push('/outsourcing/out/' + row.id)
  else router.push('/outsourcing/in/' + row.id)
}

function openCreate() {
  if (activeTab.value === 'out') {
    Object.assign(outForm, { supplierId: null, orderNo: '', sendDate: today(), expectBackDate: '', remark: '', items: [newOutItem()], materials: [] })
    outDialog.value = true
  } else {
    Object.assign(inForm, {
      unitId: null, clientNo: '', styleId: null, styleName: '', materialSource: 1,
      receiveDate: today(), deliverDatePlan: '', remark: '', items: [newInItem()], materials: [], processes: [newInProcess()]
    })
    inDialog.value = true
  }
}

function onOutStyleChange(row, id) {
  const style = styles.value.find(s => s.id === id)
  if (style) { row.itemName = style.styleName; row.styleCode = style.styleCode }
}
function onInStyleChange(id) {
  const style = styles.value.find(s => s.id === id)
  inForm.styleName = style ? style.styleName : ''
  if (inForm.items[0] && !inForm.items[0].styleId && !inForm.items[0].itemName) {
    inForm.items[0].styleId = id
    onInItemStyle(inForm.items[0], id)
  }
}
function onInItemStyle(row, id) {
  const style = styles.value.find(s => s.id === id)
  if (style) { row.itemName = style.styleName; row.styleCode = style.styleCode }
}
function onMaterialPick(row, id) {
  const material = materials.value.find(m => m.id === id)
  if (!material) return
  row.materialCode = material.matCode
  row.materialName = material.matName
  row.spec = [material.spec, material.color].filter(Boolean).join(' / ')
  row.unit = material.unit
}
function onProcessPick(row, name) {
  const process = processes.value.find(p => p.processName === name)
  if (process && process.basePrice != null) row.price = Number(process.basePrice)
}

async function submitOut() {
  if (!outForm.supplierId) return ElMessage.warning('请选择外协加工厂')
  if (!outForm.items.length || outForm.items.some(item => Number(item.qty) <= 0)) return ElMessage.warning('请填写外发数量')
  if (outForm.items.some(item => !item.itemName && !item.styleId)) return ElMessage.warning('外发明细请填写成品名称或选择款式')
  saving.value = true
  try {
    const response = await createOutOrder({ ...outForm })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success('委外单创建成功')
    outDialog.value = false
    router.push('/outsourcing/out/' + response.data.data.id)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '保存失败')
  } finally { saving.value = false }
}

async function submitIn() {
  if (!inForm.unitId) return ElMessage.warning('请选择委托单位')
  if (!inForm.items.length || inForm.items.some(item => Number(item.qty) <= 0)) return ElMessage.warning('请填写加工成品数量')
  if (!inForm.processes.length || inForm.processes.some(p => !p.processName || Number(p.qty) <= 0)) return ElMessage.warning('请填写加工工序、数量')
  saving.value = true
  try {
    const response = await createInOrder({ ...inForm })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '保存失败')
    ElMessage.success('受托单创建成功')
    inDialog.value = false
    router.push('/outsourcing/in/' + response.data.data.id)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '保存失败')
  } finally { saving.value = false }
}

function openReceive(row) {
  receiveTarget.value = row
  receiveTargetNo.value = activeTab.value === 'out' ? row.outNo : row.inNo
  Object.assign(receiveForm, { qty: 0, date: today(), remark: '' })
  receiveDialog.value = true
}

async function submitReceive() {
  if (Number(receiveForm.qty) <= 0) return ElMessage.warning('请输入本次数量')
  saving.value = true
  try {
    const payload = { qty: receiveForm.qty, date: receiveForm.date, remark: receiveForm.remark }
    const response = activeTab.value === 'out'
      ? await receiveOutOrder(receiveTarget.value.id, payload)
      : await deliverInOrder(receiveTarget.value.id, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '登记失败')
    ElMessage.success('登记成功')
    receiveDialog.value = false
    loadList()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '登记失败')
  } finally { saving.value = false }
}

onMounted(async () => {
  try {
    const [sup, sty, mat, uni, pro] = await Promise.all([
      loadLookupData('suppliers'), loadLookupData('styles'), loadLookupData('materials'),
      loadLookupData('units'), loadLookupData('processes')
    ])
    suppliers.value = sup || []
    styles.value = sty || []
    materials.value = mat || []
    units.value = uni || []
    processes.value = pro || []
  } catch { /* 基础资料加载失败不阻塞列表 */ }
  loadList()
})
</script>