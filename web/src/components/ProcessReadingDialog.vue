<template>
  <el-dialog
    :model-value="modelValue"
    :title="title || '查看工序'"
    width="860px"
    top="6vh"
    append-to-body
    destroy-on-close
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div v-loading="loading" class="process-reader">
      <div v-if="subtitle" class="process-reader-subtitle">{{ subtitle }}</div>
      <template v-if="groups.length">
        <section v-for="group in groups" :key="group.styleCode" class="process-reader-group">
          <div v-if="showGroups" class="process-reader-group-head">
            <span class="group-code">{{ group.styleCode }}</span>
            <span class="group-count">{{ group.rows.length }} 道工序</span>
          </div>
          <article v-for="(row, index) in group.rows" :key="row._key || index" class="process-reader-card">
            <div class="process-reader-card-head">
              <span class="process-index">{{ index + 1 }}</span>
              <strong class="process-name">{{ row.name || '工序' }}</strong>
              <el-tag v-if="row.stageText" type="info" effect="plain" size="small">{{ row.stageText }}</el-tag>
              <el-tag v-if="row.statusText" type="info" effect="light" size="small">{{ row.statusText }}</el-tag>
              <div class="process-metrics">
                <span v-if="row.qtyPlan != null">计划 <b>{{ numberText(row.qtyPlan) }}</b></span>
                <span v-if="row.qtyDone != null">完成 <b>{{ numberText(row.qtyDone) }}</b></span>
                <span v-if="row.price != null">单价 <b>{{ money(row.price) }}</b></span>
              </div>
            </div>
            <div class="process-desc-block">
              <span class="desc-label">工序说明</span>
              <p :class="{ 'is-empty': !row.desc }">{{ row.desc || '暂无工序说明' }}</p>
            </div>
          </article>
        </section>
      </template>
      <el-empty v-else-if="!loading" :description="emptyText || '暂无工序信息'" :image-size="72" />
    </div>
    <template #footer><el-button @click="emit('update:modelValue', false)">关闭</el-button></template>
  </el-dialog>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  title: { type: String, default: '查看工序' },
  subtitle: { type: String, default: '' },
  rows: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  emptyText: { type: String, default: '' },
  showGroups: { type: Boolean, default: true }
})
const emit = defineEmits(['update:modelValue'])

const groups = computed(() => {
  const map = new Map()
  for (const row of props.rows || []) {
    const key = props.showGroups ? (row.styleCode || '未指定款式') : 'all'
    if (!map.has(key)) map.set(key, { styleCode: key, rows: [] })
    map.get(key).rows.push(row)
  }
  return [...map.values()]
})
function numberText(value) {
  return Number(value || 0).toFixed(2).replace(/\.?0+$/, '') || '0'
}
function money(value) {
  return Number(value || 0).toFixed(2)
}
</script>

<style scoped>
.process-reader { min-height: 120px; max-height: 68vh; overflow-y: auto; padding-right: 4px; }
.process-reader-subtitle { margin-bottom: 14px; padding: 10px 12px; border-radius: 8px; background: #f5f8fc; color: #5b6b82; font-size: 13px; line-height: 1.6; }
.process-reader-group { margin-bottom: 16px; }
.process-reader-group:last-child { margin-bottom: 0; }
.process-reader-group-head { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; padding: 6px 2px; border-bottom: 1px solid #e8edf5; }
.group-code { color: #1f3a5f; font-size: 14px; font-weight: 700; }
.group-count { color: #8b95a7; font-size: 12px; }
.process-reader-card { margin-bottom: 10px; padding: 12px 14px; border: 1px solid #e4eaf3; border-radius: 10px; background: #fbfdff; }
.process-reader-card:last-child { margin-bottom: 0; }
.process-reader-card-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.process-index { display: inline-flex; align-items: center; justify-content: center; width: 24px; height: 24px; border-radius: 50%; background: #e8f2ff; color: #2f73d7; font-size: 12px; font-weight: 700; flex: 0 0 auto; }
.process-name { color: #1f2d3d; font-size: 15px; }
.process-metrics { margin-left: auto; display: flex; align-items: center; gap: 14px; color: #7b8798; font-size: 12px; }
.process-metrics b { color: #24415f; font-weight: 600; }
.process-desc-block { display: flex; gap: 12px; padding: 10px 12px; border-radius: 8px; background: #ffffff; border: 1px solid #eef2f8; }
.desc-label { flex: 0 0 auto; color: #8b95a7; font-size: 12px; line-height: 1.8; }
.process-desc-block p { margin: 0; color: #2d3d52; font-size: 14px; line-height: 1.8; white-space: pre-wrap; word-break: break-word; }
.process-desc-block p.is-empty { color: #a6b0be; }
@media (max-width: 680px) {
  .process-metrics { margin-left: 0; width: 100%; }
  .process-desc-block { flex-direction: column; gap: 4px; }
}
</style>
