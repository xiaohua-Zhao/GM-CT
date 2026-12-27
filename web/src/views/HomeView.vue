<template>
  <section class="overview-page">
    <div class="page-heading">
      <div>
        <h1 class="page-title">首页看板</h1>
        <p class="page-desc">基础资料与组织权限一屏总览，点击卡片可进入对应模块。</p>
      </div>
      <div class="page-actions">
        <el-button :loading="loading" @click="loadStats">刷新数据</el-button>
      </div>
    </div>

    <div class="home-stats">
      <article v-for="item in visibleStats" :key="item.key" class="home-stat" @click="go(item)">
        <div class="home-stat-head">
          <span>{{ item.label }}</span>
          <span class="home-stat-icon"><el-icon><component :is="item.icon" /></el-icon></span>
        </div>
        <div class="home-stat-value">{{ item.count }}</div>
        <div class="home-stat-note">{{ item.note }}</div>
      </article>
    </div>

    <div class="home-columns">
      <section v-if="hasQuickAccess" class="content-panel">
        <div class="panel-heading">
          <div>
            <h3>快捷入口</h3>
            <p>从常用模块快速开始工作</p>
          </div>
        </div>
        <div class="quick-grid">
          <article v-if="canView('/organization?tab=staffs') || canView('/organization?tab=depts') || canView('/organization?tab=dept-roles')" class="quick-card" @click="router.push('/organization?tab=staffs')">
            <el-icon><OfficeBuilding /></el-icon>
            <strong>员工与组织</strong>
            <span>部门、员工、角色和页面授权统一维护</span>
          </article>
          <article v-if="canAccessMenuPath('/basic')" class="quick-card" @click="router.push('/basic?tab=units')">
            <el-icon><Goods /></el-icon>
            <strong>基础数据管理</strong>
            <span>单位、供应商、银行账户、款式和物料</span>
          </article>
          <article v-if="canView('/organization?tab=roles')" class="quick-card" @click="router.push('/organization?tab=roles')">
            <el-icon><Key /></el-icon>
            <strong>角色权限</strong>
            <span>为角色勾选页面，并为员工关联多个角色</span>
          </article>
        </div>
      </section>

      <section v-if="hasReadiness" class="content-panel">
        <div class="panel-heading">
          <div>
            <h3>基础模块状态</h3>
            <p>当前已接入的真实业务数据</p>
          </div>
        </div>
        <div class="readiness-list">
          <div v-if="canView('/organization?tab=depts')" class="readiness-item">
            <i class="readiness-dot ok"></i>
            <div><strong>组织架构</strong><span>已维护 {{ countOf('depts') }} 个部门</span></div>
            <span class="readiness-tag">已就绪</span>
          </div>
          <div v-if="canView('/organization?tab=staffs')" class="readiness-item">
            <i class="readiness-dot" :class="{ ok: countOf('staffs') > 0 }"></i>
            <div><strong>员工档案</strong><span>{{ countOf('staffs') > 0 ? '已录入 ' + countOf('staffs') + ' 名员工' : '尚未录入员工资料' }}</span></div>
            <span class="readiness-tag">{{ countOf('staffs') > 0 ? '已就绪' : '待录入' }}</span>
          </div>
          <div v-if="canView('/organization?tab=roles') || canView('/organization?tab=pages')" class="readiness-item">
            <i class="readiness-dot ok"></i>
            <div><strong>角色与页面</strong><span>{{ rolePageSummary }}</span></div>
            <span class="readiness-tag">已就绪</span>
          </div>
          <div v-if="canView('/basic?tab=styles') || canView('/basic?tab=materials')" class="readiness-item">
            <i class="readiness-dot ok"></i>
            <div><strong>基础资料</strong><span>{{ basicSummary }}</span></div>
            <span class="readiness-tag">已就绪</span>
          </div>
        </div>
      </section>
    </div>
  </section>
</template>

<script setup>
import { computed, markRaw, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getPage } from '../api/crud'
import { hasPermission } from '../utils/auth'
import { canAccessMenuPath } from '../utils/permissions'
import { PERMISSION_ACTION } from '../constants/business'
import {
  Box, Collection, Document, Goods, Key, OfficeBuilding, Postcard, UserFilled
} from '@element-plus/icons-vue'

const router = useRouter()
const loading = ref(false)
const stats = reactive([
  { key: 'depts', label: '组织部门', resource: '/organization?tab=depts', count: 0, api: '/ct/depts', path: '/organization', tab: 'depts', icon: markRaw(OfficeBuilding), note: '部门层级与负责人' },
  { key: 'staffs', label: '员工档案', resource: '/organization?tab=staffs', count: 0, api: '/ct/staffs', path: '/organization', tab: 'staffs', icon: markRaw(UserFilled), note: '在岗员工基础资料' },
  { key: 'roles', label: '角色配置', resource: '/organization?tab=roles', count: 0, api: '/ct/roles', path: '/organization', tab: 'roles', icon: markRaw(Key), note: '角色与页面授权' },
  { key: 'pages', label: '系统页面', resource: '/organization?tab=pages', count: 0, api: '/ct/pages', path: '/organization', tab: 'pages', icon: markRaw(Document), note: '页面与访问路径' },
  { key: 'units', label: '合作单位', resource: '/basic?tab=units', count: 0, api: '/sys/units', path: '/basic', tab: 'units', icon: markRaw(OfficeBuilding), note: '客户及合作单位' },
  { key: 'suppliers', label: '供应商', resource: '/basic?tab=suppliers', count: 0, api: '/sys/suppliers', path: '/basic', tab: 'suppliers', icon: markRaw(Goods), note: '物料供应合作伙伴' },
  { key: 'styles', label: '款式档案', resource: '/basic?tab=styles', count: 0, api: '/sys/styles', path: '/basic', tab: 'styles', icon: markRaw(Postcard), note: '款式、报价与成本' },
  { key: 'materials', label: '物料档案', resource: '/basic?tab=materials', count: 0, api: '/sys/materials', path: '/basic', tab: 'materials', icon: markRaw(Box), note: '面辅料及包装材料' }
])

// 只展示并查询当前角色有权查看的页面，避免无权限页面返回 0 或触发无权查询。
const canView = resource => hasPermission(resource, PERMISSION_ACTION.VIEW)
const visibleStats = computed(() => stats.filter(item => canView(item.resource)))
const hasQuickAccess = computed(() => canAccessMenuPath('/organization') || canAccessMenuPath('/basic') ||
  canView('/organization?tab=staffs') || canView('/organization?tab=depts') || canView('/organization?tab=dept-roles') ||
  canView('/organization?tab=roles'))
const hasReadiness = computed(() => canView('/organization?tab=depts') || canView('/organization?tab=staffs') ||
  canView('/organization?tab=roles') || canView('/organization?tab=pages') ||
  canView('/basic?tab=styles') || canView('/basic?tab=materials'))
const rolePageSummary = computed(() => {
  const parts = []
  if (canView('/organization?tab=roles')) parts.push(`${countOf('roles')} 个角色`)
  if (canView('/organization?tab=pages')) parts.push(`${countOf('pages')} 个页面`)
  return parts.join(' · ')
})
const basicSummary = computed(() => {
  const parts = []
  if (canView('/basic?tab=styles')) parts.push(`${countOf('styles')} 个款式`)
  if (canView('/basic?tab=materials')) parts.push(`${countOf('materials')} 种物料`)
  return parts.join(' · ')
})

// 从统计集合中安全读取指定指标数量。
const countOf = key => stats.find(item => item.key === key)?.count || 0
// 跳转到指定的工作区或功能页面。
const go = item => router.push({ path: item.path, query: { tab: item.tab } })

// 加载首页看板所需的统计数据：仅查询当前角色有页面查看权限的模块。
async function loadStats() {
  const targets = visibleStats.value
  loading.value = true
  try {
    const results = await Promise.allSettled(
      targets.map(item => getPage(item.api, { current: 1, size: 1 }))
    )
    results.forEach((result, index) => {
      const item = targets[index]
      if (!item) return
      item.count = result.status === 'fulfilled' && result.value.data?.code === 0
        ? Number(result.value.data?.data?.total || 0)
        : 0
    })
  } finally {
    loading.value = false
  }
}

onMounted(loadStats)
</script>
