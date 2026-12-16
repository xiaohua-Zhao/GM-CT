<template>
  <div class="print-page">
    <div class="print-bar">
      <div class="bar-title">裁片包标签 · 共 {{ labels.length }} 张</div>
      <div class="bar-actions">
        <el-button size="small" @click="reload">重新生成</el-button>
        <el-button size="small" type="primary" @click="doPrint">打印</el-button>
      </div>
    </div>

    <el-empty v-if="!loading && !labels.length" description="没有取到可打印的裁片包" />

    <div v-loading="loading" class="sheet">
      <div v-for="label in labels" :key="label.packageNo" class="label">
        <div class="label-qr">
          <img v-if="label.qrImage" :src="label.qrImage" alt="二维码" />
        </div>
        <div class="label-body">
          <div class="label-no">{{ label.packageNo }}</div>
          <div class="label-style">{{ label.styleCode || '—' }} {{ label.styleName || '' }}</div>
          <div class="label-line">
            <span>订单</span><b>{{ label.orderNo || '—' }}</b>
            <span>颜色</span><b>{{ label.color || '—' }}</b>
          </div>
          <div class="label-line">
            <span>部位</span><b>{{ label.partName || '—' }}</b>
            <span>规格</span><b>{{ label.sizeCode || '—' }}</b>
          </div>
          <div class="label-line">
            <span>床次</span><b>{{ label.bedNo || '—' }}</b>
            <span>日期</span><b>{{ label.workDate || '—' }}</b>
          </div>
          <div class="label-qty"><b>{{ num(label.qty) }}</b> 件</div>
        </div>
      </div>
    </div>

    <p class="print-tip">打印设置：纸张 A4，缩放 100%，取消「页眉页脚」，每页 8 张（90×60mm 不干胶）。</p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'
import { getCutPackageLabels } from '../api/cutPackages'

const route = useRoute()
const loading = ref(false)
const labels = ref([])

function num(value) {
  const n = Number(value || 0)
  return Number.isInteger(n) ? String(n) : n.toFixed(2)
}

function parseIds() {
  return String(route.query.ids || '')
    .split(',')
    .map(item => item.trim())
    .filter(Boolean)
}

async function reload() {
  const ids = parseIds()
  if (!ids.length) {
    ElMessage.warning('缺少裁片包参数')
    return
  }
  loading.value = true
  try {
    const response = await getCutPackageLabels(ids)
    if (response.data?.code !== 0) throw new Error(response.data?.message || '加载标签失败')
    const list = response.data?.data || []
    const rendered = []
    for (const item of list) {
      let qrImage = ''
      try {
        // 标签二维码做宽一些，打印出来手机隔 30cm 也能扫。
        qrImage = await QRCode.toDataURL(item.qrUrl || item.packageNo, { width: 520, margin: 1 })
      } catch {
        qrImage = ''
      }
      rendered.push({ ...item, qrImage })
    }
    labels.value = rendered
  } catch (error) {
    ElMessage.error(error?.response?.data?.message || error.message || '加载标签失败')
  } finally {
    loading.value = false
  }
}

function doPrint() {
  window.print()
}

onMounted(reload)
</script>

<style scoped>
.print-page { padding: 16px 20px 40px; background: #eef2f6; min-height: 100vh; }
.print-bar { display: flex; align-items: center; justify-content: space-between; max-width: 200mm; margin: 0 auto 14px; }
.bar-title { font-size: 15px; font-weight: 600; color: #0f172a; }
.bar-actions { display: flex; gap: 8px; }
.print-tip { max-width: 200mm; margin: 14px auto 0; font-size: 12px; color: #64748b; }
.sheet { display: grid; grid-template-columns: repeat(2, 90mm); gap: 4mm 5mm; justify-content: center; }
.label { display: flex; gap: 3mm; width: 90mm; height: 60mm; padding: 3mm; border: 1px dashed #c8d3e0; border-radius: 3mm; background: #fff; overflow: hidden; }
.label-qr { flex: none; width: 34mm; display: flex; align-items: center; justify-content: center; }
.label-qr img { width: 34mm; height: 34mm; }
.label-body { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.label-no { font-size: 9.5pt; font-weight: 700; color: #0f172a; letter-spacing: .3px; word-break: break-all; }
.label-style { margin-top: .5mm; font-size: 8pt; color: #334155; line-height: 1.25; max-height: 5.5mm; overflow: hidden; }
.label-line { margin-top: .5mm; font-size: 7.5pt; color: #475569; display: flex; align-items: baseline; gap: 1.5mm; }
.label-line span { color: #94a3b8; }
.label-line b { color: #0f172a; font-weight: 600; }
.label-qty { margin-top: auto; font-size: 8.5pt; color: #475569; }
.label-qty b { font-size: 15pt; font-weight: 800; color: #b91c1c; margin-right: 1mm; }

@media print {
  .print-bar, .print-tip { display: none; }
  .print-page { padding: 0; background: #fff; }
  .sheet { justify-content: flex-start; gap: 4mm 5mm; }
  .label { border: 1px dashed #d5dde7; page-break-inside: avoid; break-inside: avoid; }
  @page { size: A4; margin: 5mm; }
}
</style>