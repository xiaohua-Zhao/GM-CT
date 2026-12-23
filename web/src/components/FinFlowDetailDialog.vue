<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="860px" destroy-on-close append-to-body>
    <div v-loading="loading">
      <template v-if="detail">
        <div class="fin-detail-grid">
          <div><span>{{ flowNoLabel }}</span><strong>{{ detail.flow.flowNo || '—' }}</strong></div>
          <div><span>往来对象</span><strong>{{ detail.flow.partnerName || '—' }}</strong></div>
          <div><span>联系人</span><strong>{{ detail.flow.contactName || '—' }}</strong></div>
          <div><span>联系方式</span><strong>{{ detail.flow.contactPhone || '—' }}</strong></div>
          <div><span>银行账户</span><strong>{{ bankText }}</strong></div>
          <div><span>收付账户</span><strong>{{ accountText }}</strong></div>
          <div><span>来源单号</span><strong>{{ detail.flow.sourceNo || '—' }}</strong></div>
          <div><span>款项类型</span><strong>{{ nodeTypeText }}</strong></div>
          <div><span>关联结算单</span><strong>{{ detail.settleNo || '—' }}</strong></div>
          <div><span>业务日期</span><strong>{{ detail.flow.bizDate || '—' }}</strong></div>
          <div><span>到期日</span><strong>{{ detail.flow.dueDate || '—' }}</strong></div>
          <div><span>价税合计</span><strong>{{ money(total) }}</strong></div>
          <div><span>未税金额</span><strong>{{ money(detail.flow.amount) }}</strong></div>
          <div><span>税额（税率 {{ rateText }}）</span><strong>{{ money(detail.flow.taxAmount) }}</strong></div>
          <div><span>已收付</span><strong>{{ money(detail.flow.settledAmount) }}</strong></div>
          <div><span>未结余额</span><strong>{{ money(balance) }}</strong></div>
          <div><span>已开票</span><strong>{{ money(detail.flow.invoicedAmount) }}</strong></div>
          <div><span>描述</span><strong>{{ detail.flow.description || '—' }}</strong></div>
          <div><span>备注</span><strong>{{ detail.flow.remark || '—' }}</strong></div>
        </div>

        <template v-if="detail.plans && detail.plans.length">
          <div class="fin-detail-title">关联收付款计划（{{ detail.plans.length }}）</div>
          <el-table :data="detail.plans" border size="small" style="margin-bottom:14px">
            <el-table-column prop="planNo" label="计划单号" width="150" />
            <el-table-column label="款项类型" width="120">
              <template #default="{ row }">{{ nodeTypeLabel(row.nodeType) }}</template>
            </el-table-column>
            <el-table-column prop="planDate" label="计划日期" width="105" />
            <el-table-column label="计划金额" width="115" align="right">
              <template #default="{ row }">{{ money(row.planAmount) }}</template>
            </el-table-column>
            <el-table-column label="本单分配" width="115" align="right">
              <template #default="{ row }">{{ money(row.allocatedAmount) }}</template>
            </el-table-column>
          </el-table>
        </template>

        <template v-if="isLedger">
          <div class="fin-detail-title">收款/付款核销记录（{{ detail.receipts.length }}）</div>
        <el-table :data="detail.receipts" border size="small" empty-text="暂无收付款记录">          <el-table-column prop="flowNo" label="流水单号" width="150" />
          <el-table-column label="类型" width="80">
            <template #default="{ row }">{{ flowTypeText(row.flowType) }}</template>
          </el-table-column>
          <el-table-column prop="bizDate" label="日期" width="110" />
          <el-table-column label="金额" width="120" align="right">
            <template #default="{ row }">{{ money(row.amount) }}</template>
          </el-table-column>
          <el-table-column label="收付方式" width="110">
            <template #default="{ row }">{{ payMethodText(row.payMethod) }}</template>
          </el-table-column>
          <el-table-column label="收付账户" width="140" show-overflow-tooltip>
            <template #default="{ row }">{{ accountName(row.accountId) }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        </el-table>

        <div class="fin-detail-title">发票记录（{{ detail.invoices.length }}）</div>
        <el-table :data="detail.invoices" border size="small" empty-text="暂无发票记录">
          <el-table-column prop="invoiceNo" label="发票号码" width="160" />
          <el-table-column prop="invoiceDate" label="开票日期" width="110" />
          <el-table-column label="价税合计" width="120" align="right">
            <template #default="{ row }">{{ money(row.totalAmount) }}</template>
          </el-table-column>
          <el-table-column v-if="hasAllocated" label="本单分摊" width="110" align="right">
            <template #default="{ row }">{{ money(row.allocatedAmount) }}</template>
          </el-table-column>
          <el-table-column label="未税金额" width="110" align="right">
            <template #default="{ row }">{{ money(row.amount) }}</template>
          </el-table-column>
          <el-table-column label="税额" width="100" align="right">
            <template #default="{ row }">{{ money(row.taxAmount) }}</template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        </el-table>
        </template>
      </template>
    </div>
    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { getCompanyAccountOptions } from '../api/companyAccounts'
import { dictOptions } from '../utils/options'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  target: { type: Object, default: null },
  // 可选的自定义明细接口（如报账单付款流水），返回 { flow, accountName } 时直接展示，不依赖资金流水/公共账户页面权限
  fetchUrl: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})
const loading = ref(false)
const detail = ref(null)
const accounts = ref([])

const dialogTitle = computed(() => `明细 · ${props.target?.flowNo || ''}`)
const isLedger = computed(() => [1, 2].includes(Number(detail.value?.flow?.flowType)))
const hasAllocated = computed(() => (detail.value?.invoices || []).some(row => row.allocatedAmount !== null && row.allocatedAmount !== undefined))
const flowNoLabel = computed(() => {
  return { 1: '应收单号', 2: '应付单号', 3: '收款流水号', 4: '付款流水号', 5: '费用流水号', 6: '收入流水号' }[Number(detail.value?.flow?.flowType)] || '流水单号'
})
const total = computed(() => Number(detail.value?.flow?.taxInclusive ?? 0))
const balance = computed(() => Number(detail.value?.flow?.balance ?? 0))
const rateText = computed(() => {
  const rate = Number(detail.value?.flow?.taxRate || 0)
  return rate > 0 ? (rate * 100).toFixed(rate * 100 % 1 === 0 ? 0 : 2) + '%' : '0%'
})
const fallbackNodeTypes = { 1: '定金/预付', 2: '进度款/到货款', 3: '尾款', 4: '补款', 5: '质保金', 6: '检查/服务费', 7: '首款', 8: '中间款', 9: '物料费用' }
function nodeTypeLabel(value) {
  if (value === null || value === undefined || value === '') return '—'
  const dict = dictOptions('FIN_PLAN_NODE')
  return (dict.find(item => Number(item.value) === Number(value))?.label) || fallbackNodeTypes[Number(value)] || '—'
}
const nodeTypeText = computed(() => nodeTypeLabel(detail.value?.flow?.nodeType))
const bankText = computed(() => {
  const flow = detail.value?.flow || {}
  if (!flow.bankName && !flow.bankAccount) return '—'
  return [flow.bankName, flow.bankAccount].filter(Boolean).join(' ')
})
const accountText = computed(() => detail.value?.accountName || accountName(detail.value?.flow?.accountId))
function accountName(accountId) {
  if (!accountId) return '—'
  const item = accounts.value.find(acc => Number(acc.id) === Number(accountId))
  return item ? item.accountName : '#' + accountId
}
async function loadAccounts() {
  if (accounts.value.length) return
  try {
    const response = await getCompanyAccountOptions()
    if (response.data?.code === 0) accounts.value = response.data?.data || []
  } catch {
    accounts.value = []
  }
}

watch(() => props.modelValue, async open => {
  if (!open || !props.target?.id) return
  loading.value = true
  detail.value = null
  try {
    const url = props.fetchUrl || `/fin/flows/${props.target.id}/detail`
    const response = await http.get(url)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询明细失败')
    const data = response.data?.data || null
    if (props.fetchUrl) {
      // 业务单据直出格式（报账单付款流水）：仅展示本单流水和账户名称快照
      detail.value = {
        flow: data?.flow || {},
        receipts: [],
        invoices: [],
        plans: [],
        settleNo: null,
        accountName: data?.accountName || ''
      }
    } else {
      detail.value = data
    }
    if (!detail.value?.accountName) await loadAccounts()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '查询明细失败')
  } finally {
    loading.value = false
  }
})

function flowTypeText(value) {
  return { 3: '收款', 4: '付款' }[Number(value)] || '—'
}
function payMethodText(value) {
  return { 1: '银行转账', 2: '现金', 3: '微信/支付宝', 4: '承兑汇票', 5: '其他' }[Number(value)] || '—'
}
function money(value) {
  return '¥' + Number(value || 0).toFixed(2)
}
</script>

<style scoped>
.fin-detail-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px 16px;padding:12px 14px;background:var(--el-fill-color-lighter);border-radius:6px;margin-bottom:14px}
.fin-detail-grid>div{display:flex;flex-direction:column;gap:2px}
.fin-detail-grid span{font-size:12px;color:var(--el-text-color-secondary)}
.fin-detail-grid strong{font-size:14px;color:var(--el-text-color-primary);font-weight:500;word-break:break-all}
.fin-detail-title{margin:12px 0 6px;font-weight:500;color:var(--el-text-color-primary)}
</style>
