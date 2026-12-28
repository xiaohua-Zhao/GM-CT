<template>
  <el-drawer
    v-model="visible"
    :size="drawerSize"
    :with-header="false"
    destroy-on-close
    class="order-tracking-drawer"
  >
    <div v-loading="loading" class="tracking-shell">
      <template v-if="data">
        <header class="tracking-header">
          <div class="header-main">
            <div class="title-line">
              <h2>订单跟踪</h2>
              <StatusTag v-if="data.order" flow="ORDER" :value="data.order.status" size="small" />
            </div>
            <p class="header-sub">汇总采购到货、委外加工和生产计划执行进度，统一提示逾期单据</p>
          </div>
          <el-button text circle class="close-btn" title="关闭" @click="visible = false">
            <el-icon :size="20"><Close /></el-icon>
          </el-button>
        </header>

        <div class="order-meta">
          <div class="meta-item">
            <span>订单号</span>
            <b>{{ data.order?.orderNo || '—' }}</b>
          </div>
          <div class="meta-item">
            <span>客户</span>
            <b>{{ data.order?.unitName || '—' }}</b>
          </div>
          <div class="meta-item">
            <span>订单数量</span>
            <b>{{ num(data.order?.qtyTotal) }}</b>
          </div>
          <div class="meta-item">
            <span>预计交期</span>
            <b>{{ data.order?.deliveryDatePlan || '—' }}</b>
          </div>
          <div class="meta-item">
            <span>已排产</span>
            <b>{{ num(data.production?.qtyPlanned) }}</b>
          </div>
          <div v-if="Number(data.order?.delayDays || 0) > 0" class="meta-item">
            <span>订单逾期</span>
            <b class="danger">{{ data.order.delayDays }} 天</b>
          </div>
        </div>

        <div v-if="data.alerts?.length" class="alert-panel">
          <div class="alert-head">
            <el-tag type="danger" effect="dark" size="small">异常提醒 {{ data.alerts.length }}</el-tag>
            <span>以下单据已超过约定日期，请及时跟进处理</span>
          </div>
          <div class="alert-list">
            <div v-for="(alert, idx) in data.alerts" :key="idx" class="alert-row">
              <span class="alert-dot"></span>
              <span class="alert-text">{{ alert.message }}</span>
              <el-tag :type="alertTagType(alert.type)" size="small" effect="plain">{{ alertTypeLabel(alert.type) }}</el-tag>
            </div>
          </div>
        </div>

        <div class="summary-grid">
          <button
            type="button"
            class="summary-card purchase"
            :class="{ active: activeTab === 'purchase' }"
            @click="activeTab = 'purchase'"
          >
            <div class="card-head">
              <span class="card-icon">采</span>
              <div class="card-title">
                <b>采购到货</b>
                <small>{{ purchaseSubtitle }}</small>
              </div>
              <span class="card-rate">{{ data.purchase.activeCount > 0 ? rateText(data.purchase.receivedRate) : '—' }}</span>
            </div>
            <div class="card-progress" :class="progressTone(data.purchase.receivedRate)">
              <el-progress :percentage="barPercent(data.purchase.receivedRate)" :stroke-width="9" :show-text="false" />
            </div>
            <div class="card-foot">
              <span>已到货 {{ data.purchase.arrivedCount }} / {{ data.purchase.activeCount }} 单</span>
              <span v-if="data.purchase.overdueCount > 0" class="danger">逾期 {{ data.purchase.overdueCount }} 单</span>
              <span v-else class="muted">部分到货 {{ data.purchase.partialCount }} 单</span>
            </div>
          </button>

          <button
            type="button"
            class="summary-card outsourcing"
            :class="{ active: activeTab === 'outsourcing' }"
            @click="activeTab = 'outsourcing'"
          >
            <div class="card-head">
              <span class="card-icon">委</span>
              <div class="card-title">
                <b>委外加工</b>
                <small>{{ outsourcingSubtitle }}</small>
              </div>
              <span class="card-rate">{{ data.outsourcing.activeCount > 0 ? rateText(data.outsourcing.backRate) : '—' }}</span>
            </div>
            <div class="card-progress" :class="progressTone(data.outsourcing.backRate)">
              <el-progress :percentage="barPercent(data.outsourcing.backRate)" :stroke-width="9" :show-text="false" />
            </div>
            <div class="card-foot">
              <span>回货 {{ num(data.outsourcing.qtyBack) }} / {{ num(data.outsourcing.qtyOut) }}</span>
              <span v-if="data.outsourcing.overdueCount > 0" class="danger">逾期 {{ data.outsourcing.overdueCount }} 单</span>
              <span v-else class="muted">加工中 {{ data.outsourcing.processingCount }} 单</span>
            </div>
          </button>

          <button
            type="button"
            class="summary-card production"
            :class="{ active: activeTab === 'production' }"
            @click="activeTab = 'production'"
          >
            <div class="card-head">
              <span class="card-icon">产</span>
              <div class="card-title">
                <b>生产计划</b>
                <small>{{ productionSubtitle }}</small>
              </div>
              <span class="card-rate">{{ data.production.planCount > 0 ? rateText(data.production.rate) : '—' }}</span>
            </div>
            <div class="card-progress" :class="progressTone(data.production.rate)">
              <el-progress :percentage="barPercent(data.production.rate)" :stroke-width="9" :show-text="false" />
            </div>
            <div class="card-foot">
              <span>折算完成 {{ num(data.production.qtyDone) }} / {{ num(productionDenominator) }}</span>
              <span v-if="data.production.overdueCount > 0" class="danger">逾期 {{ data.production.overdueCount }} 单</span>
              <span v-else class="muted">计划完工 {{ data.production.planDoneCount }} 个</span>
            </div>
          </button>
        </div>

        <div class="tracking-tabs">
          <button type="button" :class="{ active: activeTab === 'all' }" @click="activeTab = 'all'">全部明细</button>
          <button type="button" :class="{ active: activeTab === 'purchase' }" @click="activeTab = 'purchase'">
            采购到货 <em>{{ data.purchase.poCount }}</em>
          </button>
          <button type="button" :class="{ active: activeTab === 'outsourcing' }" @click="activeTab = 'outsourcing'">
            委外加工 <em>{{ data.outsourcing.outCount }}</em>
          </button>
          <button type="button" :class="{ active: activeTab === 'production' }" @click="activeTab = 'production'">
            生产计划 <em>{{ data.production.items?.length || 0 }}</em>
          </button>
        </div>

        <div class="tracking-sections">
          <section v-show="activeTab === 'all' || activeTab === 'purchase'" class="tracking-section">
            <div class="section-head">
              <div>
                <h3>采购到货</h3>
                <small>按有效采购单数量汇总；已关闭采购单保留明细，不计入完成率</small>
              </div>
              <span class="section-count">{{ data.purchase.poCount }} 张采购单</span>
            </div>
            <el-table
              :data="data.purchase.items || []"
              border
              stripe
              size="small"
              row-key="id"
              :row-class-name="purchaseRowClass"
              empty-text="暂无关联采购单"
            >
              <el-table-column label="采购单号" min-width="145">
                <template #default="{ row }">
                  <el-button v-if="canViewPurchases" link type="primary" @click="goPurchase(row)">{{ row.poNo || '—' }}</el-button>
                  <span v-else>{{ row.poNo || '—' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="供应商" min-width="150" show-overflow-tooltip>
                <template #default="{ row }">{{ row.supplierName || '—' }}</template>
              </el-table-column>
              <el-table-column label="采购数量" width="88" align="right">
                <template #default="{ row }">{{ num(row.qtyTotal) }}</template>
              </el-table-column>
              <el-table-column label="已到货" width="88" align="right">
                <template #default="{ row }"><b>{{ num(row.qtyReceived) }}</b></template>
              </el-table-column>
              <el-table-column label="到货率" width="170">
                <template #default="{ row }">
                  <div class="cell-progress" :class="progressTone(row.receivedRate)">
                    <el-progress :percentage="barPercent(row.receivedRate)" :stroke-width="7" :show-text="false" />
                    <span>{{ rateText(row.receivedRate) }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="预计到货" width="130">
                <template #default="{ row }">
                  <div>{{ row.expectArriveDate || '—' }}</div>
                  <el-tag v-if="row.overdue" type="danger" size="small" effect="plain">逾期 {{ row.overdueDays }} 天</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="110" align="center">
                <template #default="{ row }">
                  <StatusTag flow="PURCHASE" :value="row.status" size="small" />
                </template>
              </el-table-column>
            </el-table>
          </section>

          <section v-show="activeTab === 'all' || activeTab === 'outsourcing'" class="tracking-section">
            <div class="section-head">
              <div>
                <h3>委外加工</h3>
                <small>按有效委外单发出数量与回货数量汇总；已取消委外单不计入完成率</small>
              </div>
              <span class="section-count">{{ data.outsourcing.outCount }} 张委外单</span>
            </div>
            <el-table
              :data="data.outsourcing.items || []"
              border
              stripe
              size="small"
              row-key="id"
              :row-class-name="outsourcingRowClass"
              empty-text="暂无关联委外加工单"
            >
              <el-table-column label="委外单号" min-width="145">
                <template #default="{ row }">
                  <el-button v-if="canViewOutsourcing" link type="primary" @click="goOutsourcing(row)">{{ row.outNo || '—' }}</el-button>
                  <span v-else>{{ row.outNo || '—' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="加工厂 / 供应商" min-width="150" show-overflow-tooltip>
                <template #default="{ row }">{{ row.supplierName || '—' }}</template>
              </el-table-column>
              <el-table-column label="款式 / 成品" min-width="140" show-overflow-tooltip>
                <template #default="{ row }">{{ row.styleName || '—' }}</template>
              </el-table-column>
              <el-table-column label="工序" width="78" align="center">
                <template #default="{ row }">{{ row.processStageName || '—' }}</template>
              </el-table-column>
              <el-table-column label="发出" width="80" align="right">
                <template #default="{ row }">{{ num(row.qtyOut) }}</template>
              </el-table-column>
              <el-table-column label="回货" width="80" align="right">
                <template #default="{ row }"><b>{{ num(row.qtyBack) }}</b></template>
              </el-table-column>
              <el-table-column label="回货率" width="165">
                <template #default="{ row }">
                  <div class="cell-progress" :class="progressTone(row.backRate)">
                    <el-progress :percentage="barPercent(row.backRate)" :stroke-width="7" :show-text="false" />
                    <span>{{ rateText(row.backRate) }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="预计回货" width="130">
                <template #default="{ row }">
                  <div>{{ row.expectBackDate || '—' }}</div>
                  <el-tag v-if="row.overdue" type="danger" size="small" effect="plain">逾期 {{ row.overdueDays }} 天</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="100" align="center">
                <template #default="{ row }">
                  <el-tag :type="outStatus(row.status).type" size="small" effect="light">{{ outStatus(row.status).text }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </section>

          <section v-show="activeTab === 'all' || activeTab === 'production'" class="tracking-section">
            <div class="section-head">
              <div>
                <h3>生产计划</h3>
                <small>计划完成率按已排产数量折算到订单总数量；已取消计划保留明细，不计入完成率</small>
              </div>
              <span class="section-count">{{ data.production.items?.length || 0 }} 个生产计划</span>
            </div>
            <el-table
              :data="data.production.items || []"
              border
              stripe
              size="small"
              row-key="id"
              :row-class-name="productionRowClass"
              empty-text="尚未创建关联生产计划"
            >
              <el-table-column label="生产计划号" min-width="150">
                <template #default="{ row }">
                  <el-button v-if="canViewProduction" link type="primary" @click="goProduction(row)">{{ row.prodPlanNo || '—' }}</el-button>
                  <span v-else>{{ row.prodPlanNo || '—' }}</span>
                </template>
              </el-table-column>
              <el-table-column label="工序" width="80" align="center">
                <template #default="{ row }">{{ row.prodProcessName || '—' }}</template>
              </el-table-column>
              <el-table-column label="计划数量" width="90" align="right">
                <template #default="{ row }">{{ num(row.prodQty) }}</template>
              </el-table-column>
              <el-table-column label="已完成" width="90" align="right">
                <template #default="{ row }"><b>{{ num(row.qtyDone) }}</b></template>
              </el-table-column>
              <el-table-column label="生产进度" width="205">
                <template #default="{ row }">
                  <div class="cell-progress" :class="progressTone(row.rate)">
                    <el-progress :percentage="barPercent(row.rate)" :stroke-width="9" :show-text="false" />
                    <span>{{ rateText(row.rate) }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="计划开工" width="108">
                <template #default="{ row }">{{ row.startDate || '—' }}</template>
              </el-table-column>
              <el-table-column label="计划完工" width="130">
                <template #default="{ row }">
                  <div>{{ row.endDate || '—' }}</div>
                  <el-tag v-if="row.overdue" type="danger" size="small" effect="plain">逾期 {{ row.overdueDays }} 天</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="100" align="center">
                <template #default="{ row }">
                  <StatusTag flow="PLAN" :value="row.status" size="small" />
                </template>
              </el-table-column>
            </el-table>
          </section>
        </div>

        <footer class="tracking-footer">
          <span>数据刷新于 {{ data.refreshedAt || '—' }}</span>
          <div class="footer-actions">
            <el-button :loading="loading" @click="load">刷新</el-button>
            <el-button type="primary" @click="visible = false">关闭</el-button>
          </div>
        </footer>
      </template>

      <div v-else-if="!loading" class="tracking-empty">
        <el-empty :description="errorMessage || '暂无订单跟踪数据'">
          <el-button type="primary" :loading="loading" @click="load">重新加载</el-button>
        </el-empty>
      </div>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Close } from '@element-plus/icons-vue'
import { getOrderTracking } from '../api/orderDetail'
import { hasPermission } from '../utils/auth'
import StatusTag from './StatusTag.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  orderId: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:modelValue'])
const router = useRouter()

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const drawerSize = 'min(1180px, 94vw)'
const loading = ref(false)
const data = ref(null)
const errorMessage = ref('')
const activeTab = ref('all')

const canViewPurchases = computed(() => hasPermission('/purchases'))
const canViewOutsourcing = computed(() => hasPermission('/outsourcing'))
const canViewProduction = computed(() => hasPermission('/production'))
const productionDenominator = computed(() => {
  const orderQty = Number(data.value?.order?.qtyTotal || 0)
  return orderQty > 0 ? orderQty : Number(data.value?.production?.qtyPlanned || 0)
})
const purchaseSubtitle = computed(() => {
  const p = data.value?.purchase
  if (!p) return '暂无采购单'
  if (p.activeCount > 0) return `${p.activeCount} 个有效采购单`
  return p.poCount > 0 ? '采购单均已关闭' : '暂无采购单'
})
const outsourcingSubtitle = computed(() => {
  const o = data.value?.outsourcing
  if (!o) return '暂无委外单'
  if (o.activeCount > 0) return `${o.activeCount} 个有效委外单`
  return o.outCount > 0 ? '委外单均已取消' : '暂无委外单'
})
const productionSubtitle = computed(() => {
  const p = data.value?.production
  if (!p || !p.planCount) return '尚未排产'
  return `${p.planCount} 个生产计划`
})

watch(
  () => [props.modelValue, props.orderId],
  ([show, id]) => {
    if (show && id) {
      activeTab.value = 'all'
      load()
    }
  },
  { immediate: true }
)

async function load() {
  if (!props.orderId) return
  loading.value = true
  errorMessage.value = ''
  try {
    const response = await getOrderTracking(props.orderId)
    const payload = response.data
    if (payload?.code !== 0) throw new Error(payload?.message || '加载订单跟踪失败')
    data.value = payload.data || null
  } catch (error) {
    const message = error?.response?.data?.message || error.message || '加载订单跟踪失败'
    errorMessage.value = message
    if (data.value) ElMessage.error(message)
    else data.value = null
  } finally {
    loading.value = false
  }
}

function num(value) {
  const n = Number(value || 0)
  if (!Number.isFinite(n)) return '0'
  return n.toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function rateText(value) {
  const n = Number(value || 0)
  if (!Number.isFinite(n)) return '0%'
  return n.toFixed(1).replace(/\.0$/, '') + '%'
}

function barPercent(value) {
  const n = Number(value || 0)
  if (!Number.isFinite(n)) return 0
  return Math.min(100, Math.max(0, Number(n.toFixed(1))))
}

function progressTone(value) {
  const n = Number(value || 0)
  if (n < 30) return 'tone-low'
  if (n < 50) return 'tone-30'
  if (n < 70) return 'tone-50'
  return 'tone-70'
}

function purchaseRowClass({ row }) {
  if (row.closed) return 'row-closed'
  return row.overdue ? 'row-overdue' : ''
}

function outsourcingRowClass({ row }) {
  if (row.closed) return 'row-closed'
  return row.overdue ? 'row-overdue' : ''
}

function productionRowClass({ row }) {
  if (row.closed) return 'row-closed'
  return row.overdue ? 'row-overdue' : ''
}

const OUT_STATUS = {
  1: { text: '待发出', type: 'info' },
  2: { text: '已发出', type: 'primary' },
  3: { text: '加工中', type: 'warning' },
  4: { text: '已回货', type: 'success' },
  5: { text: '结算完成', type: 'success' },
  6: { text: '取消', type: 'info' }
}
function outStatus(value) {
  return OUT_STATUS[Number(value)] || { text: '—', type: 'info' }
}

function alertTypeLabel(type) {
  if (type === 'purchase') return '采购'
  if (type === 'outsourcing') return '委外'
  if (type === 'production') return '生产'
  return '提醒'
}
function alertTagType(type) {
  if (type === 'purchase') return 'danger'
  if (type === 'outsourcing') return 'warning'
  return 'primary'
}

function goPurchase(row) {
  if (!row?.id) return
  router.push('/purchases/' + row.id)
}
function goOutsourcing(row) {
  if (!row?.id) return
  router.push('/outsourcing/out/' + row.id)
}
function goProduction() {
  router.push('/production')
}
</script>

<style scoped>
.tracking-shell {
  min-height: calc(100vh - 40px);
  padding: 20px;
  border-radius: 14px;
  background: #f5f7fb;
  color: #24364b;
  box-sizing: border-box;
}
.tracking-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.title-line {
  display: flex;
  align-items: center;
  gap: 10px;
}
.title-line h2 {
  margin: 0;
  color: #17365d;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 0.5px;
}
.header-sub {
  margin: 6px 0 0;
  color: #7b8ba1;
  font-size: 12px;
}
.close-btn {
  flex-shrink: 0;
  color: #61758d;
}
.order-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 28px;
  margin-top: 16px;
  padding: 14px 16px;
  border: 1px solid #e7edf5;
  border-radius: 10px;
  background: #fff;
}
.meta-item {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-width: 0;
}
.meta-item span {
  color: #8a99ad;
  font-size: 12px;
  white-space: nowrap;
}
.meta-item b {
  color: #233a55;
  font-size: 13px;
  font-weight: 600;
  word-break: break-all;
}
.danger {
  color: #d94848 !important;
}
.muted {
  color: #8a99ad !important;
}
.alert-panel {
  margin-top: 14px;
  padding: 12px 14px;
  border: 1px solid #ffd7d7;
  border-radius: 10px;
  background: #fff7f7;
}
.alert-head {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #a14a4a;
  font-size: 12px;
}
.alert-list {
  display: grid;
  gap: 8px;
  margin-top: 10px;
}
.alert-row {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #963b3b;
  font-size: 12px;
}
.alert-dot {
  width: 6px;
  height: 6px;
  flex-shrink: 0;
  border-radius: 50%;
  background: #e65b5b;
}
.alert-text {
  flex: 1;
  min-width: 0;
}
.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}
.summary-card {
  display: flex;
  flex-direction: column;
  gap: 11px;
  padding: 15px;
  border: 1px solid #e4ebf5;
  border-radius: 12px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.18s, box-shadow 0.18s, transform 0.18s;
  font: inherit;
}
.summary-card:hover {
  border-color: #b9d1ef;
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.08);
  transform: translateY(-1px);
}
.summary-card.active {
  border-color: #3b82f6;
  box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.12);
}
.card-head {
  display: flex;
  align-items: center;
  gap: 10px;
}
.card-icon {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  border-radius: 9px;
  color: #fff;
  font-size: 14px;
  font-weight: 700;
}
.purchase .card-icon { background: linear-gradient(135deg, #4f8df7, #2f6de0); }
.outsourcing .card-icon { background: linear-gradient(135deg, #f59e42, #e77817); }
.production .card-icon { background: linear-gradient(135deg, #35b98a, #178f68); }
.card-title {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.card-title b {
  color: #203956;
  font-size: 14px;
}
.card-title small {
  overflow: hidden;
  color: #8a99ad;
  font-size: 11px;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.card-rate {
  color: #183c69;
  font-size: 20px;
  font-weight: 700;
  white-space: nowrap;
}
.card-progress :deep(.el-progress-bar__outer) {
  background: #edf2f8;
}
.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  color: #66778c;
  font-size: 11px;
}
.tone-low :deep(.el-progress-bar__inner) { background: linear-gradient(90deg, #f59e0b, #f97316); }
.tone-30 :deep(.el-progress-bar__inner) { background: linear-gradient(90deg, #f59e0b, #facc15); }
.tone-50 :deep(.el-progress-bar__inner) { background: linear-gradient(90deg, #3b82f6, #60a5fa); }
.tone-70 :deep(.el-progress-bar__inner) { background: linear-gradient(90deg, #16a34a, #4ade80); }
.tracking-tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 18px;
  padding: 4px;
  border: 1px solid #e4ebf5;
  border-radius: 10px;
  background: #eaf0f8;
  width: fit-content;
  max-width: 100%;
  overflow-x: auto;
}
.tracking-tabs button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 14px;
  border: 0;
  border-radius: 7px;
  background: transparent;
  color: #536a84;
  font: inherit;
  font-size: 12px;
  white-space: nowrap;
  cursor: pointer;
}
.tracking-tabs button:hover {
  color: #1f4f8a;
}
.tracking-tabs button.active {
  background: #fff;
  color: #1f5fa8;
  font-weight: 600;
  box-shadow: 0 1px 4px rgba(31, 79, 138, 0.12);
}
.tracking-tabs em {
  min-width: 18px;
  padding: 1px 5px;
  border-radius: 9px;
  background: #dbe7f6;
  color: #40648c;
  font-style: normal;
  font-size: 10px;
  text-align: center;
}
.tracking-tabs button.active em {
  background: #e5f1ff;
  color: #1f5fa8;
}
.tracking-sections {
  display: grid;
  gap: 14px;
  margin-top: 14px;
}
.tracking-section {
  padding: 15px;
  border: 1px solid #e4ebf5;
  border-radius: 12px;
  background: #fff;
}
.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 11px;
}
.section-head h3 {
  margin: 0;
  color: #203956;
  font-size: 15px;
}
.section-head small {
  display: block;
  margin-top: 4px;
  color: #93a1b3;
  font-size: 11px;
}
.section-count {
  flex-shrink: 0;
  padding: 4px 9px;
  border-radius: 12px;
  background: #f1f6fd;
  color: #52749c;
  font-size: 11px;
}
.cell-progress {
  display: flex;
  align-items: center;
  gap: 9px;
}
.cell-progress :deep(.el-progress) {
  flex: 1;
  min-width: 0;
}
.cell-progress :deep(.el-progress-bar__outer) {
  background: #edf2f8;
}
.cell-progress > span {
  width: 42px;
  flex-shrink: 0;
  color: #425b77;
  font-size: 11px;
  text-align: right;
}
.tracking-section :deep(.el-table) {
  --el-table-border-color: #e8eef6;
  --el-table-header-bg-color: #f5f8fc;
  --el-table-header-text-color: #536a84;
  --el-table-row-hover-bg-color: #f6faff;
  font-size: 12px;
}
.tracking-section :deep(.row-closed) {
  color: #a8b3c0;
  background: #fafbfd;
}
.tracking-section :deep(.row-closed td) {
  color: #a8b3c0;
}
.tracking-section :deep(.row-overdue td:first-child) {
  box-shadow: inset 3px 0 0 #e35b5b;
}
.tracking-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid #e4ebf5;
  color: #8a99ad;
  font-size: 11px;
}
.footer-actions {
  display: flex;
  gap: 8px;
}
.tracking-empty {
  display: grid;
  place-items: center;
  min-height: 460px;
}
@media (max-width: 900px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
  .tracking-footer {
    flex-direction: column;
    align-items: stretch;
  }
  .footer-actions {
    justify-content: flex-end;
  }
}
</style>