<template>
  <div class="qr-scan">
    <div class="scan-head">
      <div class="scan-brand">成泰服饰 · 扫码计件</div>
      <el-tag v-if="detail.status" :type="statusType(detail.status)" effect="dark" size="small">{{ detail.statusName }}</el-tag>
    </div>

    <div v-if="loading" class="scan-loading">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>正在读取二维码…</span>
    </div>

    <template v-else-if="detail.qrNo">
      <div class="hero-card">
        <div class="hero-order">订单 {{ detail.orderNo || '—' }}</div>
        <div class="hero-style">{{ detail.styleCode || '—' }} {{ detail.styleName || '' }}</div>
        <div class="hero-stage">当前阶段工序：{{ detail.allowedStageName || (detail.canAudit ? '全部工序（管理查看）' : '未配置') }}</div>
        <div class="hero-pack">
          <span class="hero-pack-num">{{ num(detail.packQty) }}</span>
          <span class="hero-pack-unit">件 / 包</span>
        </div>
        <div class="hero-sub">
          总 {{ num(detail.totalQty) }} 件 · 共 {{ detail.packTotal }} 包 · 末包 {{ num(detail.lastPackQty) }} 件
        </div>
      </div>

      <div class="info-card">
        <div class="info-row"><span>二维码编号</span><b>{{ detail.qrNo }}</b></div>
        <div class="info-row"><span>订单号</span><b>{{ detail.orderNo || '—' }}</b></div>
        <div class="info-row"><span>款号 / 款名</span><b>{{ detail.styleCode || '—' }} {{ detail.styleName || '' }}</b></div>
        <div class="info-row"><span>总件数</span><b>{{ num(detail.totalQty) }} 件</b></div>
        <div class="info-row"><span>分包量</span><b>{{ num(detail.packQty) }} 件 / 包</b></div>
        <div class="info-row"><span>共</span><b>{{ detail.packTotal }} 包（末包 {{ num(detail.lastPackQty) }} 件）</b></div>
        <div class="info-row"><span>报工人</span><b>{{ detail.currentStaffName || '—' }}</b></div>
        <div class="info-row"><span>所属部门</span><b>{{ detail.currentDeptName || '—' }}</b></div>
        <div class="info-row"><span>可报工阶段工序</span><b>{{ detail.allowedStageName || (detail.canAudit ? '全部工序（管理查看）' : '未配置') }}</b></div>
      </div>

      <!-- 标红提示：后道超前道，只提示不拦截 -->
      <div v-for="(warn, idx) in warnings" :key="idx" class="warn-box">
        <div class="warn-title">⚠ 需人工干预</div>
        <div class="warn-text">{{ warn }}</div>
      </div>

      <div class="action-card">
        <template v-if="canOperate">
          <div class="action-label">选择今日工作工序{{ detail.allowedStageName ? `（${detail.allowedStageName}）` : '' }}</div>
          <el-select v-model="selectedId" size="large" style="width: 100%" placeholder="请选择要报工的工序">
            <el-option v-for="p in scanOptions" :key="p.id" :value="p.id"
                       :label="`${p.processName} · ${p.stageName || ''} · 剩 ${num(p.qtyRemain)} 件 · 第 ${p.nextPackNo}/${p.packTotal} 包`" />
          </el-select>

          <div v-if="selected" class="selected-box">
            <div class="selected-line">
              本次确认将记录 <b>{{ num(selected.nextQty) }}</b> 件（第 {{ selected.nextPackNo }} 包）
            </div>
            <div class="selected-sub">
              已做 {{ num(selected.qtyDone) }} / {{ num(selected.qtyPlan) }} 件，做完本次还剩
              {{ num(Math.max(0, Number(selected.qtyRemain) - Number(selected.nextQty))) }} 件 · 单价 {{ money(selected.piecePrice) }} 元/件
            </div>
            <div v-if="selected.exceeded" class="selected-warn">
              ⚠ {{ selected.warnText }}（可继续报工，仅提醒组长关注）
            </div>
          </div>

          <el-button type="primary" size="large" class="action-btn" :loading="submitting"
                     :disabled="!selected" @click="doScan">
            确认报工{{ selected ? `（本包 ${num(selected.nextQty)} 件）` : '' }}
          </el-button>
          <p class="action-tip">
            每次确认固定扣一包，不可手填数量；不点确认直接离开页面不会记录任何数据。提交后需组长确认才计入工资。
          </p>
        </template>
        <template v-else-if="Number(detail.status) === 3">
          <p class="action-done">该二维码所有工序已全部做完，无需再报工。</p>
        </template>
        <template v-else-if="Number(detail.status) === 4">
          <p class="action-done">该二维码已作废，请核对标签或联系组长。</p>
        </template>
        <template v-else-if="detail.allowedProcessStage">
          <p class="action-done">该款没有「{{ detail.allowedStageName }}」阶段工序下的可报工工序。</p>
        </template>
        <template v-else-if="!detail.stageConfigured && !detail.canAudit">
          <p class="action-done">当前部门【{{ detail.currentDeptName || '未分配部门' }}】未配置阶段工序，请联系管理员在“员工与组织 → 部门管理”中设置“阶段工序”。</p>
        </template>
        <template v-else>
          <p class="action-done">当前没有可报工的工序。</p>
        </template>
      </div>

      <div class="process-card">
        <div class="card-title">{{ detail.allowedStageName ? detail.allowedStageName + '阶段工序进度' : (detail.canAudit ? '各工序进度' : '本部门工序进度') }}</div>
        <div v-if="!(detail.processes || []).length" class="empty-tip">{{ detail.stageConfigured ? '该款没有当前阶段工序下的工序' : '当前部门未配置阶段工序' }}</div>
        <div v-for="p in detail.processes" :key="p.id" class="process-row" :class="{ exceeded: p.exceeded }">
          <div class="process-head">
            <div class="process-name">
              <span class="seq">{{ p.seqNo }}</span>{{ p.processName }}
              <span class="stage">{{ p.stageName }}</span>
            </div>
            <el-tag size="small" effect="plain"
                    :type="p.status === 2 ? 'success' : p.status === 1 ? 'warning' : 'info'">
              {{ p.statusName }}
            </el-tag>
          </div>
          <div class="process-bar">
            <div class="process-bar-inner" :style="{ width: percent(p) + '%' }"></div>
          </div>
          <div class="process-meta">
            <span>已做 <b>{{ num(p.qtyDone) }}</b> / {{ num(p.qtyPlan) }} 件</span>
            <span>剩 {{ num(p.qtyRemain) }} 件</span>
            <span>包 {{ p.packDone }}/{{ p.packTotal }}</span>
          </div>
          <div v-if="p.exceeded" class="process-warn">{{ p.warnText }}</div>
        </div>
      </div>

      <div v-if="detail.canAudit" class="scan-card">
        <div class="card-title">最近扫码记录（组长可撤销）</div>
        <div v-if="!detail.scans.length" class="empty-tip">暂无扫码记录</div>
        <div v-for="s in detail.scans" :key="s.scanId" class="scan-row">
          <div class="scan-info">
            <div class="scan-line1">
              <b>{{ s.processName }}</b> · {{ num(s.qty) }} 件
              <span v-if="Number(s.packNo) > 0"> · 第 {{ s.packNo }} 包</span>
              <span v-else> · 手动扣减</span>
            </div>
            <div class="scan-line2">
              {{ s.staffName || '—' }} · {{ s.createdAt || s.workDate }} · {{ s.reportStatusName || '—' }}
              <span v-if="s.status === 2"> · 已撤销</span>
            </div>
          </div>
          <el-button v-if="s.status === 1" link type="danger" size="small" @click="doRevoke(s)">撤销</el-button>
        </div>
      </div>

      <div class="scan-foot">
        <el-button link type="primary" @click="reload">刷新</el-button>
        <el-button link @click="goMyReport">去我的报工</el-button>
      </div>
    </template>

    <div v-else class="scan-error">
      <p>{{ errorText || '没有读取到二维码信息' }}</p>
      <el-button type="primary" @click="reload">重试</el-button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getQrCodeByNo, scanQrCode, revokeQrScan } from '../api/qrCodes'
import { isAuthenticated } from '../utils/auth'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const errorText = ref('')
const detail = ref({})
const selectedId = ref(null)

const scanOptions = computed(() => (detail.value.processes || []).filter(p => {
  if (!p.canScan) return false
  const allowed = detail.value.allowedProcessStage
  return allowed === null || allowed === undefined || allowed === '' || Number(p.processStage) === Number(allowed)
}))
const selected = computed(() => scanOptions.value.find(p => p.id === selectedId.value) || null)
const warnings = computed(() => (detail.value.processes || []).filter(p => p.exceeded).map(p => p.warnText))
const canOperate = computed(() => {
  const status = Number(detail.value.status || 0)
  return (status === 1 || status === 2) && scanOptions.value.length > 0
})

function num(value) {
  const n = Number(value || 0)
  return Number.isInteger(n) ? String(n) : n.toFixed(2)
}

function money(value) {
  return Number(value || 0).toFixed(2)
}

function percent(p) {
  const plan = Number(p.qtyPlan || 0)
  if (plan <= 0) return 0
  return Math.min(100, Math.max(0, (Number(p.qtyDone || 0) / plan) * 100))
}

function statusType(status) {
  return { 1: 'info', 2: 'warning', 3: 'success', 4: 'danger' }[Number(status)] || 'info'
}

function pickDefault() {
  const list = scanOptions.value
  if (!list.length) {
    selectedId.value = null
    return
  }
  if (!list.some(p => p.id === selectedId.value)) {
    selectedId.value = list[0].id
  }
}

async function reload() {
  loading.value = true
  errorText.value = ''
  try {
    const code = String(route.params.code || '')
    const response = await getQrCodeByNo(code)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '读取二维码失败')
    detail.value = response.data?.data || {}
    pickDefault()
  } catch (error) {
    errorText.value = error?.response?.data?.message || error.message || '读取二维码失败'
    detail.value = {}
  } finally {
    loading.value = false
  }
}

async function doScan() {
  const process = selected.value
  if (!process) {
    ElMessage.warning('请选择要报工的工序')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认报工「${process.processName}」本包 ${num(process.nextQty)} 件？确认后该工序扣减一包，并生成一条待组长确认的报工。`,
      '确认报工',
      { type: 'info', confirmButtonText: '确认报工', cancelButtonText: '再看看' }
    )
  } catch {
    // 不点确认：不记录任何数据
    return
  }
  submitting.value = true
  try {
    const response = await scanQrCode({ qrNo: detail.value.qrNo, qrProcessId: process.id })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '报工失败')
    ElMessage.success(`已记录 ${num(process.nextQty)} 件，等待组长确认`)
    detail.value = response.data?.data || {}
    pickDefault()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '报工失败')
  } finally {
    submitting.value = false
  }
}

async function doRevoke(scan) {
  try {
    await ElMessageBox.confirm(
      `确认撤销 ${scan.staffName || '该工人'} 的「${scan.processName}」${num(scan.qty)} 件？撤销后进度回退。`,
      '撤销扫码记录',
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    const response = await revokeQrScan({ scanId: scan.scanId })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '撤销失败')
    ElMessage.success('已撤销')
    detail.value = response.data?.data || {}
    pickDefault()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '撤销失败')
  }
}

function goMyReport() {
  router.push('/wage?tab=wage-my-report')
}

onMounted(() => {
  if (!isAuthenticated()) {
    router.replace({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  reload()
})
</script>

<style scoped>
.qr-scan { min-height: 100vh; padding: 14px 14px 28px; background: #f2f5f9; box-sizing: border-box; }
.scan-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.scan-brand { font-size: 15px; font-weight: 700; color: #1f3a5f; }
.scan-loading { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 60px 0; color: #64748b; font-size: 14px; }
.hero-card { padding: 20px 18px; border-radius: 14px; background: linear-gradient(135deg, #1f3a5f, #2f5f8f); color: #fff; text-align: center; }
.hero-order { font-size: 13px; opacity: .85; }
.hero-style { margin-top: 4px; font-size: 17px; font-weight: 700; }
.hero-stage { display: inline-block; margin-top: 8px; padding: 4px 12px; border-radius: 999px; background: rgba(255,255,255,.18); font-size: 13px; font-weight: 600; }
.hero-pack { margin-top: 12px; display: flex; align-items: baseline; justify-content: center; gap: 6px; }
.hero-pack-num { font-size: 44px; font-weight: 800; line-height: 1; }
.hero-pack-unit { font-size: 15px; opacity: .9; }
.hero-sub { margin-top: 10px; font-size: 13px; opacity: .9; }
.info-card { margin-top: 12px; padding: 4px 14px; border-radius: 12px; background: #fff; }
.info-row { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; padding: 9px 0; border-bottom: 1px dashed #eef2f7; font-size: 14px; }
.info-row:last-child { border-bottom: none; }
.info-row span { color: #8a94a6; font-size: 13px; flex: none; }
.info-row b { color: #1f2a44; font-weight: 600; text-align: right; word-break: break-all; }
.warn-box { margin-top: 12px; padding: 12px 14px; border-radius: 12px; background: #fef2f2; border: 1px solid #fecaca; }
.warn-title { font-size: 13px; font-weight: 700; color: #b91c1c; margin-bottom: 4px; }
.warn-text { font-size: 13px; color: #b91c1c; line-height: 1.6; }
.action-card { margin-top: 14px; padding: 16px; border-radius: 12px; background: #fff; }
.action-label { margin-bottom: 8px; font-size: 13px; color: #64748b; }
.selected-box { margin-top: 12px; padding: 10px 12px; border-radius: 10px; background: #f6f9fc; }
.selected-line { font-size: 14px; color: #1f2a44; }
.selected-line b { color: #b91c1c; font-size: 18px; }
.selected-sub { margin-top: 4px; font-size: 12px; color: #64748b; line-height: 1.6; }
.selected-warn { margin-top: 6px; padding: 8px 10px; border-radius: 8px; background: #fef2f2; color: #b91c1c; font-size: 12px; line-height: 1.6; font-weight: 600; }
.action-btn { width: 100%; margin-top: 12px; height: 46px; font-size: 16px; font-weight: 700; }
.action-tip { margin: 10px 0 0; font-size: 12px; color: #94a3b8; line-height: 1.5; }
.action-done { margin: 0; font-size: 14px; color: #475569; line-height: 1.6; }
.process-card, .scan-card { margin-top: 14px; padding: 14px; border-radius: 12px; background: #fff; }
.card-title { font-size: 14px; font-weight: 700; color: #0f172a; margin-bottom: 10px; }
.process-row { padding: 10px 0; border-bottom: 1px dashed #eef2f7; }
.process-row:last-child { border-bottom: none; }
.process-row.exceeded { margin: 6px -8px; padding: 10px 8px; border-radius: 10px; background: #fef2f2; border: 1px solid #fecaca; }
.process-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.process-name { font-size: 15px; font-weight: 600; color: #1f2a44; }
.seq { display: inline-grid; place-items: center; width: 20px; height: 20px; margin-right: 6px; border-radius: 50%; background: #e8f1fb; color: #2f5f8f; font-size: 11px; font-weight: 700; }
.stage { margin-left: 6px; font-size: 11px; color: #94a3b8; font-weight: 400; }
.process-bar { margin-top: 8px; height: 8px; border-radius: 4px; background: #eef2f7; overflow: hidden; }
.process-bar-inner { height: 100%; border-radius: 4px; background: linear-gradient(90deg, #3a7bd5, #2f5f8f); }
.process-row.exceeded .process-bar-inner { background: #dc2626; }
.process-meta { margin-top: 6px; display: flex; justify-content: space-between; gap: 8px; font-size: 12px; color: #64748b; }
.process-meta b { color: #0f172a; }
.process-warn { margin-top: 6px; font-size: 12px; color: #b91c1c; font-weight: 600; line-height: 1.6; }
.scan-row { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 9px 0; border-bottom: 1px dashed #eef2f7; }
.scan-row:last-child { border-bottom: none; }
.scan-line1 { font-size: 13px; color: #1f2a44; }
.scan-line2 { margin-top: 3px; font-size: 11px; color: #94a3b8; }
.empty-tip { font-size: 12px; color: #94a3b8; padding: 6px 0; }
.scan-foot { display: flex; justify-content: center; gap: 18px; margin-top: 18px; }
.scan-error { padding: 60px 16px; text-align: center; color: #64748b; font-size: 14px; }
</style>