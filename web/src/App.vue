<template>
  <router-view v-if="isPublicPage" />

  <div v-else class="app-shell">
    <header class="app-topbar">
      <div class="topbar-brand">
        <img :src="logoIcon" alt="成泰" class="topbar-logo" />
        <div class="topbar-title">
          <strong>成泰服饰管理系统</strong>
          <span>CHENGTAI GARMENT MANAGEMENT</span>
        </div>
      </div>
      <div class="topbar-user">
        <el-select
          v-if="showCompanySwitch"
          v-model="selectedCompanyId"
          class="company-select"
          size="small"
          placeholder="当前公司"
          @change="handleCompanyChange"
        >
          <el-option v-for="item in companyOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <span class="user-role">{{ userDisplay }}</span>
        <span class="topbar-divider"></span>
        <span class="system-state"><i></i> 系统在线</span>
        <button type="button" class="logout-button" @click="handleChangePassword">修改密码</button>
        <button type="button" class="logout-button" @click="handleLogout">退出登录</button>
      </div>
    </header>

    <div class="app-body">
      <aside class="app-sidebar">
        <nav class="side-navigation">
          <div v-for="group in menuGroups" :key="group.label" class="menu-group">
            <div class="menu-group-title">{{ group.label }}</div>
            <button
              v-for="item in group.items"
              :key="item.path"
              type="button"
              class="menu-item"
              :class="{ active: isActive(item) }"
              @click="navigate(item.path)"
            >
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.label }}</span>
            </button>
          </div>
        </nav>
        <div class="sidebar-footer">
          <strong>成泰服饰管理系统</strong>
          <span>基础资料与组织权限</span>
        </div>
      </aside>

      <main class="app-main">
        <div v-if="pageTabs.length" class="page-tabs-bar">
          <div class="page-tabs-scroll">
            <button v-for="tab in pageTabs" :key="tab.key" type="button" class="page-tab" :class="{ active: tab.key === activeTabKey }" :title="tab.title" @click="navigateTab(tab)">
              <span class="page-tab-title">{{ tab.title }}</span>
              <span v-if="tab.closable" class="page-tab-close" title="关闭页签" @click.stop="closeTab(tab)">×</span>
            </button>
          </div>
          <div class="page-tabs-actions">
            <button type="button" class="page-tabs-action" :disabled="pageTabs.filter(tab => tab.closable).length <= 1" @click="closeOtherTabs">关闭其他</button>
          </div>
        </div>
        <div class="page-tabs-content">
          <router-view v-slot="{ Component }">
            <keep-alive :max="30">
              <component :is="Component" v-if="Component" :key="activeViewKey" />
            </keep-alive>
          </router-view>
        </div>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Collection, Connection, CreditCard, Document, Goods, House, OfficeBuilding, SetUp, Tickets, UserFilled } from '@element-plus/icons-vue'
import logoIcon from './assets/chengtai-logo-icon.png'
import { changePassword, logout as logoutApi } from './api/auth'
import { clearAuth, getStoredUser } from './utils/auth'
import { syncCurrentUserPermissions } from './utils/authSync'
import { buildCompanyTopbarOptions, getSelectedCompanyId, isCrossCompanyUser, setSelectedCompanyId } from './utils/company'
import { canAccessMenuPath } from './utils/permissions'
import { loadOptions } from './utils/options'

const route = useRoute()
const router = useRouter()
const currentUser = ref(getStoredUser())
const pageTabs = ref([])
// 顶栏公司下拉：仅跨公司用户显示；默认选中登录人所属公司，切换后刷新页面让各页签按新公司重新查询。
const companyOptions = computed(() => buildCompanyTopbarOptions(currentUser.value))
const showCompanySwitch = computed(() => isCrossCompanyUser(currentUser.value) && companyOptions.value.length > 1)
const selectedCompanyId = ref(getSelectedCompanyId(currentUser.value) ?? 0)
watch(
  () => [currentUser.value?.id, currentUser.value?.crossCompany, currentUser.value?.companyId],
  () => {
    selectedCompanyId.value = getSelectedCompanyId(currentUser.value) ?? 0
  }
)
function handleCompanyChange(value) {
  setSelectedCompanyId(value)
  window.location.reload()
}
const isPublicPage = computed(() => route.meta.public === true || route.meta.bare === true)
const activeTabKey = computed(() => route.path)
const activeViewKey = computed(() => route.path)
// 重新拉取当前用户和权限：权限变更后菜单、页签、按钮会立即重新计算，不用重新登录。
async function refreshCurrentUser() {
  if (isPublicPage.value) return
  const user = await syncCurrentUserPermissions()
  if (user) currentUser.value = user
}
function handlePermissionRefresh() {
  refreshCurrentUser()
}
// 已登录时（含刷新页面）加载一次枚举与字典选项。
onMounted(async () => {
  if (isPublicPage.value) return
  await refreshCurrentUser()
  await loadOptions()
  window.addEventListener('focus', handlePermissionRefresh)
  window.addEventListener('ct-permission-changed', handlePermissionRefresh)
})
onUnmounted(() => {
  window.removeEventListener('focus', handlePermissionRefresh)
  window.removeEventListener('ct-permission-changed', handlePermissionRefresh)
})
const userDisplay = computed(() => {
  const user = currentUser.value
  if (!user) return '已登录用户'
  const role = user.roleNames?.[0] || user.post || '员工'
  return user.staffName ? user.staffName + ' · ' + role : user.loginName
})

const allMenuGroups = [
  {
    label: '总览',
    items: [{ label: '首页看板', path: '/', icon: House }]
  },
  {
    label: '业务',
    items: [
      { label: '订单管理', path: '/orders', icon: Document },
      { label: '采购管理', path: '/purchases', icon: Goods },
      { label: '其他事项', path: '/misc', icon: Tickets },
      { label: '成品发货', path: '/shipping', icon: Connection },
      { label: '外部加工', path: '/outsourcing', icon: Connection }
    ]
  },
  {
    label: '生产管理',
    items: [
      { label: '样衣管理', path: '/samples', icon: Tickets },
      { label: '质检管理', path: '/quality', icon: Tickets },
      { label: '生产计划', path: '/production', icon: Document, exact: true },
      { label: '生产二维码', path: '/production/qr-codes', icon: Collection },
      { label: '裁剪任务', path: '/production/cutting', icon: SetUp },
      { label: '缝制任务', path: '/production/sewing', icon: SetUp },
      { label: '剪线任务', path: '/production/trimming', icon: SetUp },
      { label: '整烫任务', path: '/production/ironing', icon: SetUp },
      { label: '包装任务', path: '/production/packing', icon: SetUp },
      { label: '质检任务', path: '/production/qc', icon: SetUp }
    ]
  },
  {
    label: '财务与仓储',
    items: [
      { label: '财务管理', path: '/finance', icon: Tickets },
      { label: '公共账户', path: '/public-accounts', icon: CreditCard },
      { label: '报账单管理', path: '/finance-reimbursements', icon: Tickets },
      { label: '计件工资', path: '/wage', icon: Tickets },
      { label: '仓库管理', path: '/warehouse', icon: Goods },
      { label: '设备管理', path: '/equipment', icon: SetUp }
    ]
  },
  {
    label: '基础资料',
    items: [
      { label: '基础信息管理', path: '/basic', icon: OfficeBuilding },
      { label: '公共信息', path: '/basic/commons', icon: Collection, exact: true }
    ]
  },
  {
    label: '系统',
    items: [{ label: '员工与组织', path: '/organization', icon: UserFilled }]
  }
]

const menuGroups = computed(() => {
  // 依赖当前用户对象，登录、刷新用户权限后菜单立即重新计算。
  void currentUser.value
  return allMenuGroups
    .map(group => ({ ...group, items: group.items.filter(item => canAccessMenuPath(item.path)) }))
    .filter(group => group.items.length)
})

// 判断菜单路径是否与当前路由匹配，用于高亮导航。
// 按路径分段匹配：/finance 只匹配自身，不会误点亮 /finance-reimbursements；
// 多个菜单同时命中时只点亮路径最长（最具体）的那一项。
const activeMenuPath = computed(() => {
  const matched = allMenuGroups
    .flatMap(group => group.items)
    .filter(item => item.exact
      ? route.path === item.path
      : route.path === item.path || (item.path !== '/' && route.path.startsWith(item.path + '/')))
    .map(item => item.path)
  return matched.sort((a, b) => b.length - a.length)[0] || ''
})
const isActive = item => item.path === activeMenuPath.value
// 把当前路由加入全局页签；已存在时只更新最近访问地址，不重复创建。
function syncPageTab(pageRoute) {
  if (!pageRoute || pageRoute.meta?.public) return
  const key = pageRoute.path
  const title = pageTabTitle(pageRoute)
  const existing = pageTabs.value.find(tab => tab.key === key)
  if (existing) {
    existing.fullPath = pageRoute.fullPath
    existing.title = title
  } else {
    pageTabs.value.push({
      key,
      fullPath: pageRoute.fullPath,
      title,
      closable: key !== '/'
    })
  }
}

// 生成页签标题；详情页增加业务主键，避免多个详情页签名称完全相同。
function pageTabTitle(pageRoute) {
  const detailTitles = {
    'order-detail': '订单详情',
    'order-edit': '编辑订单',
    'purchase-detail': '采购详情',
    'style-detail': '款式详情'
  }
  const base = detailTitles[pageRoute.name] || pageRoute.meta?.title || pageRoute.path
  return pageRoute.params?.id ? `${base} #${pageRoute.params.id}` : base
}

// 点击菜单时优先回到该菜单已打开的页签，避免重复打开。
const navigate = path => {
  const opened = pageTabs.value.find(tab => tab.key === path)
  return router.push(opened?.fullPath || path)
}

const navigateTab = tab => {
  if (tab.fullPath === route.fullPath) return
  router.push(tab.fullPath)
}

// 关闭页签；关闭当前页签后自动切到相邻页面。
function closeTab(tab) {
  if (!tab.closable) return
  const index = pageTabs.value.findIndex(item => item.key === tab.key)
  const active = tab.key === activeTabKey.value
  pageTabs.value = pageTabs.value.filter(item => item.key !== tab.key)
  if (!active) return
  const next = pageTabs.value[index] || pageTabs.value[index - 1] || pageTabs.value[0]
  router.push(next?.fullPath || '/')
}

// 只保留首页和当前页签，便于页面较多时快速收起。
function closeOtherTabs() {
  pageTabs.value = pageTabs.value.filter(tab => tab.key === activeTabKey.value || !tab.closable)
}

watch(() => route.fullPath, () => {
  currentUser.value = getStoredUser()
  if (route.meta.public || route.meta.bare) pageTabs.value = []
  else syncPageTab(route)
}, { immediate: true })

// 调用退出接口、清理登录缓存并返回登录页。
async function handleLogout() {
  try {
    await logoutApi()
  } catch {
    // JWT 无状态，即使服务端退出接口失败，本地也必须清除登录状态。
  } finally {
    clearAuth()
    currentUser.value = null
    ElMessage.success('已退出登录')
    await router.replace('/login')
  }
}

// 当前登录员工修改密码，成功后要求重新登录。
async function handleChangePassword() {
  try {
    const oldResult = await ElMessageBox.prompt('请输入当前密码', '修改密码', {
      inputType: 'password', inputPlaceholder: '当前密码', closeOnClickModal: false
    })
    const newResult = await ElMessageBox.prompt('请输入新密码（至少8位，包含字母和数字）', '修改密码', {
      inputType: 'password', inputPlaceholder: '新密码', closeOnClickModal: false
    })
    const response = await changePassword({ oldPassword: oldResult.value, newPassword: newResult.value })
    if (response.data?.code !== 0) throw new Error(response.data?.message || '修改密码失败')
    ElMessage.success('密码修改成功，请重新登录')
    clearAuth()
    currentUser.value = null
    await router.replace('/login')
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.response?.data?.message || error?.message || '修改密码失败')
    }
  }
}
</script>

<style scoped>
.app-main { display: flex; flex-direction: column; padding: 0; overflow: hidden; }
.company-select { width: 156px; margin-right: 12px; }
.company-select :deep(.el-select__wrapper) { min-height: 30px; border-radius: 6px; box-shadow: 0 0 0 1px #cbd8e6 inset; }
.company-select :deep(.el-select__selected-item) { font-size: 13px; color: #1f4f82; font-weight: 600; }
.page-tabs-bar { display: flex; align-items: stretch; flex: 0 0 auto; min-height: 44px; border-bottom: 1px solid #e8edf3; background: #fff; box-shadow: 0 2px 8px rgba(31, 58, 95, .04); }
.page-tabs-scroll { display: flex; align-items: center; gap: 6px; flex: 1; min-width: 0; overflow-x: auto; padding: 7px 10px; scrollbar-width: thin; }
.page-tabs-scroll::-webkit-scrollbar { height: 4px; }
.page-tabs-scroll::-webkit-scrollbar-thumb { border-radius: 4px; background: #cbd5e1; }
.page-tab { display: inline-flex; align-items: center; gap: 7px; flex: 0 0 auto; max-width: 240px; padding: 7px 10px; border: 1px solid #dce4ee; border-radius: 6px; background: #f8fafc; color: #52657c; font-size: 13px; cursor: pointer; transition: all .16s ease; }
.page-tab:hover { border-color: #9db6d2; color: #245786; background: #f2f7fc; }
.page-tab.active { border-color: #3a78b8; background: #eaf3fd; color: #1f5f9e; box-shadow: 0 0 0 1px rgba(58, 120, 184, .12) inset; }
.page-tab-title { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.page-tab-close { display: inline-grid; place-items: center; width: 17px; height: 17px; border-radius: 50%; color: #8da0b4; font-size: 15px; line-height: 1; }
.page-tab-close:hover { color: #c0392b; background: #fdecea; }
.page-tabs-actions { display: flex; align-items: center; flex: 0 0 auto; padding: 0 10px; border-left: 1px solid #edf1f5; }
.page-tabs-action { border: 0; background: transparent; color: #6b7f94; font-size: 12px; cursor: pointer; padding: 5px 6px; }
.page-tabs-action:hover:not(:disabled) { color: #1f5f9e; }
.page-tabs-action:disabled { color: #b8c2ce; cursor: not-allowed; }
.page-tabs-content { flex: 1; min-height: 0; overflow-y: auto; padding: 18px 22px 32px; }
@media (max-width: 680px) { .page-tabs-content { padding: 14px; } .page-tabs-actions { display: none; } .page-tab { max-width: 180px; } }
</style>
