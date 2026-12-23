<template>
  <el-dialog
    v-model="visible"
    width="920px"
    top="4vh"
    :show-close="false"
    :close-on-click-modal="false"
    destroy-on-close
    append-to-body
    class="fin-quick-dialog"
  >
    <template #header>
      <div class="quick-head">
        <div>
          <div class="quick-title">新增资金流水</div>
          <div class="quick-sub">统一入口 · 选择业务类型后自动匹配字段、核销规则与账户余额变化</div>
        </div>
        <button type="button" class="quick-close" title="关闭" @click="visible = false">×</button>
      </div>
    </template>

    <div v-loading="loading" class="quick-body">
      <!-- 业务类型 -->
      <div class="quick-type-tabs">
        <div
          v-for="item in typeTabs"
          :key="item.value"
          class="quick-type-card"
          :class="{ active: activeType === item.value }"
          @click="switchType(item.value)"
        >
          <div class="quick-type-icon" :class="item.iconClass" v-html="item.icon"></div>
          <div class="quick-type-text">
            <div class="quick-type-name">{{ item.label }}</div>
            <div class="quick-type-desc">{{ item.desc }}</div>
          </div>
        </div>
      </div>

      <!-- 区块一：基础业务信息 -->
      <div class="quick-section">
        <div class="quick-section-head">
          <div class="quick-section-title"><span class="quick-step">1</span>基础业务信息</div>
          <span class="quick-section-sub">{{ basicHint }}</span>
        </div>

        <div class="quick-form-grid">
          <div class="quick-form-item">
            <label><em>*</em>业务日期</label>
            <el-date-picker
              v-model="form.bizDate"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择业务日期"
              style="width:100%"
            />
          </div>
          <div class="quick-form-item">
            <label>归属部门</label>
            <el-select v-model="form.deptId" clearable filterable placeholder="请选择归属部门" style="width:100%">
              <el-option v-for="item in depts" :key="item.id" :label="item.deptName" :value="item.id" />
            </el-select>
          </div>
          <div v-if="isLinkType" class="quick-form-item">
            <label><em>*</em>{{ meta.partnerLabel }}</label>
            <el-select
              v-model="form.partnerId"
              filterable
              clearable
              :placeholder="'请选择' + meta.partnerLabel"
              style="width:100%"
              @change="onPartnerChange"
            >
              <el-option
                v-for="item in partnerOptions"
                :key="item.id"
                :label="(item.code ? item.code + ' · ' : '') + item.name"
                :value="item.id"
              />
            </el-select>
          </div>

          <template v-if="activeType === 5">
            <div class="quick-form-item">
              <label><em>*</em>费用类别</label>
              <el-select v-model="form.expenseCategory" placeholder="请选择费用类别" style="width:100%">
                <el-option v-for="item in expenseCategories" :key="item" :label="item" :value="item" />
              </el-select>
            </div>
            <div class="quick-form-item">
              <label>费用对象 / 收款人</label>
              <el-input v-model="form.expenseTarget" maxlength="80" placeholder="如：物业公司、快递员、员工姓名" />
            </div>
          </template>

          <template v-if="activeType === 6">
            <div class="quick-form-item">
              <label><em>*</em>收入类别</label>
              <el-select v-model="form.otherCategory" placeholder="请选择收入类别" style="width:100%">
                <el-option v-for="item in otherCategories" :key="item" :label="item" :value="item" />
              </el-select>
            </div>
            <div class="quick-form-item">
              <label>收入来源 / 往来对象</label>
              <el-input v-model="form.otherSource" maxlength="80" placeholder="选填，如：银行、废料回收商" />
            </div>
          </template>

          <template v-if="isLinkType">
            <div class="quick-form-item">
              <label>联系人</label>
              <el-input v-model="form.contactName" readonly placeholder="选择往来对象后自动带出" />
            </div>
            <div class="quick-form-item">
              <label>联系方式</label>
              <el-input v-model="form.contactPhone" readonly placeholder="选择往来对象后自动带出" />
            </div>
          </template>

          <div class="quick-form-item">
            <label>票据 / 发票号</label>
            <el-input v-model="form.invoiceNo" maxlength="40" placeholder="选填" />
          </div>
          <div class="quick-form-item quick-full">
            <label>摘要 / 备注</label>
            <el-input
              v-model="form.remark"
              type="textarea"
              :rows="2"
              maxlength="200"
              show-word-limit
              placeholder="选填，如：12 月货款回收、支付染色加工费等"
            />
          </div>
        </div>
      </div>

      <!-- 区块二：金额与收付账户 -->
      <div class="quick-section">
        <div class="quick-section-head">
          <div class="quick-section-title"><span class="quick-step">2</span>金额与收付账户</div>
          <span class="quick-section-sub">选择账户后自动展示余额变化</span>
        </div>

        <div class="quick-form-grid">
          <div class="quick-form-item quick-span-2">
            <label><em>*</em>{{ meta.accountLabel }}</label>
            <el-select
              v-model="form.accountId"
              filterable
              placeholder="请选择收付账户"
              style="width:100%"
              @change="onAccountChange"
            >
              <el-option
                v-for="acc in banks"
                :key="acc.id"
                :label="accountOptionLabel(acc)"
                :value="acc.id"
              />
            </el-select>
          </div>
          <div class="quick-form-item">
            <label>{{ meta.payLabel }}</label>
            <el-select v-model="form.payMethod" style="width:100%">
              <el-option v-for="item in payMethodOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </div>
          <div class="quick-form-item">
            <label><em>*</em>{{ meta.amountLabel }}</label>
            <el-input-number
              v-model="form.amount"
              :min="0"
              :precision="2"
              :step="0.01"
              :controls="false"
              placeholder="0.00"
              class="quick-amount-input"
              style="width:100%"
            />
          </div>
          <div class="quick-form-item">
            <label>金额说明</label>
            <div class="quick-amount-hint">
              <span>¥</span><b>{{ money(amountValue) }}</b>
            </div>
          </div>
        </div>

        <div v-if="selectedAccount" class="quick-account-card" :class="{ warn: insufficient }">
          <div class="quick-account-head">
            <div class="quick-account-title">
              <span>{{ selectedAccount.accountName }}</span>
              <span class="quick-badge blue">{{ accountFormLabel(selectedAccount) }}</span>
              <span v-if="accountTail(selectedAccount)" class="quick-badge gray">尾号 {{ accountTail(selectedAccount) }}</span>
              <span class="quick-badge green">正常</span>
            </div>
            <span class="quick-account-meta">
              {{ meta.dir > 0 ? '收款到账后实时更新账户余额' : '付款后实时扣减账户余额' }}
            </span>
          </div>
          <div class="quick-balance-strip">
            <div class="quick-balance-cell">
              <div class="k">当前余额</div>
              <div class="v">{{ money(selectedAccount.currentBalance) }}</div>
            </div>
            <div class="quick-balance-cell">
              <div class="k">本次{{ meta.label }}</div>
              <div class="v" :class="amountValue > 0 ? (meta.dir > 0 ? 'plus' : 'minus') : ''">
                {{ amountValue > 0 ? (meta.dir > 0 ? '+' : '-') + money(amountValue) : '—' }}
              </div>
            </div>
            <div class="quick-balance-cell after">
              <div class="k">变动后余额</div>
              <div class="v" :style="insufficient ? 'color:var(--el-color-danger)' : ''">{{ money(balanceAfter) }}</div>
            </div>
          </div>
          <div v-if="insufficient" class="quick-account-warn">
            账户余额不足，还差 {{ money(Math.abs(balanceAfter)) }}。请更换收付账户，或先到公共账户页面做账户金额调度。
          </div>
        </div>
      </div>

      <!-- 区块三：核销单据 -->
      <div v-if="isLinkType" class="quick-section">
        <div class="quick-section-head">
          <div class="quick-section-title"><span class="quick-step">3</span>{{ writeoffTitle }}</div>
          <div class="quick-wo-toggle">
            <button type="button" :class="{ active: form.linkMode === 'writeoff' }" @click="setLinkMode('writeoff')">
              核销已有单据
            </button>
            <button type="button" :class="{ active: form.linkMode === 'none' }" @click="setLinkMode('none')">
              不核销，作为预收/预付款
            </button>
          </div>
        </div>

        <template v-if="form.linkMode === 'none'">
          <div class="quick-no-wo">
            <b>本次{{ meta.label }}不核销已有单据。</b><br />
            保存后按独立流水记账，{{ money(amountValue) }} 将计入「{{ currentPartner?.name || meta.partnerLabel }}」名下的{{ activeType === 3 ? '预收款' : '预付款' }}，后续可再次通过核销关联到具体{{ activeType === 3 ? '应收' : '应付' }}单据。
          </div>
        </template>

        <template v-else-if="!form.partnerId">
          <div class="quick-no-wo">请先选择{{ meta.partnerLabel }}，系统会自动带出其名下未结清的{{ activeType === 3 ? '应收' : '应付' }}单据。</div>
        </template>

        <template v-else-if="!partnerDocs.length">
          <div class="quick-no-wo">
            当前{{ meta.partnerLabel }}没有未结清的{{ activeType === 3 ? '应收' : '应付' }}单据。可切换为「不核销，作为预收/预付款」，保存为独立流水。
          </div>
        </template>

        <template v-else>
          <div class="quick-wo-box">
            <div class="quick-wo-toolbar">
              <div class="quick-wo-stats">
                <span>未结单据 <b>{{ partnerDocs.length }}</b> 张</span>
                <span>未结合计 <b>{{ money(docOutstandingTotal) }}</b></span>
                <span>本次{{ meta.label }}金额 <b>{{ money(amountValue) }}</b></span>
              </div>
              <div class="quick-wo-actions">
                <el-button size="small" @click="autoAllocate">按到期日自动分配</el-button>
                <el-button size="small" @click="clearAllocations">清空分配</el-button>
              </div>
            </div>

            <el-table :data="partnerDocs" border size="small" class="quick-wo-table" :row-class-name="woRowClass">
              <el-table-column width="42" align="center">
                <template #default="{ row }">
                  <el-checkbox :model-value="allocOf(row) > 0" @change="val => toggleDoc(row, val)" />
                </template>
              </el-table-column>
              <el-table-column label="应收/应付单号" min-width="150">
                <template #default="{ row }">
                  <span class="quick-flow-no">{{ row.flowNo }}</span>
                </template>
              </el-table-column>
              <el-table-column prop="sourceNo" label="来源单号" min-width="135">
                <template #default="{ row }">{{ row.sourceNo || '—' }}</template>
              </el-table-column>
              <el-table-column label="到期日" width="170">
                <template #default="{ row }">
                  <span>{{ row.dueDate || row.bizDate || '—' }}</span>
                  <el-tag v-if="dueTag(row).text" :type="dueTag(row).type" size="small" effect="light" class="due-tag">
                    {{ dueTag(row).text }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="单据金额" width="115" align="right">
                <template #default="{ row }">{{ money(row.total) }}</template>
              </el-table-column>
              <el-table-column label="未结金额" width="115" align="right">
                <template #default="{ row }"><b>{{ money(row.balance) }}</b></template>
              </el-table-column>
              <el-table-column label="本次核销" width="132" align="right">
                <template #default="{ row }">
                  <el-input-number
                    :model-value="allocOf(row)"
                    :min="0"
                    :precision="2"
                    :step="100"
                    :controls="false"
                    size="small"
                    class="quick-alloc-input"
                    :class="{ invalid: allocOf(row) > row.balance + 0.001 }"
                    @update:model-value="val => setAlloc(row, val)"
                  />
                </template>
              </el-table-column>
              <el-table-column label="核销后剩余" width="120" align="right">
                <template #default="{ row }">
                  <span :class="remainingClass(row)">{{ money(row.balance - allocOf(row)) }}</span>
                </template>
              </el-table-column>
            </el-table>

            <div class="quick-wo-footer">
              <div class="quick-wo-sums">
                <span>本次核销合计 <b class="allocated">{{ money(allocatedTotal) }}</b></span>
                <span>
                  {{ unallocated < -0.001 ? '超出本次金额' : '尚未分配金额' }}
                  <b :class="unallocatedClass">{{ money(Math.abs(unallocated)) }}</b>
                </span>
              </div>
              <span>{{ writeoffFooterHint }}</span>
            </div>
          </div>
          <div v-if="writeoffTip" class="quick-wo-tip" :class="writeoffTip.type">{{ writeoffTip.text }}</div>
        </template>
      </div>
    </div>

    <template #footer>
      <div class="quick-footer">
        <div class="quick-foot-summary" :style="{ gridTemplateColumns: `repeat(${summaryMetrics.length}, minmax(0, 1fr))` }">
          <div v-for="item in summaryMetrics" :key="item.label" class="quick-foot-metric">
            <div class="k">{{ item.label }}</div>
            <div class="v" :class="item.cls" :title="item.value">{{ item.value }}</div>
          </div>
        </div>
        <div class="quick-foot-actions">
          <div class="quick-foot-hint">保存后将生成流水号，并同步更新公共账户余额与应收/应付核销记录</div>
          <div class="quick-foot-btns">
            <el-button @click="visible = false">取消</el-button>
            <el-button type="primary" :loading="saving" @click="save">确认登记</el-button>
          </div>
        </div>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { getPage } from '../api/crud'
import { getCompanyAccountOptions } from '../api/companyAccounts'
import { loadLookupData } from '../api/lookups'
import { getStoredUser } from '../utils/auth'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  flowType: { type: Number, default: 3 } // 3收款 / 4付款 / 5费用支出 / 6其他收入
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const TYPE_META = {
  3: { label: '收款', partnerLabel: '客户', accountLabel: '收款账户', amountLabel: '收款金额', payLabel: '收款方式', dir: 1 },
  4: { label: '付款', partnerLabel: '供应商', accountLabel: '付款账户', amountLabel: '付款金额', payLabel: '付款方式', dir: -1 },
  5: { label: '费用支出', partnerLabel: '费用对象', accountLabel: '付款账户', amountLabel: '费用金额', payLabel: '付款方式', dir: -1 },
  6: { label: '其他收入', partnerLabel: '往来对象', accountLabel: '收款账户', amountLabel: '收入金额', payLabel: '收款方式', dir: 1 }
}
const ICON_SVG = {
  receipt: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3v13"/><path d="m7 11 5 5 5-5"/><path d="M5 21h14"/></svg>',
  payment: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 21V8"/><path d="m7 13 5-5 5 5"/><path d="M5 3h14"/></svg>',
  expense: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 12V8H6a2 2 0 0 1 0-4h12v4"/><path d="M4 6v12a2 2 0 0 0 2 2h14v-4"/><path d="M18 12a2 2 0 0 0 0 4h4v-4Z"/></svg>',
  other: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3v3"/><path d="M12 18v3"/><path d="M3 12h3"/><path d="M18 12h3"/><path d="m5.6 5.6 2.1 2.1"/><path d="m16.3 16.3 2.1 2.1"/><path d="m18.4 5.6-2.1 2.1"/><path d="m7.7 16.3-2.1 2.1"/></svg>'
}
const typeTabs = [
  { value: 3, label: '收款', desc: '收客户货款/加工费', iconClass: 'receipt', icon: ICON_SVG.receipt },
  { value: 4, label: '付款', desc: '付供应商货款/加工费', iconClass: 'payment', icon: ICON_SVG.payment },
  { value: 5, label: '费用支出', desc: '房租/水电/物流/办公', iconClass: 'expense', icon: ICON_SVG.expense },
  { value: 6, label: '其他收入', desc: '利息/补贴/废料收入', iconClass: 'other', icon: ICON_SVG.other }
]
const expenseCategories = ['房租物业', '水电燃气', '工资社保', '物流运费', '办公采购', '加工费', '差旅招待', '其他费用']
const otherCategories = ['利息收入', '政府补贴', '废料收入', '赔款收入', '其他收入']
const payMethodsAll = [
  { value: 1, label: '银行转账' },
  { value: 2, label: '现金' },
  { value: 3, label: '微信/支付宝' },
  { value: 4, label: '承兑汇票' },
  { value: 5, label: '其他' }
]
const payMethodsSimple = payMethodsAll.filter(item => item.value !== 4)

const activeType = ref(3)
const loading = ref(false)
const saving = ref(false)
const banks = ref([])
const customers = ref([])
const suppliers = ref([])
const depts = ref([])
const ledgerDocs = reactive({ 3: [], 4: [] })

const form = reactive({
  partnerId: null,
  partnerType: null,
  contactName: '',
  contactPhone: '',
  amount: 0,
  bizDate: today(),
  deptId: null,
  accountId: null,
  payMethod: 1,
  invoiceNo: '',
  expenseCategory: '',
  expenseTarget: '',
  otherCategory: '',
  otherSource: '',
  remark: '',
  linkMode: 'writeoff',
  allocations: {}
})

const meta = computed(() => TYPE_META[activeType.value] || TYPE_META[3])
const isLinkType = computed(() => activeType.value === 3 || activeType.value === 4)
const writeoffTitle = computed(() => activeType.value === 4 ? '核销应付单据' : '核销应收单据')
const basicHint = computed(() => {
  if (activeType.value === 5) return '选择费用类别并填写收款方信息'
  if (activeType.value === 6) return '选择收入类别并填写来源'
  return '选择往来对象，自动带出联系人信息与未结单据'
})
const payMethodOptions = computed(() => (activeType.value === 5 || activeType.value === 6) ? payMethodsSimple : payMethodsAll)

const partnerOptions = computed(() => activeType.value === 3 ? customers.value : suppliers.value)
const currentPartner = computed(() => partnerOptions.value.find(item => Number(item.id) === Number(form.partnerId)) || null)
const selectedAccount = computed(() => banks.value.find(item => Number(item.id) === Number(form.accountId)) || null)
const amountValue = computed(() => Math.max(Number(form.amount) || 0, 0))
const balanceAfter = computed(() => {
  if (!selectedAccount.value) return 0
  const delta = meta.value.dir > 0 ? amountValue.value : -amountValue.value
  return Number((Number(selectedAccount.value.currentBalance || 0) + delta).toFixed(2))
})
const insufficient = computed(() => meta.value.dir < 0 && amountValue.value > 0 && balanceAfter.value < 0)

const partnerDocs = computed(() => {
  if (!isLinkType.value || !form.partnerId) return []
  const docs = ledgerDocs[activeType.value] || []
  return docs
    .filter(row => Number(row.partnerId) === Number(form.partnerId) && Number(row.settleStatus) !== 2 && Number(row.balance) > 0)
    .sort((a, b) => String(a.dueDate || a.bizDate || '').localeCompare(String(b.dueDate || b.bizDate || '')))
})
const docOutstandingTotal = computed(() => partnerDocs.value.reduce((sum, row) => sum + Number(row.balance || 0), 0))

function allocOf(row) {
  return Number(form.allocations[row.id] || 0)
}
const allocatedTotal = computed(() => partnerDocs.value.reduce((sum, row) => sum + Math.max(allocOf(row), 0), 0))
const unallocated = computed(() => Number((amountValue.value - allocatedTotal.value).toFixed(2)))
const unallocatedClass = computed(() => unallocated.value < -0.001 ? 'over' : (unallocated.value > 0.001 ? 'unallocated' : ''))
const writeoffFooterHint = computed(() => {
  if (unallocated.value > 0.001) {
    return `剩余 ${money(unallocated.value)} 将作为${activeType.value === 3 ? '预收款' : '预付款'}，不核销单据`
  }
  if (unallocated.value < -0.001) return '核销合计不能超过本次金额'
  return allocatedTotal.value > 0 ? '金额已全部分配到所选单据' : '尚未选择核销单据'
})
const writeoffTip = computed(() => {
  if (!isLinkType.value || form.linkMode !== 'writeoff' || !partnerDocs.value.length) return null
  const overDoc = partnerDocs.value.find(row => allocOf(row) > Number(row.balance) + 0.001)
  if (overDoc) {
    return { type: 'warn', text: `单据 ${overDoc.flowNo} 的本次核销金额不能超过未结金额 ${money(overDoc.balance)}。` }
  }
  if (unallocated.value < -0.001) {
    return { type: 'warn', text: `核销合计超出本次${meta.value.label}金额 ${money(Math.abs(unallocated.value))}，请调低「本次核销」金额。` }
  }
  if (unallocated.value > 0.001) {
    return {
      type: 'info',
      text: `本次${meta.value.label}还有 ${money(unallocated.value)} 未分配，保存后将作为${activeType.value === 3 ? '预收款' : '预付款'}处理，后续可继续核销其他单据。`
    }
  }
  return null
})

const summaryMetrics = computed(() => {
  const list = [
    { label: '业务类型', value: meta.value.label, cls: '' },
    { label: '收付账户', value: selectedAccount.value ? accountShortLabel(selectedAccount.value) : '未选择', cls: selectedAccount.value ? '' : 'muted' },
    { label: '本次金额', value: money(amountValue.value), cls: '' }
  ]
  if (isLinkType.value) {
    if (form.linkMode === 'none') {
      list.push({ label: '核销方式', value: '不核销', cls: 'muted' })
      list.push({ label: '未分配金额', value: money(amountValue.value) + '（预收付）', cls: 'orange' })
    } else {
      const over = unallocated.value < -0.001
      list.push({ label: '本次核销', value: money(allocatedTotal.value), cls: over ? 'red' : (allocatedTotal.value > 0 ? 'green' : 'muted') })
      list.push({
        label: over ? '超出本次金额' : '未分配金额',
        value: money(Math.abs(unallocated.value)),
        cls: over ? 'red' : (unallocated.value > 0.001 ? 'orange' : 'muted')
      })
    }
  } else {
    const category = activeType.value === 5 ? form.expenseCategory : form.otherCategory
    list.push({ label: activeType.value === 5 ? '费用类别' : '收入类别', value: category || '未选择', cls: category ? '' : 'muted' })
  }
  list.push({
    label: '账户变动后余额',
    value: money(balanceAfter.value),
    cls: insufficient.value ? 'red' : 'blue'
  })
  return list
})

watch(() => props.modelValue, async open => {
  if (!open) return
  activeType.value = [3, 4, 5, 6].includes(Number(props.flowType)) ? Number(props.flowType) : 3
  resetFormForType(activeType.value)
  await loadBaseData()
  initPartnerSelection(activeType.value)
})

function today() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

async function loadBaseData() {
  loading.value = true
  try {
    const [bankRes, unitRows, supplierRows, deptRows, receivableDocs, payableDocs] = await Promise.all([
      getCompanyAccountOptions().catch(() => null),
      loadLookupData('units').catch(() => []),
      loadLookupData('suppliers').catch(() => []),
      loadLookupData('depts').catch(() => []),
      loadLedgerDocs(3).catch(() => []),
      loadLedgerDocs(4).catch(() => [])
    ])
    if (bankRes?.data?.code === 0) banks.value = bankRes.data.data || []
    customers.value = (unitRows || []).map(row => ({
      id: Number(row.id),
      code: row.unitCode || row.code || '',
      name: row.unitName || row.name || '',
      contact: row.contact || '',
      phone: row.phone || ''
    }))
    suppliers.value = (supplierRows || []).map(row => ({
      id: Number(row.id),
      code: row.supCode || row.code || '',
      name: row.supName || row.name || '',
      contact: row.contact || '',
      phone: row.phone || ''
    }))
    depts.value = (deptRows || []).map(row => ({
      id: Number(row.id),
      deptName: row.deptName || row.shortName || row.deptCode || '未命名部门'
    }))
    ledgerDocs[3] = receivableDocs
    ledgerDocs[4] = payableDocs
    if (!form.deptId) {
      const user = getStoredUser()
      const userDeptId = user?.deptId ? Number(user.deptId) : null
      form.deptId = depts.value.some(item => item.id === userDeptId) ? userDeptId : null
    }
    if (!form.accountId) form.accountId = defaultAccountId()
    syncPayMethodByAccount(selectedAccount.value)
  } finally {
    loading.value = false
  }
}

async function loadLedgerDocs(type) {
  const api = type === 3 ? '/fin/receivables' : '/fin/payables'
  const response = await getPage(api, { current: 1, size: 200 })
  if (response.data?.code !== 0) return []
  const records = response.data?.data?.records || []
  return records.map(row => {
    const total = Number(row.taxInclusive ?? (Number(row.amount || 0) + Number(row.taxAmount || 0)))
    const settled = Number(row.settledAmount || 0)
    const balance = row.balance !== null && row.balance !== undefined ? Number(row.balance) : Math.max(total - settled, 0)
    return {
      id: Number(row.id),
      flowNo: row.flowNo || '',
      sourceNo: row.sourceNo || '',
      partnerId: Number(row.partnerId || 0),
      partnerName: row.partnerName || '',
      bizDate: row.bizDate || '',
      dueDate: row.dueDate || row.bizDate || '',
      total,
      balance: Number.isFinite(balance) ? Math.max(balance, 0) : 0,
      settleStatus: Number(row.settleStatus || 0)
    }
  }).filter(row => row.id && row.settleStatus !== 2 && row.balance > 0)
}

function resetFormForType(type) {
  form.partnerId = null
  form.partnerType = type === 3 ? 1 : (type === 4 ? 2 : 4)
  form.contactName = ''
  form.contactPhone = ''
  form.amount = 0
  form.bizDate = today()
  form.deptId = null
  form.accountId = defaultAccountId()
  form.payMethod = 1
  form.invoiceNo = ''
  form.expenseCategory = ''
  form.expenseTarget = ''
  form.otherCategory = ''
  form.otherSource = ''
  form.remark = ''
  form.linkMode = 'writeoff'
  form.allocations = {}
}

function initPartnerSelection() {
  // 保持未选中往来对象，由用户主动选择后带出联系人、未结单据
  form.partnerId = null
  form.contactName = ''
  form.contactPhone = ''
  form.allocations = {}
  if (!form.accountId) form.accountId = defaultAccountId()
}

function defaultAccountId() {
  const list = banks.value || []
  const hit = list.find(item => Number(item.isDefault) === 1) || list[0]
  return hit ? hit.id : null
}

function switchType(type) {
  if (activeType.value === type) return
  activeType.value = type
  resetFormForType(type)
  const userDeptId = getStoredUser()?.deptId ? Number(getStoredUser().deptId) : null
  form.deptId = depts.value.some(item => item.id === userDeptId) ? userDeptId : null
  syncPayMethodByAccount(selectedAccount.value)
}

function onPartnerChange(id) {
  const partner = partnerOptions.value.find(item => Number(item.id) === Number(id))
  form.partnerId = partner ? partner.id : null
  form.partnerType = activeType.value === 3 ? 1 : (activeType.value === 4 ? 2 : 4)
  form.contactName = partner?.contact || ''
  form.contactPhone = partner?.phone || ''
  form.allocations = {}
}

function onAccountChange(id) {
  form.accountId = id
  syncPayMethodByAccount(selectedAccount.value)
}

function syncPayMethodByAccount(acc) {
  if (!acc) return
  const type = Number(acc.accountType || 1)
  if (type === 2) form.payMethod = 2
  else if (type === 3 || type === 4) form.payMethod = 3
  else if (type === 5) form.payMethod = 5
  else form.payMethod = 1
}

function accountTypeLabel(acc) {
  return { 1: '银行账户', 2: '现金账户', 3: '微信账户', 4: '支付宝账户', 5: '其他虚拟账户' }[Number(acc?.accountType || 1)] || '银行账户'
}
function accountFormLabel(acc) {
  if (Number(acc?.accountForm) === 2) return '虚拟账户 · ' + accountTypeLabel(acc)
  return accountTypeLabel(acc)
}
function accountTail(acc) {
  if (Number(acc?.accountForm) === 2 || !acc?.accountNo) return ''
  return String(acc.accountNo).slice(-4)
}
function accountShortLabel(acc) {
  const tail = accountTail(acc)
  return `${acc.accountName || '账户'}${tail ? '（' + tail + '）' : ''}`
}
function accountOptionLabel(acc) {
  return `${accountShortLabel(acc)} · ${accountFormLabel(acc)} · 余额 ${money(acc.currentBalance)}`
}

function setLinkMode(mode) {
  form.linkMode = mode
}
function toggleDoc(row, checked) {
  form.allocations[row.id] = checked ? Number(row.balance) : 0
}
function setAlloc(row, val) {
  const num = Number(val)
  form.allocations[row.id] = Number.isFinite(num) && num > 0 ? num : 0
}
function clearAllocations() {
  partnerDocs.value.forEach(row => { form.allocations[row.id] = 0 })
}
function autoAllocate() {
  if (amountValue.value <= 0) {
    ElMessage.warning('请先输入本次金额')
    return
  }
  let remaining = amountValue.value
  form.allocations = {}
  partnerDocs.value.forEach(row => {
    const take = Math.min(Number(row.balance), remaining)
    if (take > 0) {
      form.allocations[row.id] = Number(take.toFixed(2))
      remaining = Number((remaining - take).toFixed(2))
    } else {
      form.allocations[row.id] = 0
    }
  })
}
function dueTag(row) {
  const due = row.dueDate || row.bizDate
  if (!due) return { text: '', type: 'info' }
  const todayStr = today()
  const diff = Math.round((new Date(todayStr + 'T00:00:00') - new Date(due + 'T00:00:00')) / 86400000)
  if (diff > 0) return { text: `逾期 ${diff} 天`, type: 'danger' }
  if (diff === 0) return { text: '今天到期', type: 'warning' }
  if (diff >= -7) return { text: `${Math.abs(diff)} 天后到期`, type: 'warning' }
  return { text: '未到期', type: 'info' }
}
function remainingClass(row) {
  const remaining = Number(row.balance) - allocOf(row)
  if (remaining < -0.001) return 'rem-neg'
  if (Math.abs(remaining) <= 0.001) return 'rem-zero'
  return 'rem-muted'
}
function woRowClass({ row }) {
  return allocOf(row) > Number(row.balance) + 0.001 ? 'invalid-row' : ''
}

function money(value) {
  const num = Number(value || 0)
  return '¥' + num.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function save() {
  const amount = amountValue.value
  if (!form.bizDate) return ElMessage.warning('请选择业务日期')
  if (!(amount > 0)) return ElMessage.warning(`请输入大于 0 的${meta.value.amountLabel}`)
  if (isLinkType.value) {
    if (!form.partnerId) return ElMessage.warning(`请选择${meta.value.partnerLabel}`)
  }
  if (activeType.value === 5 && !form.expenseCategory) return ElMessage.warning('请选择费用类别')
  if (activeType.value === 6 && !form.otherCategory) return ElMessage.warning('请选择收入类别')
  if (!form.accountId) return ElMessage.warning('请选择收付账户')
  if (insufficient.value) {
    return ElMessage.warning(`账户余额不足，还差 ${money(Math.abs(balanceAfter.value))}，请更换账户或先做账户调度`)
  }

  const allocations = []
  if (isLinkType.value && form.linkMode === 'writeoff') {
    for (const row of partnerDocs.value) {
      const value = Number(allocOf(row).toFixed(2))
      if (value < 0) return ElMessage.warning('核销金额不能为负数')
      if (value > Number(row.balance) + 0.001) {
        return ElMessage.warning(`单据 ${row.flowNo} 的本次核销金额不能超过未结金额 ${money(row.balance)}`)
      }
      if (value > 0) allocations.push({ sourceFlowId: row.id, amount: value })
    }
    const total = allocations.reduce((sum, item) => sum + item.amount, 0)
    if (total > amount + 0.001) return ElMessage.warning(`核销合计 ${money(total)} 超过本次金额 ${money(amount)}`)
  }

  saving.value = true
  try {
    const partner = currentPartner.value
    const categoryName = activeType.value === 5 ? form.expenseCategory : (activeType.value === 6 ? form.otherCategory : null)
    const partnerName = isLinkType.value
      ? (partner?.name || '')
      : (activeType.value === 5 ? (form.expenseTarget.trim() || categoryName) : (form.otherSource.trim() || categoryName))
    const response = await http.post('/fin/flows/quick-record', {
      flowType: activeType.value,
      deptId: form.deptId || null,
      partnerType: isLinkType.value ? (activeType.value === 3 ? 1 : 2) : 4,
      partnerId: isLinkType.value ? form.partnerId : null,
      partnerName: partnerName || '',
      contactName: isLinkType.value ? (form.contactName || null) : null,
      contactPhone: isLinkType.value ? (form.contactPhone || null) : null,
      amount,
      bizDate: form.bizDate,
      accountId: form.accountId || null,
      payMethod: form.payMethod,
      sourceFlowId: allocations.length ? allocations[0].sourceFlowId : null,
      allocations,
      invoiceNo: form.invoiceNo?.trim() || null,
      categoryName,
      remark: form.remark?.trim() || null
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '登记失败')
    ElMessage.success(response.data?.message || '资金流水已登记')
    emit('saved')
    visible.value = false
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '登记失败')
  } finally {
    saving.value = false
  }
}
</script>

<style>
.fin-quick-dialog.el-dialog {
  border-radius: 14px;
  overflow: hidden;
  padding: 0;
}
.fin-quick-dialog .el-dialog__header {
  padding: 16px 22px;
  margin: 0;
  border-bottom: 1px solid #e5eaf1;
}
.fin-quick-dialog .el-dialog__body {
  padding: 18px 22px 6px;
  max-height: calc(92vh - 188px);
  overflow-y: auto;
}
.fin-quick-dialog .el-dialog__footer {
  padding: 11px 22px 13px;
  border-top: 1px solid #e5eaf1;
  background: #fbfcfe;
}
.quick-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; }
.quick-title { font-size: 17px; font-weight: 600; color: #1f2d3d; line-height: 1.4; }
.quick-sub { margin-top: 4px; color: #7b8798; font-size: 12px; }
.quick-close { border: 0; background: transparent; font-size: 24px; color: #8b98aa; cursor: pointer; line-height: 1; padding: 0 4px; }
.quick-close:hover { color: #4c5d70; }
.quick-body { color: #1f2d3d; }
.quick-type-tabs { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; margin-bottom: 18px; }
.quick-type-card { display: flex; align-items: center; gap: 10px; padding: 11px 12px; border: 1px solid #e5eaf1; border-radius: 10px; cursor: pointer; transition: all .15s; background: #fff; }
.quick-type-card:hover { border-color: #b9cdf3; }
.quick-type-card.active { border-color: #2563eb; background: #f3f7ff; box-shadow: 0 0 0 2px rgba(37, 99, 235, .09); }
.quick-type-icon { width: 34px; height: 34px; border-radius: 9px; display: grid; place-items: center; flex-shrink: 0; }
.quick-type-icon.receipt { background: #edf9f4; color: #0f9f6e; }
.quick-type-icon.payment { background: #eff5ff; color: #2563eb; }
.quick-type-icon.expense { background: #fff7e6; color: #d98b1f; }
.quick-type-icon.other { background: #f3eeff; color: #7c4dcc; }
.quick-type-name { font-size: 14px; font-weight: 600; color: #1f2d3d; }
.quick-type-desc { font-size: 11px; color: #7b8798; margin-top: 2px; }
.quick-section { margin-bottom: 18px; }
.quick-section-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 10px; }
.quick-section-title { display: flex; align-items: center; gap: 8px; font-size: 14px; font-weight: 600; color: #1f2d3d; }
.quick-step { width: 20px; height: 20px; border-radius: 6px; background: #eff5ff; color: #2563eb; display: grid; place-items: center; font-size: 12px; font-weight: 700; }
.quick-section-sub { color: #7b8798; font-size: 12px; }
.quick-form-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px 14px; }
.quick-form-item { display: flex; flex-direction: column; gap: 5px; min-width: 0; }
.quick-form-item.quick-span-2 { grid-column: span 2; }
.quick-form-item.quick-full { grid-column: 1 / -1; }
.quick-form-item label { font-size: 12px; color: #617083; }
.quick-form-item label em { color: #e05252; font-style: normal; margin-right: 2px; }
.quick-amount-input .el-input__inner { text-align: right; font-weight: 600; font-size: 15px; }
.quick-amount-hint { height: 32px; display: flex; align-items: center; gap: 4px; padding: 0 11px; border: 1px dashed #d8e0eb; border-radius: 4px; background: #f8fafc; color: #2563eb; font-variant-numeric: tabular-nums; }
.quick-amount-hint b { font-size: 14px; }
.quick-account-card { margin-top: 12px; border: 1px solid #dbe7fb; background: #f8fbff; border-radius: 10px; padding: 13px 15px; }
.quick-account-card.warn { border-color: #f3c4c0; background: #fff7f6; }
.quick-account-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; margin-bottom: 10px; flex-wrap: wrap; }
.quick-account-title { display: flex; align-items: center; gap: 8px; font-weight: 600; color: #1f2d3d; flex-wrap: wrap; }
.quick-account-meta { color: #7b8798; font-size: 12px; }
.quick-badge { display: inline-block; padding: 2px 7px; border-radius: 5px; font-size: 11px; line-height: 18px; font-weight: 400; }
.quick-badge.blue { color: #2563eb; background: #eff5ff; }
.quick-badge.green { color: #0f9f6e; background: #edf9f4; }
.quick-badge.gray { color: #738195; background: #f0f3f7; }
.quick-balance-strip { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; }
.quick-balance-cell { background: #fff; border: 1px solid #e5eefb; border-radius: 8px; padding: 9px 11px; }
.quick-balance-cell .k { color: #7b8798; font-size: 11px; margin-bottom: 4px; }
.quick-balance-cell .v { font-size: 17px; font-weight: 700; color: #22364f; font-variant-numeric: tabular-nums; }
.quick-balance-cell .v.plus { color: #0f9f6e; }
.quick-balance-cell .v.minus { color: #e05252; }
.quick-balance-cell.after { border-color: #cfe0fb; background: #f2f7ff; }
.quick-balance-cell.after .v { color: #2563eb; }
.quick-account-warn { margin-top: 9px; color: #e05252; font-size: 12px; line-height: 1.6; }
.quick-wo-toggle { display: inline-flex; background: #f1f4f8; border-radius: 8px; padding: 3px; gap: 2px; }
.quick-wo-toggle button { border: 0; background: transparent; padding: 6px 11px; border-radius: 6px; cursor: pointer; font-size: 12px; color: #637386; }
.quick-wo-toggle button.active { background: #fff; color: #2563eb; font-weight: 600; box-shadow: 0 1px 4px rgba(31, 45, 61, .1); }
.quick-no-wo { border: 1px dashed #cddbee; background: #f9fbff; border-radius: 10px; padding: 13px 14px; color: #5e728a; font-size: 12px; line-height: 1.75; }
.quick-wo-box { border: 1px solid #e5eaf1; border-radius: 10px; overflow: hidden; }
.quick-wo-toolbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; padding: 10px 12px; background: #fafcff; flex-wrap: wrap; }
.quick-wo-stats { display: flex; align-items: center; gap: 14px; color: #617083; font-size: 12px; flex-wrap: wrap; }
.quick-wo-stats b { color: #263a52; font-size: 13px; }
.quick-wo-actions { display: flex; gap: 6px; }
.quick-wo-table .el-table__cell { padding: 6px 0; }
.quick-wo-table .invalid-row td { background: #fff9f8 !important; }
.quick-flow-no { color: #2563eb; font-weight: 600; }
.quick-alloc-input { width: 112px; }
.quick-alloc-input.invalid .el-input__wrapper { border-color: #e05252; background: #fff4f3; box-shadow: 0 0 0 1px #e05252 inset; }
.quick-alloc-input.invalid .el-input__inner { color: #e05252; }
.quick-wo-table .due-tag { margin-left: 4px; }
.quick-wo-table .rem-zero { color: #0f9f6e; font-weight: 600; }
.quick-wo-table .rem-muted { color: #8b98aa; }
.quick-wo-table .rem-neg { color: #e05252; font-weight: 600; }
.quick-wo-footer { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; padding: 10px 12px; border-top: 1px solid #e5eaf1; background: #fbfcfe; font-size: 12px; color: #617083; }
.quick-wo-sums { display: flex; gap: 18px; flex-wrap: wrap; }
.quick-wo-footer b { font-size: 14px; color: #22364f; }
.quick-wo-footer b.allocated { color: #0f9f6e; }
.quick-wo-footer b.unallocated { color: #d98b1f; }
.quick-wo-footer b.over { color: #e05252; }
.quick-wo-tip { padding: 9px 12px; border-radius: 8px; font-size: 12px; line-height: 1.6; margin-top: 9px; }
.quick-wo-tip.info { background: #f2f7ff; border: 1px solid #dce8fb; color: #466183; }
.quick-wo-tip.warn { background: #fff1f0; border: 1px solid #f3c4c0; color: #a1332d; }
.quick-footer { text-align: left; }
.quick-foot-summary { display: grid; gap: 8px; margin-bottom: 10px; }
.quick-foot-metric { padding: 7px 10px; border-radius: 8px; background: #fff; border: 1px solid #e8eef6; min-width: 0; }
.quick-foot-metric .k { color: #7b8798; font-size: 11px; margin-bottom: 3px; white-space: nowrap; }
.quick-foot-metric .v { font-size: 14px; font-weight: 700; color: #22364f; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; font-variant-numeric: tabular-nums; }
.quick-foot-metric .v.green { color: #0f9f6e; }
.quick-foot-metric .v.red { color: #e05252; }
.quick-foot-metric .v.orange { color: #c47a10; }
.quick-foot-metric .v.blue { color: #2563eb; }
.quick-foot-metric .v.muted { color: #7b8798; font-weight: 500; font-size: 13px; }
.quick-foot-actions { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.quick-foot-hint { color: #93a0b1; font-size: 11px; }
.quick-foot-btns { display: flex; gap: 9px; }
@media (max-width: 880px) {
  .quick-type-tabs { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .quick-form-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .quick-foot-summary { grid-template-columns: repeat(3, minmax(0, 1fr)) !important; }
}
@media (max-width: 640px) {
  .quick-form-grid { grid-template-columns: 1fr; }
  .quick-form-item.quick-span-2 { grid-column: auto; }
  .quick-balance-strip { grid-template-columns: 1fr; }
  .quick-foot-summary { grid-template-columns: repeat(2, minmax(0, 1fr)) !important; }
  .quick-foot-actions { align-items: flex-end; flex-direction: column; }
}
</style>