// 当前公司上下文工具：跨公司用户可在顶栏切换本公司 / 全部公司 / 其他公司。
// 选择结果保存在 sessionStorage，刷新页面保持，退出登录清理；请求统一通过 X-Company-Id 传给后端。

const COMPANY_KEY = 'ct_current_company'

// 把任意输入转成合法的公司ID（0 表示全部公司，正整数表示指定公司），非法返回 null。
function normalizeCompanyId(value) {
  if (value === null || value === undefined || value === '') return null
  const number = Number(value)
  if (!Number.isFinite(number) || number < 0) return null
  return Math.trunc(number)
}

// 登录人可选择的公司列表（来自 /auth/me 与 /auth/login 返回的 companies）。
export function getAllCompanies(user) {
  const list = Array.isArray(user?.companies) ? user.companies : []
  return list
    .map(item => ({ id: normalizeCompanyId(item.id), name: item.name || '' }))
    .filter(item => item.id !== null && item.id > 0)
}

// 是否具备跨公司权限（只有跨公司用户才显示顶栏公司下拉）。
export function isCrossCompanyUser(user) {
  return Boolean(user && user.crossCompany)
}

// 当前选中的公司ID：
// - 非跨公司用户返回 null（不显示下拉、请求不带 X-Company-Id，后端自动使用所属公司）；
// - 跨公司用户未选择过时默认返回所属公司（登录人所属公司），所属公司为集团总部(0)时默认全部公司。
export function getSelectedCompanyId(user) {
  if (!isCrossCompanyUser(user)) return null
  const companies = getAllCompanies(user)
  const homeCompanyId = normalizeCompanyId(user?.companyId ?? 0) ?? 0
  const allowed = new Set(companies.map(item => item.id))
  // 只有后端返回的公司列表中确实存在该公司，才把所属公司作为默认值；否则退回全部公司(0)。
  const validHomeCompanyId = homeCompanyId > 0 && allowed.has(homeCompanyId) ? homeCompanyId : 0
  const raw = window.sessionStorage.getItem(COMPANY_KEY)
  if (raw === null || raw === '') return validHomeCompanyId
  const parsed = normalizeCompanyId(raw)
  if (parsed === null) return validHomeCompanyId
  if (parsed === 0) return 0
  return allowed.has(parsed) ? parsed : validHomeCompanyId
}

// 保存当前选择的公司。
export function setSelectedCompanyId(value) {
  const parsed = normalizeCompanyId(value)
  window.sessionStorage.setItem(COMPANY_KEY, String(parsed === null ? 0 : parsed))
}

// 清理公司选择（退出登录 / 登录切换账号时调用）。
export function clearSelectedCompany() {
  window.sessionStorage.removeItem(COMPANY_KEY)
}

// 请求头 X-Company-Id 的值：非跨公司用户返回 null（不携带）；跨公司用户返回当前选择公司。
export function getCompanyHeaderValue(user) {
  if (!isCrossCompanyUser(user)) return null
  const companyId = getSelectedCompanyId(user)
  return companyId === null ? null : String(companyId)
}

// 顶栏公司下拉选项：所属公司（默认选中）、全部公司、其他公司。
export function buildCompanyTopbarOptions(user) {
  const companies = getAllCompanies(user)
  const homeCompanyId = normalizeCompanyId(user?.companyId ?? 0) ?? 0
  const options = []
  const home = companies.find(item => item.id === homeCompanyId)
  // 所属公司必须是后端返回的有效启用公司，避免出现“本公司（本公司）”这类无效占位。
  if (homeCompanyId > 0 && home) {
    options.push({ value: homeCompanyId, label: (home.name || user?.companyName || '本公司') + '（本公司）' })
  }
  options.push({ value: 0, label: '全部公司' })
  companies.forEach(company => {
    if (company.id !== homeCompanyId) options.push({ value: company.id, label: company.name })
  })
  return options
}

// 业务表单（审批流适用公司、公共账户适用公司等）可选的公司列表，不含「全部公司」。
export function getSelectableCompanies(user) {
  const companies = getAllCompanies(user)
  if (isCrossCompanyUser(user)) return companies
  const homeCompanyId = normalizeCompanyId(user?.companyId ?? 0) ?? 0
  if (homeCompanyId <= 0) return companies
  const own = companies.filter(item => item.id === homeCompanyId)
  if (own.length) return own
  return [{ id: homeCompanyId, name: user?.companyName || '本公司' }]
}