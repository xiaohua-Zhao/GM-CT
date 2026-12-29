import { hasPermission } from './auth'
import { PERMISSION_ACTION } from '../constants/business'

const WORKSPACE_BASE = {
  organization: '/organization',
  purchases: '/purchases',
  misc: '/misc',
  finance: '/finance',
  wage: '/wage',
  warehouse: '/warehouse',
  equipment: '/equipment',
  basic: '/basic'
}

const WORKSPACE_TABS = {
  '/organization': ['depts', 'pages', 'roles', 'staffs', 'staff-depts', 'staff-roles', 'dept-roles', 'permissions'],
  '/purchases': ['purchase-orders', 'purchase-receipts'],
  '/misc': ['misc-orders', 'misc-order-items'],
  '/finance': ['finance-settles', 'finance-receivables', 'finance-payables', 'finance-reimbursements', 'finance-wage-bills', 'finance-flows', 'finance-plans', 'finance-invoices'],
  '/wage': ['wage-my-report', 'wage-report-entry', 'wage-reports', 'wage-bills', 'wage-batches', 'wage-payment-items'],
  '/warehouse': ['warehouses', 'stocks', 'stock-flows'],
  '/equipment': ['devices', 'device-logs', 'device-dispatches', 'device-repairs'],
  '/basic': ['units', 'suppliers', 'banks', 'styles', 'processes', 'materials', 'style-processes', 'style-materials', 'attachments', 'sys-config', 'approval-flows', 'code-rules']
}

// 把前端路由转换为页面管理中的权限资源地址。
export function permissionResource(path, query = {}) {
  if (!path) return '/'
  if (path === '/') return '/'
  if (path.startsWith('/orders')) return '/orders'
  if (path === '/purchases/receipts') return '/purchases?tab=purchase-receipts'
  if (path.startsWith('/outsourcing')) return '/outsourcing'
  if (path.startsWith('/purchases')) {
    return query.tab ? `/purchases?tab=${query.tab}` : '/purchases'
  }
  if (path.startsWith('/samples')) return '/samples'
  if (path.startsWith('/quality')) return '/quality'
  if (path.startsWith('/shipping')) return '/shipping'
  if (path === '/basic/commons') return '/basic?tab=commons'
  if (path === '/finance-reimbursements') return '/finance-reimbursements'
  if (path.startsWith('/styles/')) return '/basic?tab=styles'
  if (path === '/production/qr-codes') return '/production/qr-codes'
  if (path === '/production/tasks') return '/production/tasks'
  if (path === '/production/cutting') return '/production/cutting'
  if (path === '/production/sewing') return '/production/sewing'
  if (path === '/production/trimming') return '/production/trimming'
  if (path === '/production/ironing') return '/production/ironing'
  if (path === '/production/packing') return '/production/packing'
  if (path === '/production/qc') return '/production/qc'
  if (path.startsWith('/production')) return '/production'
  const workspace = Object.entries(WORKSPACE_BASE)
    .find(([, base]) => path === base || path.startsWith(base + '/'))
  if (workspace) return query.tab ? `${workspace[1]}?tab=${query.tab}` : workspace[1]
  return path
}

// 判断当前路由是否允许访问。
export function canAccessRoute(path, query = {}, action = PERMISSION_ACTION.VIEW) {
  const resource = permissionResource(path, query)
  if (resource === '/') return true
  if (hasPermission(resource, action)) return true
  // 工作区入口未指定页签时，只要拥有任一页签的查看权限即可进入，由路由自动补齐第一个可访问页签。
  if (action === PERMISSION_ACTION.VIEW && !query.tab && WORKSPACE_TABS[path]) {
    return !!defaultWorkspaceTab(path)
  }
  return false
}

// 工作区入口默认页签：进入不带 tab 的地址时，自动选第一个有查看权限的页签。
export function defaultWorkspaceTab(path) {
  const tabs = WORKSPACE_TABS[path]
  if (!tabs) return ''
  return tabs.find(tab => hasPermission(`${path}?tab=${tab}`, PERMISSION_ACTION.VIEW)) || ''
}

// 工作区菜单只要拥有任意一个页签权限即可显示。
export function canAccessMenuPath(path) {
  if (path === '/') return true
  const tabs = WORKSPACE_TABS[path]
  if (!tabs) return hasPermission(permissionResource(path), PERMISSION_ACTION.VIEW)
  return hasPermission(path, PERMISSION_ACTION.VIEW) || tabs.some(tab => hasPermission(`${path}?tab=${tab}`, PERMISSION_ACTION.VIEW))
}

// 工作区页签对应的权限资源。
export function workspaceTabResource(workspace, tabKey) {
  const base = WORKSPACE_BASE[workspace]
  return base ? `${base}?tab=${tabKey}` : `/${workspace}?tab=${tabKey}`
}

// 过滤当前角色无权查看的工作区页签。
export function allowedWorkspaceTabs(workspace, tabs) {
  return (tabs || []).filter(tab => hasPermission(workspaceTabResource(workspace, tab.key), PERMISSION_ACTION.VIEW))
}
