<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="880px" append-to-body destroy-on-close>
    <div class="picker-search">
      <el-input
        v-model="keyword"
        :placeholder="searchPlaceholder"
        clearable
        @keyup.enter="search"
        @clear="search"
      />
      <el-button type="primary" @click="search">查询</el-button>
    </div>
    <div v-loading="loading" class="picker-body">
      <el-empty v-if="!loading && !records.length" :description="'没有找到可关联的' + sourceLabel" />
      <div v-else class="picker-grid">
        <div
          v-for="row in records"
          :key="row.id"
          class="picker-card"
          :class="{ 'is-used': !!row.ledgerNo, 'is-active': selectedId === row.id }"
          @click="choose(row)"
        >
          <div class="card-head">
            <span class="card-no">{{ row.sourceNo }}</span>
            <div class="card-tags">
              <el-tag v-if="row.ledgerNo" size="small" type="info">已生成{{ ledgerLabel }}</el-tag>
              <el-tag v-else size="small" type="success">{{ statusText(row.status) }}</el-tag>
            </div>
          </div>
          <div class="card-line">
            <span class="line-label">{{ partnerLabel }}</span>
            <span class="line-value">{{ row.partnerCode || '—' }} · {{ row.partnerName || '未关联档案' }}</span>
          </div>
          <div class="card-line">
            <span class="line-label">金额</span>
            <span class="line-value">未税 {{ money(row.amount) }} · 价税 {{ money(row.amountTax) }}（{{ rateText(row.taxRate) }}）</span>
          </div>
          <div class="card-line">
            <span class="line-label">日期</span>
            <span class="line-value">{{ row.bizDate || '—' }} · {{ typeText(row.bizType) }}</span>
          </div>
          <div v-if="row.ledgerNo" class="card-used-tip">已生成{{ ledgerLabel }} {{ row.ledgerNo }}，不能重复新增</div>
        </div>
      </div>
    </div>
    <div class="picker-pager">
      <el-pagination
        layout="total, prev, pager, next"
        :total="total"
        :current-page="current"
        :page-size="size"
        @current-change="onPageChange"
      />
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  flowType: { type: Number, default: 1 }, // 1 应收（选订单）/ 2 应付（选采购单）
  selectedId: { type: Number, default: null }
})
const emit = defineEmits(['update:modelValue', 'select'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const loading = ref(false)
const keyword = ref('')
const current = ref(1)
const size = ref(8)
const total = ref(0)
const records = ref([])

const isReceivable = computed(() => props.flowType === 1)
const sourceLabel = computed(() => isReceivable.value ? '订单' : '采购单')
const ledgerLabel = computed(() => isReceivable.value ? '应收' : '应付')
const partnerLabel = computed(() => isReceivable.value ? '客户' : '供应商')
const dialogTitle = computed(() => '选择' + sourceLabel.value)
const searchPlaceholder = computed(() => isReceivable.value
  ? '输入客户编码 / 客户名称 / 订单号模糊查询'
  : '输入供应商编码 / 供应商名称 / 采购单号模糊查询')

const orderStatusMap = {
  10: '初始', 15: '待复议', 20: '已审核', 30: '样衣生成中', 40: '样衣已完成', 50: '待生产',
  60: '生产中', 70: '生产完成', 80: '已关闭', 85: '暂停', 90: '部分交付', 95: '已完成', 96: '延期'
}
const poStatusMap = { 1: '待审', 2: '已审', 3: '部分到货', 4: '已到货', 5: '已入库', 6: '取消' }
const orderTypeMap = { 1: '内销订单', 2: '加工单', 3: '返单' }
const poTypeMap = { 1: '面料', 2: '辅料', 3: '包装', 4: '外协' }

function statusText(status) {
  const map = isReceivable.value ? orderStatusMap : poStatusMap
  return map[Number(status)] || '状态' + status
}
function typeText(type) {
  const map = isReceivable.value ? orderTypeMap : poTypeMap
  return map[Number(type)] || '—'
}
function rateText(rate) {
  const value = Number(rate || 0)
  return value > 0 ? (value * 100).toFixed(value * 100 % 1 === 0 ? 0 : 2) + '%' : '0%'
}
function money(value) {
  return '¥' + Number(value || 0).toFixed(2)
}

async function load() {
  loading.value = true
  try {
    const response = await http.get('/fin/ledger-sources', {
      params: {
        type: props.flowType,
        keyword: keyword.value ? keyword.value.trim() : undefined,
        current: current.value,
        size: size.value
      }
    })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '查询失败')
    const page = response.data?.data || {}
    records.value = page.records || []
    total.value = Number(page.total || 0)
  } catch (error) {
    records.value = []
    total.value = 0
    ElMessage.error(error?.response?.data?.message || error.message || '查询失败')
  } finally {
    loading.value = false
  }
}
function search() {
  current.value = 1
  load()
}
function onPageChange(page) {
  current.value = page
  load()
}
function choose(row) {
  if (row.ledgerNo) {
    ElMessage.warning('该' + sourceLabel.value + '已生成' + ledgerLabel.value + ' ' + row.ledgerNo + '，请勿重复新增')
    return
  }
  emit('select', row)
  visible.value = false
}

watch(() => props.modelValue, open => {
  if (!open) return
  keyword.value = ''
  current.value = 1
  load()
})
</script>

<style scoped>
.picker-search{display:flex;gap:8px;margin-bottom:12px}
.picker-body{min-height:240px}
.picker-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
.picker-card{border:1px solid #dcdfe6;border-radius:6px;padding:10px 12px;cursor:pointer;background:#fff;transition:border-color .15s,box-shadow .15s}
.picker-card:hover{border-color:#409eff;box-shadow:0 2px 8px rgba(64,158,255,.15)}
.picker-card.is-active{border-color:#409eff;background:#f2f8ff}
.picker-card.is-used{background:#f7f8fa;border-style:dashed;cursor:not-allowed}
.picker-card.is-used:hover{border-color:#c0c4cc;box-shadow:none}
.card-head{display:flex;align-items:center;justify-content:space-between;margin-bottom:6px}
.card-no{font-weight:600;font-size:14px;color:#1f2d3d}
.card-line{display:flex;gap:6px;font-size:12px;line-height:22px;color:#52657c}
.line-label{flex:0 0 52px;color:#909399}
.line-value{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.card-used-tip{margin-top:4px;font-size:12px;color:#909399}
.picker-pager{display:flex;justify-content:flex-end;margin-top:12px}
</style>
