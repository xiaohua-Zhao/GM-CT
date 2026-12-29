<template>
  <section class="purchase-detail-page" v-loading="loading">
    <div class="page-heading">
      <div>
        <p class="page-breadcrumb">外部加工 / {{ isOut ? '委外加工详情' : '受托加工详情' }}</p>
        <h1 class="page-title">{{ orderNo || (isOut ? '委外加工详情' : '受托加工详情') }}
          <el-tag v-if="order.status != null" :type="statusTag(order.status)" size="small" style="margin-left:10px">{{ statusLabel(order.status) }}</el-tag>
        </h1>
        <p class="page-desc">{{ isOut
          ? '查看外发成品与行级加工范围、送出材料、回货与收发记录，仓库出入库单据和财务流水只读联动。'
          : '查看客户来料结余、加工成品与工序单价、交付记录，仓库出入库单据和财务流水只读联动。' }}</p>
      </div>
      <div class="page-actions">
        <el-button @click="router.push('/outsourcing')">返回列表</el-button>
        <el-button @click="load">刷新</el-button>
        <template v-if="isOut">
          <el-button type="primary" @click="openReceive">回货登记</el-button>
          <el-button type="success" plain @click="openWarehouse(1, '委外发料出库')">仓库发料出库</el-button>
          <el-button plain @click="openWarehouse(3, '委外补料出库')">仓库补料出库</el-button>
          <el-button type="warning" plain @click="openWarehouse(2, '委外回货入库')">仓库回货入库</el-button>
        </template>
        <template v-else>
          <el-button type="primary" @click="openDeliver">成品交付登记</el-button>
          <el-button type="success" plain @click="openWarehouse(1, '客户来料入库')">客户来料入库</el-button>
          <el-button plain @click="openWarehouse(2, '追加来料入库')">追加来料入库</el-button>
          <el-button plain @click="openWarehouse(4, '受托生产领料出库')">生产领料出库</el-button>
          <el-button type="warning" plain @click="openWarehouse(3, '受托成品交付出库')">成品交付出库</el-button>
        </template>
      </div>
    </div>

    <section v-if="Number(order.status) !== 6" class="content-panel detail-section">
      <el-steps :active="stepActive" align-center finish-status="success">
        <el-step v-for="label in stepLabels" :key="label" :title="label" />
      </el-steps>
    </section>

    <section class="content-panel detail-section">
      <div class="detail-title"><span>01</span><div><strong>基础信息</strong><small>{{ isOut ? '委外单、加工厂与回货进度' : '受托单、委托单位与交付进度' }}</small></div></div>
      <el-descriptions v-if="isOut" :column="3" border>
        <el-descriptions-item label="委外单号">{{ order.outNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="外协加工厂">{{ order.supplierName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ order.supplierContact || '—' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ order.supplierPhone || '—' }}</el-descriptions-item>
        <el-descriptions-item label="供应商地址">{{ order.supplierAddress || '—' }}</el-descriptions-item>
        <el-descriptions-item label="来源订单">{{ order.orderNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="发出数量">{{ order.qtyOut ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="累计回货">{{ order.qtyBack ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="加工金额">{{ money(order.amount) }}</el-descriptions-item>
        <el-descriptions-item label="发出日期">{{ order.sendDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="预计回货日">{{ order.expectBackDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="实际回货日">{{ order.backDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="3">{{ order.remark || '—' }}</el-descriptions-item>
      </el-descriptions>
      <el-descriptions v-else :column="3" border>
        <el-descriptions-item label="受托单号">{{ order.inNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="委托单位">{{ order.unitName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ order.unitContact || '—' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ order.unitPhone || '—' }}</el-descriptions-item>
        <el-descriptions-item label="客户地址">{{ order.unitAddress || '—' }}</el-descriptions-item>
        <el-descriptions-item label="客户单号">{{ order.clientNo || '—' }}</el-descriptions-item>
        <el-descriptions-item label="加工款式">{{ order.styleName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="来料方式">{{ Number(order.materialSource) === 2 ? '我方采购' : '客供料' }}</el-descriptions-item>
        <el-descriptions-item label="受托数量">{{ order.qtyIn ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="累计交付">{{ order.qtyDelivered ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="加工金额">{{ money(order.amount) }}</el-descriptions-item>
        <el-descriptions-item label="接单日期">{{ order.receiveDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="约定交付日">{{ order.deliverDatePlan || '—' }}</el-descriptions-item>
        <el-descriptions-item label="实际交付日">{{ order.deliverDateAct || '—' }}</el-descriptions-item>
        <el-descriptions-item label="备注">{{ order.remark || '—' }}</el-descriptions-item>
      </el-descriptions>
    </section>

    <!-- 委外：送出材料 -->
    <section v-if="isOut" class="content-panel detail-section">
      <div class="detail-title"><span>02</span><div><strong>送出材料明细</strong><small>发往外协加工厂的材料、损耗率与退回/结余</small></div></div>
      <el-table :data="detail.materials || []" border empty-text="暂无送出材料">
        <el-table-column prop="materialCode" label="材料编码" width="120" />
        <el-table-column prop="materialName" label="材料名称" min-width="150" />
        <el-table-column prop="spec" label="规格/颜色" min-width="140" />
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column prop="qtyOut" label="送出数量" width="100" />
        <el-table-column label="损耗率" width="90"><template #default="{ row }">{{ row.lossRate ?? 0 }}%</template></el-table-column>
        <el-table-column prop="qtyReturn" label="退回/结余" width="100" />
        <el-table-column prop="remark" label="备注" min-width="130" show-overflow-tooltip />
      </el-table>
    </section>

    <!-- 委外：外发成品 -->
    <section v-if="isOut" class="content-panel detail-section">
      <div class="detail-title"><span>03</span><div><strong>外发加工成品/半成品明细</strong><small>加工范围按明细行维护，不同款/规格可不同</small></div></div>
      <el-table :data="detail.items || []" border empty-text="暂无明细">
        <el-table-column label="款式/成品" min-width="150"><template #default="{ row }">{{ row.itemName || row.styleName || '—' }}</template></el-table-column>
        <el-table-column prop="color" label="颜色" width="90" />
        <el-table-column prop="size" label="尺码" width="80" />
        <el-table-column prop="processScope" label="加工范围" min-width="190" />
        <el-table-column prop="qty" label="发出数量" width="95" />
        <el-table-column prop="qtyBack" label="回货数量" width="95" />
        <el-table-column label="单价" width="95"><template #default="{ row }">{{ Number(row.price || 0).toFixed(4) }}</template></el-table-column>
        <el-table-column label="金额" width="105"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
      </el-table>
    </section>

    <!-- 受托：加工成品 / 来料 / 工序 -->
    <template v-if="!isOut">
      <section class="content-panel detail-section">
        <div class="detail-title"><span>02</span><div><strong>客户来料明细</strong><small>来料收到、定额耗用、已领用与结余</small></div></div>
        <el-table :data="detail.materials || []" border empty-text="暂无客户来料">
          <el-table-column prop="materialCode" label="来料编码" width="120" />
          <el-table-column prop="materialName" label="来料名称" min-width="150" />
          <el-table-column prop="spec" label="规格/颜色" min-width="140" />
          <el-table-column prop="unit" label="单位" width="70" />
          <el-table-column prop="qtyReceived" label="收到数量" width="100" />
          <el-table-column prop="quotaUse" label="定额耗用" width="100" />
          <el-table-column label="损耗率" width="85"><template #default="{ row }">{{ row.lossRate ?? 0 }}%</template></el-table-column>
          <el-table-column prop="qtyUsed" label="已领用" width="90" />
          <el-table-column label="结余" width="90"><template #default="{ row }">{{ Number(row.qtyReceived || 0) - Number(row.qtyUsed || 0) }}</template></el-table-column>
          <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
        </el-table>
      </section>

      <section class="content-panel detail-section">
        <div class="detail-title"><span>03</span><div><strong>加工成品明细</strong><small>受托加工款式、数量与行级加工范围</small></div></div>
        <el-table :data="detail.items || []" border empty-text="暂无加工成品">
          <el-table-column label="款式/成品" min-width="150"><template #default="{ row }">{{ row.itemName || row.styleName || '—' }}</template></el-table-column>
          <el-table-column prop="color" label="颜色" width="90" />
          <el-table-column prop="size" label="尺码" width="80" />
          <el-table-column prop="processScope" label="加工范围" min-width="190" />
          <el-table-column prop="qty" label="加工数量" width="95" />
          <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
        </el-table>
      </section>

      <section class="content-panel detail-section">
        <div class="detail-title"><span>04</span><div><strong>加工工序及单价</strong><small>工序金额自动合计</small></div></div>
        <el-table :data="detail.processes || []" border empty-text="暂无工序明细">
          <el-table-column prop="seqNo" label="序号" width="70" />
          <el-table-column prop="processName" label="工序名称" min-width="160" />
          <el-table-column prop="qty" label="加工数量" width="100" />
          <el-table-column label="工序单价" width="110"><template #default="{ row }">{{ Number(row.price || 0).toFixed(4) }}</template></el-table-column>
          <el-table-column label="金额" width="110"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
          <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        </el-table>
        <div class="arrive-summary">工序金额合计 <b>{{ money(processTotal) }}</b></div>
      </section>
    </template>

    <section class="content-panel detail-section">
      <div class="detail-title"><span>{{ isOut ? '04' : '05' }}</span><div><strong>收发记录</strong><small>{{ isOut ? '发料、补料、回货登记记录' : '来料收货、追加来料、成品交付与生产领料记录' }}</small></div></div>
      <el-table :data="detail.records || []" border empty-text="暂无记录">
        <el-table-column prop="recordDate" label="日期" width="110" />
        <el-table-column label="类型" width="120"><template #default="{ row }">{{ recordLabel(row.recordType) }}</template></el-table-column>
        <el-table-column prop="qty" label="数量" width="100" />
        <el-table-column prop="warehouseName" label="关联仓库" width="140" />
        <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="detail-title"><span>{{ isOut ? '05' : '06' }}</span><div><strong>仓库联动单据</strong><small>由本单发料/来料/交付动作生成的出入库记录，已记账后扣减或增加库存</small></div></div>
      <el-table :data="detail.warehouseDocs || []" border empty-text="暂无仓库出入库单据">
        <el-table-column prop="flowNo" label="出入库单号" width="155" />
        <el-table-column label="方向" width="75"><template #default="{ row }">{{ Number(row.direction) === 1 ? '入库' : '出库' }}</template></el-table-column>
        <el-table-column label="物品类型" width="85"><template #default="{ row }">{{ Number(row.itemType) === 2 ? '成品' : '材料' }}</template></el-table-column>
        <el-table-column prop="itemCode" label="物品编码" width="115" />
        <el-table-column prop="itemName" label="物品名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="color" label="颜色" width="80" />
        <el-table-column prop="size" label="尺码" width="70" />
        <el-table-column prop="qty" label="数量" width="85" />
        <el-table-column prop="unit" label="单位" width="65" />
        <el-table-column prop="flowDate" label="业务日期" width="105" />
        <el-table-column label="状态" width="85"><template #default="{ row }"><el-tag size="small" :type="flowStatusTag(row.status)">{{ flowStatusLabel(row.status) }}</el-tag></template></el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
      </el-table>
    </section>

    <section class="content-panel detail-section">
      <div class="detail-title"><span>{{ isOut ? '06' : '07' }}</span><div><strong>财务收付款流水（只读）</strong><small>仅展示财务侧已关联到本单的往来流水，不展示账户金额、不可在此收付款</small></div></div>
      <el-table :data="detail.financeFlows || []" border empty-text="暂无财务流水">
        <el-table-column prop="flowNo" label="流水号" width="155" />
        <el-table-column label="业务类型" width="105"><template #default="{ row }">{{ flowTypeLabel(row.flowType) }}</template></el-table-column>
        <el-table-column prop="bizDate" label="业务日期" width="110" />
        <el-table-column label="金额" width="115"><template #default="{ row }">{{ money(row.amount) }}</template></el-table-column>
        <el-table-column label="状态" width="85"><template #default="{ row }"><el-tag size="small" :type="finStatusTag(row.status)">{{ finStatusLabel(row.status) }}</el-tag></template></el-table-column>
        <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
      </el-table>
    </section>

    <!-- 回货 / 交付 -->
    <el-dialog v-model="receiveDialog" :title="isOut ? '委外回货登记' : '受托成品交付登记'" width="480px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="本次数量" required><el-input-number v-model="receiveForm.qty" :min="0.01" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="业务日期"><el-date-picker v-model="receiveForm.date" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="receiveForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="receiveDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitReceive">确认登记</el-button>
      </template>
    </el-dialog>

    <!-- 仓库联动 -->
    <el-dialog v-model="warehouseDialog" :title="warehouseTitle" width="680px" destroy-on-close>
      <el-alert v-if="isOut" title="发料出库会校验仓库库存并直接扣减；回货入库会直接增加成品库存。" type="info" show-icon :closable="false" style="margin-bottom:12px" />
      <el-alert v-else title="来料入库直接增加材料库存；生产领料出库扣减材料库存；成品交付出库扣减成品库存。" type="info" show-icon :closable="false" style="margin-bottom:12px" />
      <el-form label-position="left" label-width="100px">
        <div class="grid2">
          <el-form-item label="出入仓库" required>
            <el-select v-model="whForm.warehouseId" filterable placeholder="请选择仓库" style="width:100%">
              <el-option v-for="w in warehouses" :key="w.id" :label="[w.whCode, w.whName].filter(Boolean).join(' · ')" :value="w.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="业务日期"><el-date-picker v-model="whForm.recordDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
          <el-form-item v-if="showInMaterialPick" label="选择来料">
            <el-select v-model="whForm.inMaterialId" filterable placeholder="选择本单来料" style="width:100%" @change="onInMaterialPick">
              <el-option v-for="m in detail.materials || []" :key="m.id" :label="[m.materialCode, m.materialName, m.spec].filter(Boolean).join(' · ')" :value="m.id" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="!isOut && whForm.recordType === 3" label="选择成品">
            <el-select v-model="whForm.itemId" filterable placeholder="选择本单成品" style="width:100%" @change="onInItemPick">
              <el-option v-for="it in detail.items || []" :key="it.id" :label="[it.itemName, it.color, it.size].filter(Boolean).join(' · ')" :value="it.styleId || it.id" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="isOut" label="物品类型">
            <el-select v-model="whForm.itemType" style="width:100%">
              <el-option label="材料" :value="1" /><el-option label="成品/半成品" :value="2" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="isOut && whForm.itemType === 1" label="选择送出材料">
            <el-select v-model="whForm.itemId" filterable placeholder="选择材料" style="width:100%" @change="onOutMaterialPick">
              <el-option v-for="m in detail.materials || []" :key="m.id" :label="[m.materialCode, m.materialName, m.spec].filter(Boolean).join(' · ')" :value="m.materialId || m.id" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="isOut && whForm.itemType === 2" label="选择外发成品">
            <el-select v-model="whForm.itemId" filterable placeholder="选择外发成品" style="width:100%" @change="onOutItemPick">
              <el-option v-for="it in detail.items || []" :key="it.id" :label="[it.itemName, it.color, it.size].filter(Boolean).join(' · ')" :value="it.styleId || it.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="物品编码"><el-input v-model="whForm.itemCode" /></el-form-item>
          <el-form-item label="物品名称" required><el-input v-model="whForm.itemName" /></el-form-item>
          <el-form-item label="颜色"><el-input v-model="whForm.color" /></el-form-item>
          <el-form-item label="尺码"><el-input v-model="whForm.size" /></el-form-item>
          <el-form-item label="单位"><el-input v-model="whForm.unit" /></el-form-item>
          <el-form-item label="数量" required><el-input-number v-model="whForm.qty" :min="0.01" :precision="2" style="width:100%" /></el-form-item>
          <el-form-item label="单价"><el-input-number v-model="whForm.price" :min="0" :precision="4" :controls="false" style="width:100%" /></el-form-item>
          <el-form-item label="备注" class="wide"><el-input v-model="whForm.remark" /></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="warehouseDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitWarehouse">确认生成并记账</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { loadLookupData } from '../api/lookups'
import {
  deliverInOrder, getInOrderDetail, getOutOrderDetail, inWarehouseAction, outWarehouseAction, receiveOutOrder
} from '../api/outsourcing'

const props = defineProps({ kind: { type: String, default: 'out' } })
const route = useRoute()
const router = useRouter()
const isOut = computed(() => props.kind === 'out')
const loading = ref(false)
const saving = ref(false)
const detail = ref({ order: {}, items: [], materials: [], processes: [], records: [], warehouseDocs: [], financeFlows: [] })
const warehouses = ref([])
const order = computed(() => detail.value.order || {})
const orderNo = computed(() => isOut.value ? order.value.outNo : order.value.inNo)
const processTotal = computed(() => (detail.value.processes || []).reduce((sum, row) => sum + Number(row.amount || 0), 0))
const stepLabels = computed(() => isOut.value ? ['已下单', '已发料', '加工中', '回货完成'] : ['已接单', '来料收货', '加工中', '成品交付'])
const stepActive = computed(() => {
  const status = Number(order.value.status || 0)
  if (status === 5) return stepLabels.value.length
  if (status === 4) return 3
  if (status === 3) return 2
  if (status === 2) return 1
  return 0
})

const OUT_STATUS = { 1: ['待发出', 'info'], 2: ['已发出', 'warning'], 3: ['加工中', 'primary'], 4: ['已回货', 'success'], 5: ['结算完成', 'success'], 6: ['取消', 'info'] }
const IN_STATUS = { 1: ['待接单', 'info'], 2: ['已接单', 'warning'], 3: ['生产中', 'primary'], 4: ['已交付', 'success'], 5: ['结算完成', 'success'], 6: ['取消', 'info'] }
const OUT_RECORD = { 1: '发料', 2: '回货', 3: '补料', 4: '返修' }
const IN_RECORD = { 1: '来料收货', 2: '追加来料', 3: '成品交付', 4: '生产领料' }
const FLOW_TYPE = { 1: '应收', 2: '应付', 3: '收款', 4: '付款', 5: '费用支出', 6: '其他收入', 7: '账户调度' }
const FLOW_STATUS = { 1: ['待审', 'warning'], 2: ['已审', 'success'], 3: ['作废', 'info'] }

const receiveDialog = ref(false)
const receiveForm = reactive({ qty: 0, date: today(), remark: '' })

const warehouseDialog = ref(false)
const warehouseTitle = ref('仓库联动')
const whForm = reactive({
  recordType: 1, recordDate: today(), warehouseId: null, itemType: 1, itemId: null,
  itemCode: '', itemName: '', color: '', size: '', unit: '', qty: 0, price: 0,
  inMaterialId: null, remark: ''
})
const showInMaterialPick = computed(() => !isOut.value && [1, 2, 4].includes(Number(whForm.recordType)))

function today() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
function money(v) { return Number(v || 0).toFixed(2) }
function statusLabel(status) { return (isOut.value ? OUT_STATUS : IN_STATUS)[Number(status)]?.[0] || status || '—' }
function statusTag(status) { return (isOut.value ? OUT_STATUS : IN_STATUS)[Number(status)]?.[1] || 'info' }
function recordLabel(type) { return (isOut.value ? OUT_RECORD : IN_RECORD)[Number(type)] || type || '—' }
function flowTypeLabel(type) { return FLOW_TYPE[Number(type)] || '—' }
function finStatusLabel(status) { return FLOW_STATUS[Number(status)]?.[0] || '—' }
function finStatusTag(status) { return FLOW_STATUS[Number(status)]?.[1] || 'info' }
function flowStatusLabel(status) { return ({ 10: '待确认', 20: '已记账', 90: '已作废' })[Number(status)] || status || '—' }
function flowStatusTag(status) { return ({ 10: 'warning', 20: 'success', 90: 'info' })[Number(status)] || 'info' }

async function load() {
  loading.value = true
  try {
    const response = isOut.value ? await getOutOrderDetail(route.params.id) : await getInOrderDetail(route.params.id)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载失败')
    detail.value = response.data.data || detail.value
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '加载失败')
  } finally { loading.value = false }
}

function openReceive() {
  Object.assign(receiveForm, { qty: 0, date: today(), remark: '' })
  receiveDialog.value = true
}
async function submitReceive() {
  if (Number(receiveForm.qty) <= 0) return ElMessage.warning('请输入本次数量')
  saving.value = true
  try {
    const payload = { qty: receiveForm.qty, date: receiveForm.date, remark: receiveForm.remark }
    const response = isOut.value ? await receiveOutOrder(route.params.id, payload) : await deliverInOrder(route.params.id, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '登记失败')
    ElMessage.success('登记成功')
    receiveDialog.value = false
    await load()
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '登记失败')
  } finally { saving.value = false }
}

function openWarehouse(recordType, title) {
  warehouseTitle.value = title
  const defaultWh = warehouses.value.find(w => Number(w.isDefault) === 1) || warehouses.value[0] || null
  Object.assign(whForm, {
    recordType, recordDate: today(), warehouseId: defaultWh ? defaultWh.id : null,
    itemType: isOut.value ? (recordType === 2 ? 2 : 1) : (recordType === 3 ? 2 : 1),
    itemId: null, itemCode: '', itemName: '', color: '', size: '', unit: isOut.value ? '件' : '米',
    qty: 0, price: 0, inMaterialId: null, remark: ''
  })
  warehouseDialog.value = true
}

function onOutMaterialPick(id) {
  const m = (detail.value.materials || []).find(row => (row.materialId || row.id) === id)
  if (!m) return
  Object.assign(whForm, { itemCode: m.materialCode || '', itemName: m.materialName || '', color: m.spec || '', unit: m.unit || '', itemType: 1 })
}
function onOutItemPick(id) {
  const item = (detail.value.items || []).find(row => (row.styleId || row.id) === id)
  if (!item) return
  Object.assign(whForm, { itemCode: item.styleCode || '', itemName: item.itemName || item.styleName || '', color: item.color || '', size: item.size || '', unit: '件', price: item.price || 0, itemType: 2 })
}
function onInMaterialPick(id) {
  const m = (detail.value.materials || []).find(row => row.id === id)
  if (!m) return
  Object.assign(whForm, {
    itemId: m.materialId || 0, itemCode: m.materialCode || '', itemName: m.materialName || '',
    color: m.spec || '', unit: m.unit || '', itemType: 1
  })
}
function onInItemPick(id) {
  const item = (detail.value.items || []).find(row => (row.styleId || row.id) === id)
  if (!item) return
  Object.assign(whForm, {
    itemCode: item.styleCode || '', itemName: item.itemName || item.styleName || '',
    color: item.color || '', size: item.size || '', unit: '件', price: item.price || 0, itemType: 2
  })
}

async function submitWarehouse() {
  if (!whForm.warehouseId) return ElMessage.warning('请选择仓库')
  if (!whForm.itemName) return ElMessage.warning('请填写或选择物品名称')
  if (Number(whForm.qty) <= 0) return ElMessage.warning('请输入数量')
  saving.value = true
  try {
    const payload = {
      ...whForm, date: whForm.recordDate, docLabel: warehouseTitle.value,
      itemId: whForm.itemId || 0
    }
    const response = isOut.value ? await outWarehouseAction(route.params.id, payload) : await inWarehouseAction(route.params.id, payload)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '仓库单据生成失败')
    ElMessage.success('仓库单据已生成并入账')
    warehouseDialog.value = false
    detail.value = response.data.data || detail.value
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '仓库单据生成失败')
  } finally { saving.value = false }
}

watch(() => whForm.recordType, type => {
  if (!isOut.value) whForm.itemType = Number(type) === 3 ? 2 : 1
})

onMounted(async () => {
  try { warehouses.value = (await loadLookupData('warehouses')) || [] } catch { warehouses.value = [] }
  await load()
})
</script>