<template>
  <el-dialog
    v-model="visible"
    :title="title || '二维码'"
    width="780px"
    destroy-on-close
    class="row-qr-dialog"
    @opened="render"
  >
    <div class="row-qr-body">
      <div class="row-qr-info">
        <div v-for="(item, index) in rows" :key="index" class="row-qr-line">
          <span class="row-qr-label">{{ item.label }}</span>
          <b class="row-qr-value">{{ item.value === '' || item.value === null || item.value === undefined ? '—' : item.value }}</b>
        </div>
        <div v-if="!rows.length" class="row-qr-empty">当前行没有可展示的字段</div>
      </div>

      <div class="row-qr-side">
        <div class="row-qr-canvas-wrap">
          <canvas ref="canvasRef" class="row-qr-canvas"></canvas>
        </div>
        <div class="row-qr-meta">
          <span>{{ byteCount }} 字节</span>
          <span :class="{ warn: byteCount > 1200 }">{{ byteCount > 1200 ? '内容偏长，扫码可能变慢' : '容量正常' }}</span>
        </div>
        <div class="row-qr-actions">
          <el-button size="small" :disabled="!ready" @click="download">下载二维码</el-button>
          <el-button size="small" :disabled="!ready" @click="copy">复制内容</el-button>
        </div>
      </div>
    </div>

    <el-input v-model="content" type="textarea" :rows="6" readonly class="row-qr-text" />
  </el-dialog>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '' },
  rows: { type: Array, default: () => [] },
  payload: { type: String, default: '' }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

const canvasRef = ref(null)
const content = ref('')
const byteCount = ref(0)
const ready = ref(false)

async function render() {
  const text = props.payload || ''
  content.value = text
  byteCount.value = new TextEncoder().encode(text).length
  ready.value = false
  if (!canvasRef.value || !text) return
  try {
    await QRCode.toCanvas(canvasRef.value, text, {
      width: 280,
      margin: 2,
      errorCorrectionLevel: 'M',
      color: { dark: '#1f2a44', light: '#ffffff' }
    })
    ready.value = true
  } catch (error) {
    ElMessage.error('二维码生成失败：内容可能过长，请减少展示字段')
  }
}

watch(() => props.payload, () => { if (visible.value) nextTick(render) })
watch(visible, value => { if (value) nextTick(render) })

function download() {
  const canvas = canvasRef.value
  if (!canvas) return
  const link = document.createElement('a')
  link.download = `${(props.title || '行二维码').replace(/[\\/:*?"<>|]/g, '_')}.png`
  link.href = canvas.toDataURL('image/png')
  link.click()
}

async function copy() {
  try {
    await navigator.clipboard.writeText(content.value)
    ElMessage.success('内容已复制')
  } catch (error) {
    ElMessage.warning('浏览器不允许自动复制，请手动选中文本')
  }
}
</script>

<style scoped>
.row-qr-body { display: flex; gap: 20px; align-items: flex-start; }
.row-qr-info { flex: 1; min-width: 0; border: 1px solid #eef2f9; border-radius: 10px; padding: 6px 14px; max-height: 340px; overflow: auto; }
.row-qr-line { display: flex; align-items: baseline; gap: 12px; padding: 7px 0; border-bottom: 1px dashed #f0f3f9; }
.row-qr-line:last-child { border-bottom: none; }
.row-qr-label { width: 108px; flex: none; color: #8a93a6; font-size: 13px; }
.row-qr-value { flex: 1; min-width: 0; color: #1f2a44; font-size: 14px; word-break: break-all; }
.row-qr-empty { color: #9aa2b4; font-size: 13px; padding: 16px 0; text-align: center; }
.row-qr-side { width: 300px; flex: none; text-align: center; }
.row-qr-canvas-wrap { display: flex; align-items: center; justify-content: center; min-height: 296px; }
.row-qr-canvas { border: 1px solid #eef2f9; border-radius: 8px; }
.row-qr-meta { display: flex; justify-content: space-between; font-size: 12px; color: #8a93a6; margin: 8px 4px; }
.row-qr-meta .warn { color: #e6a23c; }
.row-qr-actions { display: flex; gap: 8px; justify-content: center; }
.row-qr-text { margin-top: 16px; }
.row-qr-text :deep(textarea) { font-size: 12px; line-height: 1.6; }
</style>