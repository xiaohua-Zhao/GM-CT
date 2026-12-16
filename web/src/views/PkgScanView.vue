<template>
  <div class="pkg-scan">
    <div class="scan-head">
      <div class="scan-brand">成泰服饰 · 裁片包</div>
      <el-tag v-if="pkg.status" :type="statusType(pkg.status)" effect="dark" size="small">{{ statusText(pkg.status) }}</el-tag>
    </div>

    <div v-if="loading" class="scan-loading">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>正在读取裁片包…</span>
    </div>

    <template v-else-if="pkg.packageNo">
      <div class="qty-card">
        <div class="qty-num">{{ num(pkg.qty) }}</div>
        <div class="qty-unit">件</div>
        <div class="qty-size">规格 {{ pkg.sizeCode || '—' }}</div>
      </div>

      <div class="info-card">
        <div class="info-row"><span>包号</span><b>{{ pkg.packageNo }}</b></div>
        <div class="info-row"><span>款号</span><b>{{ pkg.styleCode || '—' }} {{ pkg.styleName || '' }}</b></div>
        <div class="info-row"><span>部位</span><b>{{ pkg.partName || '—' }}</b></div>
        <div class="info-row"><span>颜色</span><b>{{ pkg.color || '—' }}</b></div>
        <div class="info-row"><span>订单</span><b>{{ pkg.orderNo || '—' }}</b></div>
        <div class="info-row"><span>床次</span><b>{{ pkg.bedNo || '—' }}</b></div>
        <div class="info-row"><span>裁剪日期</span><b>{{ pkg.workDate || '—' }}</b></div>
        <div class="info-row"><span>裁剪人</span><b>{{ pkg.cutterName || '—' }}</b></div>
        <div v-if="pkg.parentNo" class="info-row"><span>拆分来源</span><b>{{ pkg.parentNo }}</b></div>
      </div>

      <div class="action-card">
        <template v-if="Number(pkg.status) === 1">
          <div class="action-label">实领件数</div>
          <el-input-number v-model="issueQty" :min="1" :max="Number(pkg.qty || 1)" :precision="0"
                           size="large" controls-position="right" style="width: 100%" />
          <el-button type="primary" size="large" class="action-btn" :loading="submitting" @click="doIssue">
            确认领料
          </el-button>
          <p class="action-tip">确认后本包转为「已领用」，短少件数 {{ num(shortQty) }} 件。</p>
        </template>
        <template v-else-if="Number(pkg.status) === 2">
          <el-button type="primary" size="large" class="action-btn" :loading="submitting" @click="doFinish">
            本包完工
          </el-button>
          <p class="action-tip">完工后本包转入待结算，可在电脑端核对。</p>
        </template>
        <template v-else-if="Number(pkg.status) === 3">
          <p class="action-done">本包已完工，无需再操作。</p>
        </template>
        <template v-else>
          <p class="action-done">本包已作废（可能已被拆分或退回），请扫码新包标签。</p>
        </template>
      </div>

      <div class="scan-foot">
        <el-button link type="primary" @click="reload">刷新</el-button>
        <el-button link @click="goReport">去报工</el-button>
      </div>
    </template>

    <div v-else class="scan-error">
      <p>{{ errorText || '没有读取到裁片包信息' }}</p>
      <el-button type="primary" @click="reload">重试</el-button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getCutPackageByCode, issueCutPackage, finishCutPackage } from '../api/cutPackages'
import { isAuthenticated } from '../utils/auth'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const errorText = ref('')
const pkg = ref({})
const issueQty = ref(1)

const shortQty = computed(() => Math.max(0, Number(pkg.value.qty || 0) - Number(issueQty.value || 0)))

function num(value) {
  const n = Number(value || 0)
  return Number.isInteger(n) ? String(n) : n.toFixed(2)
}

function statusText(status) {
  return { 1: '待领用', 2: '已领用', 3: '已完工', 4: '已作废' }[Number(status)] || '—'
}

function statusType(status) {
  return { 1: 'warning', 2: 'primary', 3: 'success', 4: 'info' }[Number(status)] || 'info'
}

async function reload() {
  loading.value = true
  errorText.value = ''
  try {
    const code = String(route.params.code || '')
    const response = await getCutPackageByCode(code)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '读取裁片包失败')
    pkg.value = response.data?.data || {}
    issueQty.value = Number(pkg.value.qty || 1)
  } catch (error) {
    errorText.value = error?.response?.data?.message || error.message || '读取裁片包失败'
    pkg.value = {}
  } finally {
    loading.value = false
  }
}

async function doIssue() {
  submitting.value = true
  try {
    const response = await issueCutPackage({ packageNo: pkg.value.packageNo, issueQty: Number(issueQty.value || 0) })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '领料失败')
    ElMessage.success('已确认领料')
    await reload()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '领料失败')
  } finally {
    submitting.value = false
  }
}

async function doFinish() {
  submitting.value = true
  try {
    const response = await finishCutPackage({ packageNo: pkg.value.packageNo })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '完工失败')
    ElMessage.success('已完工')
    await reload()
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '完工失败')
  } finally {
    submitting.value = false
  }
}

function goReport() {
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
.pkg-scan { min-height: 100vh; padding: 14px 14px 28px; background: #f2f5f9; box-sizing: border-box; }
.scan-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.scan-brand { font-size: 15px; font-weight: 700; color: #1f3a5f; }
.scan-loading { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 60px 0; color: #64748b; font-size: 14px; }
.qty-card { position: relative; padding: 22px 18px; border-radius: 14px; background: linear-gradient(135deg, #1f3a5f, #2f5f8f); color: #fff; text-align: center; }
.qty-num { font-size: 46px; font-weight: 800; line-height: 1.1; }
.qty-unit { font-size: 14px; opacity: .85; }
.qty-size { margin-top: 10px; font-size: 15px; font-weight: 600; letter-spacing: .5px; }
.info-card { margin-top: 12px; padding: 4px 14px; border-radius: 12px; background: #fff; }
.info-row { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; padding: 9px 0; border-bottom: 1px dashed #eef2f7; font-size: 14px; }
.info-row:last-child { border-bottom: none; }
.info-row span { color: #8a94a6; font-size: 13px; flex: none; }
.info-row b { color: #1f2a44; font-weight: 600; text-align: right; word-break: break-all; }
.action-card { margin-top: 14px; padding: 16px; border-radius: 12px; background: #fff; }
.action-label { margin-bottom: 8px; font-size: 13px; color: #64748b; }
.action-btn { width: 100%; margin-top: 12px; }
.action-tip { margin: 10px 0 0; font-size: 12px; color: #94a3b8; line-height: 1.5; }
.action-done { margin: 0; font-size: 14px; color: #475569; line-height: 1.6; }
.scan-foot { display: flex; justify-content: center; gap: 18px; margin-top: 18px; }
.scan-error { padding: 60px 16px; text-align: center; color: #64748b; font-size: 14px; }
</style>