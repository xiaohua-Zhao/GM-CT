import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import WorkspaceView from '../views/WorkspaceView.vue'
import OrderListView from '../views/OrderListView.vue'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'
import AccountUnenabledView from '../views/AccountUnenabledView.vue'
import OrderCreateView from '../views/OrderCreateView.vue'
import OrderDetailView from '../views/OrderDetailView.vue'
import PurchaseCreateView from '../views/PurchaseCreateView.vue'
import PurchaseDetailView from '../views/PurchaseDetailView.vue'
import ModuleView from '../views/ModuleView.vue'
import ProductionPlanView from '../views/ProductionPlanView.vue'
import SampleView from '../views/SampleView.vue'
import StyleDetailView from '../views/StyleDetailView.vue'
import PurchaseReceiptView from '../views/PurchaseReceiptView.vue'
import QualityView from '../views/QualityView.vue'
import ShippingView from '../views/ShippingView.vue'
import ReimbursementView from '../views/ReimbursementView.vue'
import CompanyAccountsView from '../views/CompanyAccountsView.vue'
import OutsourcingView from '../views/OutsourcingView.vue'
import OcDetailView from '../views/OcDetailView.vue'
import { crudConfigs } from '../config/crudConfigs'
import { workspacePathForKey } from '../config/workspaceConfigs'
import { isAuthenticated, getStoredUser, getToken } from '../utils/auth'
import { syncCurrentUserPermissions } from '../utils/authSync'
import { canAccessRoute, defaultWorkspaceTab } from '../utils/permissions'

const legacyRoutes = crudConfigs.map(config => ({
  path: config.path,
  redirect: () => ({ path: workspacePathForKey(config.key), query: { tab: config.key } })
}))

const routes = [
  { path: '/login', name: 'login', component: LoginView, meta: { public: true, title: '登录' } },
  { path: '/register', name: 'register', component: RegisterView, meta: { public: true, title: '注册账号' } },
  { path: '/account-unenabled', name: 'account-unenabled', component: AccountUnenabledView, meta: { bare: true, title: '账号未启用' } },
  { path: '/', name: 'home', component: HomeView, meta: { title: '首页看板' } },
  { path: '/orders', name: 'orders', component: OrderListView, meta: { title: '订单管理' } },
  { path: '/orders/new', name: 'order-create', component: OrderCreateView, meta: { title: '新增订单' } },
  { path: '/orders/:id', name: 'order-detail', component: OrderDetailView, meta: { title: '订单详情' } },
  { path: '/orders/:id/edit', name: 'order-edit', component: OrderDetailView, props: { mode: 'edit' }, meta: { title: '编辑订单' } },
  { path: '/purchases', name: 'purchases', component: WorkspaceView, props: { workspace: 'purchases' }, meta: { title: '采购管理' } },
  { path: '/purchases/new', name: 'purchase-create', component: PurchaseCreateView, meta: { title: '新增采购订单' } },
  { path: '/purchases/:id', name: 'purchase-detail', component: PurchaseDetailView, meta: { title: '采购订单详情' } },
  { path: '/purchases/receipts', name: 'purchase-receipts', component: PurchaseReceiptView, meta: { title: '到货记录' } },
  { path: '/outsourcing', name: 'outsourcing', component: OutsourcingView, meta: { title: '外部加工' } },
  { path: '/outsourcing/out/:id', name: 'outsourcing-out-detail', component: OcDetailView, props: { kind: 'out' }, meta: { title: '委外加工详情' } },
  { path: '/outsourcing/in/:id', name: 'outsourcing-in-detail', component: OcDetailView, props: { kind: 'in' }, meta: { title: '受托加工详情' } },
  { path: '/samples', name: 'samples', component: SampleView, meta: { title: '样衣管理' } },
  { path: '/quality', name: 'quality', component: QualityView, meta: { title: '质检管理' } },
  { path: '/shipping', name: 'shipping', component: ShippingView, meta: { title: '成品发货' } },
  { path: '/production', name: 'production', component: ProductionPlanView, meta: { title: '生产计划' } },
  { path: '/production/qr-codes', name: 'qr-codes', component: () => import('../views/QrCodeView.vue'), meta: { title: '生产二维码' } },
  { path: '/print/qr-labels', name: 'qr-labels', component: () => import('../views/QrLabelView.vue'), meta: { public: true, title: '二维码标签打印' } },
  // 扫码报工落地点：微信扫二维码直接打开，未登录先跳登录再回到本页。
  { path: '/m/qr/:code', name: 'qr-scan', component: () => import('../views/QrScanView.vue'), meta: { public: true, title: '扫码报工' } },
  { path: '/production/cutting', name: 'production-cutting', component: ModuleView, props: { workspace: 'production', configKey: 'cutting-tasks' }, meta: { title: '裁剪任务' } },
  { path: '/production/sewing', name: 'production-sewing', component: ModuleView, props: { workspace: 'production', configKey: 'sewing-tasks' }, meta: { title: '缝制任务' } },
  { path: '/production/trimming', name: 'production-trimming', component: ModuleView, props: { workspace: 'production', configKey: 'trimming-tasks' }, meta: { title: '剪线任务' } },
  { path: '/production/ironing', name: 'production-ironing', component: ModuleView, props: { workspace: 'production', configKey: 'ironing-tasks' }, meta: { title: '整烫任务' } },
  { path: '/production/packing', name: 'production-packing', component: ModuleView, props: { workspace: 'production', configKey: 'packing-tasks' }, meta: { title: '包装任务' } },
  { path: '/production/qc', name: 'production-qc', component: ModuleView, props: { workspace: 'production', configKey: 'qc-tasks' }, meta: { title: '质检任务' } },
  { path: '/production/tasks', name: 'production-tasks', component: ModuleView, props: { workspace: 'production', configKey: 'prod-tasks' }, meta: { title: '全部工序任务' } },
  { path: '/misc', name: 'misc', component: WorkspaceView, props: { workspace: 'misc' }, meta: { title: '其他事项管理' } },
  { path: '/finance', name: 'finance', component: WorkspaceView, props: { workspace: 'finance' }, meta: { title: '财务管理' } },
  { path: '/finance-reimbursements', name: 'finance-reimbursements', component: ReimbursementView, meta: { title: '报账单管理' } },
  { path: '/public-accounts', name: 'public-accounts', component: CompanyAccountsView, meta: { title: '公共账户' } },
  { path: '/wage', name: 'wage', component: WorkspaceView, props: { workspace: 'wage' }, meta: { title: '计件工资' } },
  { path: '/warehouse', name: 'warehouse', component: WorkspaceView, props: { workspace: 'warehouse' }, meta: { title: '仓库管理' } },
  { path: '/equipment', name: 'equipment', component: WorkspaceView, props: { workspace: 'equipment' }, meta: { title: '设备管理' } },
  { path: '/basic', name: 'basic', component: WorkspaceView, props: { workspace: 'basic' }, meta: { title: '基础信息管理' } },
  { path: '/basic/commons', name: 'basic-commons', component: ModuleView, props: { workspace: 'basic', configKey: 'commons' }, meta: { title: '公共信息' } },
  { path: '/styles/new', name: 'style-create', component: StyleDetailView, meta: { title: '新增款式' } },
  { path: '/styles/:id', name: 'style-detail', component: StyleDetailView, meta: { title: '款式详情' } },
  { path: '/organization', name: 'organization', component: WorkspaceView, props: { workspace: 'organization' }, meta: { title: '员工与组织' } },
  { path: '/base', redirect: '/basic' },
  { path: '/sys', redirect: '/organization' },
  // 计价二维码测试页：免登录，便于手机直接扫码访问。
  { path: '/test/quote-qr', name: 'test-quote-qr', component: () => import('../views/QuoteQrView.vue'), meta: { public: true, title: '计价二维码' } },
  ...legacyRoutes,
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 每次页面加载或切换账号后，先同步一次后端最新权限，避免授权变化后仍按旧缓存拦截路由。
let syncedToken = ''

router.beforeEach(async to => {
  // 公共账户已从财务管理页签移至左侧菜单独立页面，兼容旧地址跳转。
  if (to.path === '/finance' && to.query.tab === 'finance-accounts') return { path: '/public-accounts' }
  const authenticated = isAuthenticated()
  if (to.meta.public) {
    if ((to.path === '/login' || to.path === '/register') && authenticated) return '/'
    return true
  }
  if (!authenticated) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const token = getToken()
  if (token && token !== syncedToken) {
    await syncCurrentUserPermissions()
    syncedToken = token
  }
  // 未启用账号允许登录，但不能进入任何业务页面，统一停留在待启用提示页。
  const user = getStoredUser()
  const unenabled = Number(user?.status) === 0
  if (to.path === '/account-unenabled') return unenabled ? true : '/'
  if (unenabled) return '/account-unenabled'
  const fallbackTab = defaultWorkspaceTab(to.path)
  if (fallbackTab && !to.query.tab) {
    return { path: to.path, query: { ...to.query, tab: fallbackTab } }
  }
  if (!canAccessRoute(to.path, to.query)) {
    // 地址里的页签无权限时，跳到该工作区第一个有权限的页签。
    if (fallbackTab) {
      return { path: to.path, query: { ...to.query, tab: fallbackTab } }
    }
    return '/'
  }
  return true
})

router.afterEach(to => {
  document.title = to.meta.title ? to.meta.title + ' · 成泰服饰管理系统' : '成泰服饰管理系统'
})

export default router
