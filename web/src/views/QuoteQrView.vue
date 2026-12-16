<template>
  <!-- 手机扫码后的只读展示模式：从 query.d 解码复原 -->
  <section v-if="shareData" class="qrv share-mode">
    <div class="share-card">
      <div class="share-brand">成泰服饰管理系统</div>
      <h1 class="share-title">计价核算单</h1>
      <div class="share-style">
        <b>{{ shareData.styleCode || '未填款号' }}</b>
        <span>{{ shareData.styleName || '未填款名' }}</span>
      </div>

      <div class="share-nums">
        <div class="share-num"><span>物料成本</span><b>¥{{ money(shareData.materialCost) }}</b></div>
        <div class="share-num"><span>用工成本</span><b>¥{{ money(shareData.laborCost) }}</b></div>
        <div class="share-num strong"><span>单件总成本</span><b>¥{{ money(shareData.unitCost) }}</b></div>
        <div class="share-num"><span>报价单价</span><b>¥{{ money(shareData.quotePrice) }}</b></div>
        <div class="share-num accent"><span>单件毛利</span><b>¥{{ money(shareData.unitProfit) }}</b></div>
        <div class="share-num accent"><span>毛利率</span><b>{{ percent(shareData.margin) }}</b></div>
      </div>

      <div class="share-total">
        <span>订单数量 {{ num(shareData.qty) }} 件</span>
        <b>总额 ¥{{ money(shareData.orderTotal) }}</b>
      </div>

      <div class="share-meta">
        <div>物料损耗率 {{ percent(shareData.materialLossRate) }} · 用工损耗率 {{ percent(shareData.laborLossRate) }}</div>
        <div>生成时间 {{ shareData.createdAt }}</div>
      </div>
      <div class="share-foot">本页由系统计价功能生成，仅作核算展示</div>
    </div>
  </section>

  <!-- 电脑端计价与二维码生成 -->
  <section v-else class="qrv">
    <div class="page-heading">
      <div>
        <h1 class="page-title">计价二维码（测试页）</h1>
        <p class="page-desc">按系统的成本口径试算：物料成本 = Σ 单耗 ×（1 + 物料损耗率）× 标准价，用工成本 = Σ 件价 × 难度 ×（1 + 用工损耗率）。填完右侧实时出二维码，手机扫码即可查看。</p>
      </div>
      <div class="heading-right">
        <el-select v-model="pickedStyleId" filterable clearable placeholder="从款式带出参数" style="width: 220px"
                   :loading="styleLoading" @change="applyStyle">
          <el-option v-for="item in styleOptions" :key="item.id"
                     :label="[item.styleCode, item.styleName].filter(Boolean).join(' ')" :value="item.id" />
        </el-select>
      </div>
    </div>

    <div class="qrv-grid">
      <!-- 左：计价参数 -->
      <div class="qrv-main">
        <el-card shadow="never" class="qrv-card">
          <div class="card-head">基础参数</div>
          <el-form label-width="96px" class="qrv-form">
            <div class="form-grid">
              <el-form-item label="款号">
                <el-input v-model="form.styleCode" placeholder="如 C-14" />
              </el-form-item>
              <el-form-item label="款式名称">
                <el-input v-model="form.styleName" placeholder="如 男式夹克" />
              </el-form-item>
              <el-form-item label="报价单价">
                <el-input-number v-model="form.quotePrice" :min="0" :precision="2" :step="0.01" controls-position="right" style="width:100%" />
              </el-form-item>
              <el-form-item label="订单数量">
                <el-input-number v-model="form.qty" :min="0" :precision="0" controls-position="right" style="width:100%" />
              </el-form-item>
              <el-form-item label="物料损耗率">
                <el-input-number v-model="materialLossPercent" :min="0" :max="100" :precision="2" :step="0.5" controls-position="right" style="width:100%" />
              </el-form-item>
              <el-form-item label="用工损耗率">
                <el-input-number v-model="laborLossPercent" :min="0" :max="100" :precision="2" :step="0.5" controls-position="right" style="width:100%" />
              </el-form-item>
            </div>
          </el-form>
        </el-card>

        <el-card shadow="never" class="qrv-card">
          <div class="card-head">
            <span>物料明细<small>单件成本 = 单耗 ×（1 + 物料损耗率）× 标准价</small></span>
            <el-button size="small" @click="addMaterial">添加物料</el-button>
          </div>
          <el-table :data="materials" size="small" border>
            <el-table-column label="物料名称" min-width="150">
              <template #default="{ row }"><el-input v-model="row.name" placeholder="如 面料A" /></template>
            </el-table-column>
            <el-table-column label="单耗" width="120">
              <template #default="{ row }"><el-input-number v-model="row.unitConsume" :min="0" :precision="4" :step="0.01" controls-position="right" style="width:100%" /></template>
            </el-table-column>
            <el-table-column label="标准价(元)" width="120">
              <template #default="{ row }"><el-input-number v-model="row.price" :min="0" :precision="4" :step="0.01" controls-position="right" style="width:100%" /></template>
            </el-table-column>
            <el-table-column label="单件成本(元)" width="110" align="right">
              <template #default="{ row }">{{ money(rowCost(row)) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="64" align="center">
              <template #default="{ $index }"><el-button link type="danger" @click="materials.splice($index, 1)">删除</el-button></template>
            </el-table-column>
          </el-table>
          <div class="sum-line">物料成本合计 <b>¥{{ money(materialCost) }}</b> 元/件</div>
        </el-card>

        <el-card shadow="never" class="qrv-card">
          <div class="card-head">
            <span>工序明细<small>单件成本 = 件价 × 难度系数 ×（1 + 用工损耗率）</small></span>
            <el-button size="small" @click="addProcess">添加工序</el-button>
          </div>
          <el-table :data="processes" size="small" border>
            <el-table-column label="工序名称" min-width="150">
              <template #default="{ row }"><el-input v-model="row.name" placeholder="如 车缝" /></template>
            </el-table-column>
            <el-table-column label="件价(元)" width="120">
              <template #default="{ row }"><el-input-number v-model="row.piecePrice" :min="0" :precision="4" :step="0.01" controls-position="right" style="width:100%" /></template>
            </el-table-column>
            <el-table-column label="难度系数" width="120">
              <template #default="{ row }"><el-input-number v-model="row.difficultyRate" :min="0" :precision="2" :step="0.05" controls-position="right" style="width:100%" /></template>
            </el-table-column>
            <el-table-column label="单件成本(元)" width="110" align="right">
              <template #default="{ row }">{{ money(processCost(row)) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="64" align="center">
              <template #default="{ $index }"><el-button link type="danger" @click="processes.splice($index, 1)">删除</el-button></template>
            </el-table-column>
          </el-table>
          <div class="sum-line">用工成本合计 <b>¥{{ money(laborCost) }}</b> 元/件</div>
        </el-card>

        <el-card shadow="never" class="qrv-card result-card">
          <div class="result-grid">
            <div class="result-item"><span>单件总成本</span><b>¥{{ money(unitCost) }}</b></div>
            <div class="result-item"><span>单件毛利</span><b class="ok">¥{{ money(unitProfit) }}</b></div>
            <div class="result-item"><span>毛利率</span><b class="ok">{{ percent(margin) }}</b></div>
            <div class="result-item"><span>订单总额</span><b>{{ money(orderTotal) }}</b></div>
          </div>
          <el-alert v-if="form.quotePrice > 0 && unitProfit < 0" type="error" :closable="false" show-icon
                    title="当前报价低于单件总成本，接单会亏损" />
        </el-card>
      </div>

      <!-- 右：二维码 -->
      <div class="qrv-side">
        <el-card shadow="never" class="qrv-card qr-card">
          <div class="card-head">二维码</div>
          <el-radio-group v-model="qrMode" size="small" class="qr-mode">
            <el-radio-button value="text">文本内容</el-radio-button>
            <el-radio-button value="link">链接展示</el-radio-button>
          </el-radio-group>
          <p class="qr-tip">
            {{ qrMode === 'text'
              ? '扫码直接看到计价结果文字，任何手机相机都能识别，不需要联网。'
              : '扫码打开只读展示页，需要手机与电脑在同一局域网。' }}
          </p>
          <el-input v-if="qrMode === 'link'" v-model="linkBase" size="small" placeholder="http://电脑局域网IP:5173" class="qr-link-input" />
          <el-alert v-if="qrMode === 'link' && isLocalOrigin" type="warning" :closable="false" show-icon title="当前地址是 localhost，手机打不开：请填电脑的局域网 IP" class="qr-link-alert" />

          <div class="qr-canvas-wrap">
            <canvas ref="canvasRef" class="qr-canvas"></canvas>
            <div v-if="qrError" class="qr-error">{{ qrError }}</div>
          </div>

          <div class="qr-actions">
            <el-button size="small" :disabled="!qrReady" @click="download">下载二维码</el-button>
            <el-button size="small" :disabled="!qrReady" @click="copyContent">复制内容</el-button>
          </div>

          <div class="qr-meta">
            <span>{{ qrBytes }} 字节</span>
            <span :class="{ warn: qrBytes > 1200 }">{{ qrBytes > 1200 ? '内容偏长，扫码可能变慢' : '容量正常' }}</span>
          </div>

          <el-input v-model="qrPayload" type="textarea" :rows="9" readonly class="qr-preview" />
        </el-card>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'
import { getPage } from '../api/crud'
import { getStyle, listStyleMaterials, listStyleProcesses } from '../api/styles'

const route = useRoute()

const money = value => Number(value || 0).toFixed(2)
const num = value => Number(value || 0)
const percent = value => (Number(value || 0) * 100).toFixed(2) + '%'

const form = reactive({
  styleCode: '',
  styleName: '',
  quotePrice: 0,
  qty: 1,
  materialLossRate: 0.05,
  laborLossRate: 0
})

const materials = ref([{ name: '面料A', unitConsume: 1, price: 0 }])
const processes = ref([{ name: '车缝', piecePrice: 0, difficultyRate: 1 }])

const materialLossPercent = computed({
  get: () => Number(((form.materialLossRate ?? 0) * 100).toFixed(2)),
  set: value => { form.materialLossRate = Number(value || 0) / 100 }
})
const laborLossPercent = computed({
  get: () => Number(((form.laborLossRate ?? 0) * 100).toFixed(2)),
  set: value => { form.laborLossRate = Number(value || 0) / 100 }
})

// 单行物料成本，口径与款式详情页保持一致。
const rowCost = row => Number((num(row.unitConsume) * (1 + num(form.materialLossRate)) * num(row.price)).toFixed(2))
// 单行用工成本。
const processCost = row => Number((num(row.piecePrice) * num(row.difficultyRate || 1) * (1 + num(form.laborLossRate))).toFixed(2))

const materialCost = computed(() => Number(materials.value.reduce((sum, row) => sum + rowCost(row), 0).toFixed(2)))
const laborCost = computed(() => Number(processes.value.reduce((sum, row) => sum + processCost(row), 0).toFixed(2)))
const unitCost = computed(() => Number((materialCost.value + laborCost.value).toFixed(2)))
const unitProfit = computed(() => Number((num(form.quotePrice) - unitCost.value).toFixed(2)))
const margin = computed(() => (num(form.quotePrice) > 0 ? unitProfit.value / num(form.quotePrice) : 0))
const orderTotal = computed(() => Number((num(form.quotePrice) * num(form.qty)).toFixed(2)))

/* ---------------- 款式的数据 ---------------- */
const styleOptions = ref([])
const styleLoading = ref(false)
const pickedStyleId = ref(null)
const materialMaster = ref([])

async function loadStyleOptions() {
  styleLoading.value = true
  try {
    const response = await getPage('/sys/styles', { pageNum: 1, pageSize: 500 })
    const data = response.data?.data || {}
    styleOptions.value = data.records || data.list || data.rows || []
  } catch (error) {
    styleOptions.value = []
  } finally {
    styleLoading.value = false
  }
}

async function loadMaterialMaster() {
  try {
    const response = await getPage('/sys/materials', { pageNum: 1, pageSize: 1000 })
    const data = response.data?.data || {}
    materialMaster.value = data.records || data.list || data.rows || []
  } catch (error) {
    materialMaster.value = []
  }
}

// 选中款式后把主档、工序、用料一并带出，物料标准价从物料主数据取。
async function applyStyle(styleId) {
  if (!styleId) return
  try {
    const [detail, processRes, materialRes] = await Promise.all([
      getStyle(styleId),
      listStyleProcesses(styleId),
      listStyleMaterials(styleId)
    ])
    const style = detail.data?.data || {}
    form.styleCode = style.styleCode || ''
    form.styleName = style.styleName || ''
    form.quotePrice = Number(style.quotePrice || 0)
    form.materialLossRate = Number(style.materialLossRate ?? 0.05)
    form.laborLossRate = Number(style.laborLossRate ?? 0)

    const priceOf = id => Number(materialMaster.value.find(item => Number(item.id) === Number(id))?.stdPrice || 0)
    const nameOf = id => materialMaster.value.find(item => Number(item.id) === Number(id))?.matName || ''

    const materialRows = (materialRes.data?.data || []).map(row => ({
      name: nameOf(row.materialId) || row.part || '物料',
      unitConsume: Number(row.unitConsume || 0),
      price: priceOf(row.materialId)
    }))
    if (materialRows.length) materials.value = materialRows

    const processRows = (processRes.data?.data || []).map(row => ({
      name: row.processName || '工序',
      piecePrice: Number(row.piecePrice || 0),
      difficultyRate: Number(row.difficultyRate || 1)
    }))
    if (processRows.length) processes.value = processRows

    ElMessage.success('已带出款式参数')
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || '款式数据加载失败，可手工填写')
  }
}

const addMaterial = () => materials.value.push({ name: '', unitConsume: 1, price: 0 })
const addProcess = () => processes.value.push({ name: '', piecePrice: 0, difficultyRate: 1 })

/* ---------------- 二维码 ---------------- */
const qrMode = ref('text')
const linkBase = ref('')
const canvasRef = ref(null)
const qrPayload = ref('')
const qrBytes = ref(0)
const qrError = ref('')
const qrReady = ref(false)

const nowText = () => {
  const d = new Date()
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

const summary = computed(() => ({
  styleCode: form.styleCode,
  styleName: form.styleName,
  qty: num(form.qty),
  materialCost: materialCost.value,
  laborCost: laborCost.value,
  unitCost: unitCost.value,
  quotePrice: num(form.quotePrice),
  unitProfit: unitProfit.value,
  margin: margin.value,
  orderTotal: orderTotal.value,
  materialLossRate: num(form.materialLossRate),
  laborLossRate: num(form.laborLossRate),
  createdAt: nowText()
}))

// 紧凑文本模板：手机扫码后直接可读，不依赖网络。
const textPayload = computed(() => [
  '【成泰服饰 · 计价核算】',
  `款号：${form.styleCode || '-'}`,
  `款名：${form.styleName || '-'}`,
  `数量：${num(form.qty)} 件`,
  `物料成本：${money(materialCost.value)} 元/件`,
  `用工成本：${money(laborCost.value)} 元/件`,
  `单件总成本：${money(unitCost.value)} 元/件`,
  `报价单价：${money(form.quotePrice)} 元/件`,
  `单件毛利：${money(unitProfit.value)} 元（${percent(margin.value)}）`,
  `订单总额：${money(orderTotal.value)} 元`,
  `生成时间：${nowText()}`
].join('\n'))

function base64Encode(text) {
  const bytes = new TextEncoder().encode(text)
  let binary = ''
  bytes.forEach(byte => { binary += String.fromCharCode(byte) })
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
}

function base64Decode(encoded) {
  const normalized = encoded.replace(/-/g, '+').replace(/_/g, '/')
  const binary = atob(normalized)
  const bytes = Uint8Array.from(binary, char => char.charCodeAt(0))
  return new TextDecoder().decode(bytes)
}

const baseOrigin = computed(() => {
  if (linkBase.value.trim()) return linkBase.value.trim().replace(/\/+$/, '')
  return window.location.origin
})

// localhost / 127.0.0.1 手机访问不到，需要换成局域网 IP。
const isLocalOrigin = computed(() => /(^|\/\/)(localhost|127\.0\.0\.1|0\.0\.0\.0)(:|\/|$)/.test(baseOrigin.value))

const linkPayload = computed(() => `${baseOrigin.value}/test/quote-qr?d=${base64Encode(JSON.stringify(summary.value))}`)

const payload = computed(() => (qrMode.value === 'text' ? textPayload.value : linkPayload.value))

async function renderQr() {
  const content = payload.value
  qrPayload.value = content
  qrBytes.value = new TextEncoder().encode(content).length
  qrError.value = ''
  qrReady.value = false
  if (!canvasRef.value) return
  try {
    await QRCode.toCanvas(canvasRef.value, content, {
      width: 300,
      margin: 2,
      errorCorrectionLevel: 'M',
      color: { dark: '#1f2a44', light: '#ffffff' }
    })
    qrReady.value = true
  } catch (error) {
    qrError.value = error?.message?.includes('too big') || error?.message?.includes('length')
      ? '内容过长，二维码生成失败：请减少明细行或改用链接模式'
      : '二维码生成失败：' + (error?.message || '未知错误')
  }
}

function download() {
  const canvas = canvasRef.value
  if (!canvas) return
  const link = document.createElement('a')
  link.download = `计价二维码_${form.styleCode || '未填款号'}.png`
  link.href = canvas.toDataURL('image/png')
  link.click()
}

async function copyContent() {
  try {
    await navigator.clipboard.writeText(qrPayload.value)
    ElMessage.success('内容已复制')
  } catch (error) {
    ElMessage.warning('浏览器不允许自动复制，请手动选中下方文本')
  }
}

/* ---------------- 手机扫码后的只读模式 ---------------- */
function decodeShare() {
  const raw = route.query.d
  if (!raw) return null
  try {
    return JSON.parse(base64Decode(String(raw)))
  } catch (error) {
    return null
  }
}
const shareData = ref(decodeShare())

/* ---------------- 初始化 ---------------- */
watch(payload, () => nextTick(renderQr))
watch([canvasRef], () => nextTick(renderQr))

onMounted(async () => {
  if (shareData.value) return
  linkBase.value = window.location.origin
  await Promise.all([loadStyleOptions(), loadMaterialMaster()])
  await nextTick()
  renderQr()
})
</script>

<style scoped>
.qrv { padding: 4px 2px 28px; }
.qrv-grid { display: grid; grid-template-columns: minmax(0, 1fr) 380px; gap: 16px; align-items: start; }
.qrv-main { display: flex; flex-direction: column; gap: 14px; min-width: 0; }
.qrv-side { position: sticky; top: 12px; }
.qrv-card { border-radius: 12px; }
.card-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; font-weight: 600; color: #1f2a44; margin-bottom: 12px; }
.card-head small { display: block; font-weight: 400; color: #8a93a6; font-size: 12px; margin-top: 2px; }
.form-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 12px; }
.sum-line { margin-top: 10px; text-align: right; color: #4a5568; }
.sum-line b { color: #1f2a44; font-size: 15px; }
.result-card { background: linear-gradient(135deg, #f6f9ff, #ffffff); }
.result-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
.result-item { display: flex; flex-direction: column; gap: 4px; padding: 10px 12px; background: #fff; border: 1px solid #e8edf7; border-radius: 10px; }
.result-item span { font-size: 12px; color: #8a93a6; }
.result-item b { font-size: 18px; color: #1f2a44; }
.result-item b.ok { color: #17a673; }
.qr-card { text-align: center; }
.qr-mode { margin-bottom: 8px; }
.qr-tip { font-size: 12px; color: #8a93a6; line-height: 1.6; margin: 0 0 10px; text-align: left; }
.qr-link-input { margin-bottom: 10px; }
.qr-link-alert { margin-bottom: 10px; text-align: left; }
.qr-canvas-wrap { display: flex; align-items: center; justify-content: center; min-height: 316px; }
.qr-canvas { border-radius: 8px; border: 1px solid #eef2f9; }
.qr-error { color: #d9534f; font-size: 12px; padding: 20px; }
.qr-actions { display: flex; gap: 8px; justify-content: center; margin-top: 12px; }
.qr-meta { display: flex; justify-content: space-between; font-size: 12px; color: #8a93a6; margin: 10px 2px 6px; }
.qr-meta .warn { color: #e6a23c; }
.qr-preview :deep(textarea) { font-size: 12px; line-height: 1.6; }

/* 手机只读模式 */
.share-mode { min-height: 100vh; background: linear-gradient(160deg, #16233d, #24365c 60%, #1b2a47); display: flex; align-items: flex-start; justify-content: center; padding: 24px 14px 40px; }
.share-card { width: 100%; max-width: 460px; background: #fff; border-radius: 18px; padding: 22px 18px 16px; box-shadow: 0 18px 40px rgba(0, 0, 0, .28); }
.share-brand { font-size: 12px; letter-spacing: 1px; color: #8a93a6; }
.share-title { font-size: 22px; margin: 6px 0 12px; color: #1f2a44; }
.share-style { display: flex; align-items: baseline; gap: 10px; padding-bottom: 12px; border-bottom: 1px dashed #e3e8f2; }
.share-style b { font-size: 17px; color: #1f2a44; }
.share-style span { font-size: 14px; color: #6b7488; }
.share-nums { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin: 14px 0; }
.share-num { background: #f6f8fc; border-radius: 10px; padding: 10px 12px; display: flex; flex-direction: column; gap: 4px; }
.share-num span { font-size: 12px; color: #8a93a6; }
.share-num b { font-size: 17px; color: #1f2a44; }
.share-num.strong { background: #eef4ff; }
.share-num.accent b { color: #17a673; }
.share-total { display: flex; align-items: center; justify-content: space-between; padding: 12px 0; border-top: 1px solid #eef2f9; font-size: 13px; color: #6b7488; }
.share-total b { font-size: 18px; color: #1f2a44; }
.share-meta { font-size: 12px; color: #9aa2b4; line-height: 1.8; }
.share-foot { margin-top: 12px; padding-top: 10px; border-top: 1px dashed #e3e8f2; font-size: 11px; color: #b3b9c7; text-align: center; }

@media (max-width: 1180px) {
  .qrv-grid { grid-template-columns: 1fr; }
  .qrv-side { position: static; }
}
</style>