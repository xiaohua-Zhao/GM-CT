import { STAFF_STATUS, isEmployedStaffStatus } from '../constants/business'

const commonColumns = [
  { prop: 'status', label: '状态', width: 90, type: 'status' },
  { prop: 'updatedAt', label: '更新时间', width: 170 }
]

// 身份证号：15 位或 18 位（末位可为 X）
const ID_CARD_PATTERN = '^(?:[1-9]\\d{5}(?:18|19|20)\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]|\\d{15})$'
// 工资构成选项：底薪+绩效可填写工资，计件工按报工计件核算
const SALARY_TYPE_OPTIONS = [
  { value: 1, label: '底薪+绩效' },
  { value: 2, label: '计件工' }
]
// 部门类型：集团总部只能存在一个且由系统初始化，页面新建可选公司根部门/部门/班组
const DEPT_TYPE_OPTIONS = [
  { value: 1, label: '集团总部' },
  { value: 2, label: '公司根部门' },
  { value: 3, label: '部门' },
  { value: 4, label: '班组' }
]
// 默认日期（yyyy-MM-dd），用于入职日期等默认当天字段
function todayText() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

export const crudConfigs = [
  {    key: 'depts', path: '/ct/depts', title: '部门管理', group: '组织权限',
    api: '/ct/depts', keywordField: 'deptName', description: '操作 t_ct_dept，维护部门编码、层级和负责人',
    filters: [
      // 上级部门筛选：下拉选项取部门关联数据，value=0 表示只看顶级部门（无上级）
      { prop: 'parentId', label: '上级部门', type: 'select', lookup: 'depts', includeEmpty: true, emptyLabel: '顶级部门（无上级）', placeholder: '全部上级部门' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:DEPT_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'deptCode', label: '部门编码', width: 110 }, { prop: 'deptName', label: '部门名称', width: 160 },
      { prop: 'shortName', label: '简称', width: 100 },
      { prop: 'deptType', label: '部门类型', width: 110, type: 'option', options: DEPT_TYPE_OPTIONS },
      { prop: 'processStage', label: '阶段工序', width: 110, type: 'option', options: 'ENUM:PROCESS_STAGE' },
      { prop: 'companyId', label: '所属公司ID', width: 100 },
      { prop: 'parentId', label: '上级ID', width: 90 },
      { prop: 'leaderStaffId', label: '负责人ID', width: 100 }, { prop: 'sortNo', label: '排序', width: 80 }, ...commonColumns
    ],
    fields: [
      { prop: 'deptCode', label: '部门编码', type: 'input', required: true },
      { prop: 'deptName', label: '部门名称', type: 'input', required: true },
      { prop: 'shortName', label: '简称', type: 'input' },
      { prop: 'deptType', label: '部门类型', type: 'select', options: DEPT_TYPE_OPTIONS, default: 3 },
      { prop: 'processStage', label: '阶段工序', type: 'select', options: 'ENUM:PROCESS_STAGE', placeholder: '不限制（全部工序）' },
      { prop: 'parentId', label: '上级部门ID', type: 'number' },
      { prop: 'deptPath', label: '部门路径', type: 'input', default: '/' },
      { prop: 'deptLevel', label: '层级', type: 'number', default: 1 },
      { prop: 'leaderStaffId', label: '负责人ID', type: 'number' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:DEPT_STATUS', default: 1 },
      { prop: 'sortNo', label: '排序', type: 'number', default: 0 },
      { prop: 'effectiveDate', label: '生效日期', type: 'input' },
      { prop: 'expireDate', label: '失效日期', type: 'input' },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'staffs', path: '/ct/staffs', title: '人员管理', group: '组织权限',
    api: '/ct/staffs', keywordField: 'staffName', description: '操作 t_ct_staff，维护工号、岗位和部门',
    filters: [
      { prop: 'status', label: '员工状态', type: 'select', options: 'ENUM:STAFF_STATUS', placeholder: '全部状态' },
      { prop: 'deptId', label: '所属部门', type: 'select', lookup: 'depts', filterable: true, placeholder: '全部部门' },
      { prop: 'post', label: '岗位', type: 'input', placeholder: '请输入岗位' }
    ],
    rowActions: [
      { key: 'activate', text: '启动', btn: 'success', visible: row => Number(row.status) === STAFF_STATUS.UNENABLED },
      { key: 'roles', text: '角色', btn: 'warning', adminOnly: true },
      { key: 'resign', text: '离职', btn: 'danger', visible: row => isEmployedStaffStatus(row.status) }
    ], operationWidth: 320,
    columns: [
      { prop: 'staffCode', label: '工号', width: 110 }, { prop: 'staffName', label: '姓名', width: 110 },
      { prop: 'loginName', label: '登录名', width: 120 }, { prop: 'gender', label: '性别', width: 80, type: 'option', options: 'DICT:GENDER' },
      { prop: 'status', label: '状态', width: 90, type: 'option', options: 'ENUM:STAFF_STATUS' },
      { prop: 'phone', label: '电话', width: 140 }, { prop: 'deptId', label: '部门ID', width: 90 },
      { prop: 'post', label: '岗位', width: 120 },
      { prop: 'salaryType', label: '工资构成', width: 110, type: 'option', options: SALARY_TYPE_OPTIONS },
      { prop: 'salary', label: '工资', width: 100, type: 'money' },
      { prop: 'hireDate', label: '入职日期', width: 110 }, { prop: 'leaveDate', label: '离职日期', width: 110 },
      { prop: 'updatedAt', label: '更新时间', width: 170 }
    ],
    fields: [
      { prop: 'staffCode', label: '工号', type: 'input', required: true },
      { prop: 'staffName', label: '姓名', type: 'input', required: true },
      { prop: 'idCard', label: '身份证号', type: 'input', pattern: ID_CARD_PATTERN, patternMessage: '身份证号格式不正确（应为15位或18位）' },
      { prop: 'loginName', label: '登录名', type: 'input' },
      { prop: 'gender', label: '性别', type: 'select', options: 'DICT:GENDER' },
      { prop: 'phone', label: '电话', type: 'input' },
      { prop: 'deptIds', label: '所属部门', type: 'lookup', lookup: 'depts', multiple: true },
      { prop: 'roleIds', label: '角色', type: 'lookup', lookup: 'roles', multiple: true, adminOnly: true, enabledWhen: form => Number(form.status) !== 0 },
      { prop: 'salaryType', label: '工资构成', type: 'select', options: SALARY_TYPE_OPTIONS, default: 1 },
      { prop: 'salary', label: '工资', type: 'number', precision: 2, enabledWhen: form => Number(form.salaryType) === 1 },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:STAFF_STATUS', default: 1 },
      { prop: 'hireDate', label: '入职日期', type: 'date', default: todayText, disabled: true },
      { prop: 'leaveDate', label: '离职日期', type: 'date' },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'roles', path: '/ct/roles', title: '角色管理', group: '组织权限',
    api: '/ct/roles', keywordField: 'roleName', description: '操作 t_ct_role，维护角色和授权范围',
    filters: [
      { prop: 'roleCode', label: '角色编码', type: 'input', placeholder: '请输入角色编码' },
      { prop: 'roleType', label: '角色类型', type: 'select', options: 'DICT:ROLE_TYPE', placeholder: '全部类型' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', placeholder: '全部状态' }
    ],
    rowActions: [
      // 角色授权弹窗保存调用 /ct/permissions/role-batch-save，后端按“权限管理-新增”校验，按钮权限与之对齐。
      { key: 'permission', text: '权限', btn: 'warning', permission: 'add', resource: '/organization?tab=permissions' },
      { key: 'staffAuth', text: '人员授权', btn: 'primary', permission: 'edit' }
    ], operationWidth: 270,
    columns: [
      { prop: 'roleCode', label: '角色编码', width: 140 }, { prop: 'roleName', label: '角色名称', width: 140 },
      { prop: 'roleType', label: '类型', width: 80 }, { prop: 'authScope', label: '授权范围', width: 130, type: 'option', options: AUTH_SCOPE_OPTIONS },
      { prop: 'inheritDept', label: '部门继承', width: 90, type: 'yesNo' }, { prop: 'sortNo', label: '排序', width: 80 }, ...commonColumns
    ],
    fields: [
      { prop: 'roleCode', label: '角色编码', type: 'input', required: true },
      { prop: 'roleName', label: '角色名称', type: 'input', required: true },
      { prop: 'roleType', label: '角色类型', type: 'number', default: 2 },
      { prop: 'authScope', label: '授权范围', type: 'select', options: AUTH_SCOPE_OPTIONS, default: AUTH_SCOPE.DEPT_SUB, required: true },
      { prop: 'inheritDept', label: '是否部门继承', type: 'select', options: 'DICT:YES_NO', default: 1 },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', default: 1 },
      { prop: 'sortNo', label: '排序', type: 'number', default: 0 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'pages', path: '/ct/pages', title: '页面管理', group: '组织权限',
    api: '/ct/pages', keywordField: 'pageName', hideKeywordSearch: true, description: '操作 t_ct_page，维护页面路由和菜单',
    filters: [
      { prop: 'pageName', label: '页面名称', type: 'input', placeholder: '请输入页面名称' },
      { prop: 'pageCode', label: '页面编码', type: 'input', placeholder: '请输入页面编码' }
    ],
    columns: [
      { prop: 'pageCode', label: '页面编码', width: 160 }, { prop: 'pageName', label: '页面名称', width: 140 },
      { prop: 'moduleCode', label: '模块', width: 100 }, { prop: 'routePath', label: '路由', width: 180 },
      { prop: 'isMenu', label: '菜单', width: 80, type: 'yesNo' }, { prop: 'sortNo', label: '排序', width: 80 }, ...commonColumns
    ],
    fields: [
      { prop: 'pageCode', label: '页面编码', type: 'input', required: true },
      { prop: 'pageName', label: '页面名称', type: 'input', required: true },
      { prop: 'moduleCode', label: '模块编码', type: 'input', required: true },
      { prop: 'routePath', label: '路由', type: 'input' },
      { prop: 'pageType', label: '页面类型', type: 'number', default: 1 },
      { prop: 'parentPageId', label: '上级页面ID', type: 'number' },
      { prop: 'isMenu', label: '是否菜单', type: 'select', options: 'DICT:YES_NO', default: 1 },
      { prop: 'icon', label: '图标', type: 'input' },
      { prop: 'sortNo', label: '排序', type: 'number', default: 0 },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'units', path: '/sys/units', title: '单位管理', group: '基础资料',
    api: '/sys/units', keywordField: 'unitName', description: '操作 t_sys_unit，维护客户和往来单位',
    filters: [
      { prop: 'unitType', label: '单位类型', type: 'input', placeholder: '请输入单位类型' },
      { prop: 'contact', label: '联系人', type: 'input', placeholder: '请输入联系人' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:UNIT_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'unitCode', label: '单位编码', width: 120 }, { prop: 'unitName', label: '单位名称', width: 180 },
      { prop: 'shortName', label: '简称', width: 100 }, { prop: 'unitType', label: '类型', width: 100 },
      { prop: 'contact', label: '联系人', width: 110 }, { prop: 'phone', label: '电话', width: 140 }, ...commonColumns
    ],
    fields: [
      { prop: 'unitCode', label: '单位编码', type: 'input', required: true },
      { prop: 'unitName', label: '单位名称', type: 'input', required: true },
      { prop: 'shortName', label: '简称', type: 'input' }, { prop: 'unitType', label: '单位类型', type: 'input' },
      { prop: 'grade', label: '等级', type: 'input' }, { prop: 'contact', label: '联系人', type: 'input' },
      { prop: 'phone', label: '电话', type: 'input', pattern: /^(1[3-9]\d{9}|0\d{2,3}-?\d{7,8}(-\d{1,5})?|400-?\d{3}-?\d{4})$/, patternMessage: '电话格式不正确：请输入 11 位手机号（如 13800138000），或带区号的座机号（如 0371-12345678）' }, { prop: 'taxNo', label: '税号', type: 'input' },
      { prop: 'invoiceTitle', label: '开票抬头', type: 'input' }, { prop: 'settleType', label: '结算方式', type: 'input' },
      { prop: 'creditDays', label: '账期天数', type: 'number' }, { prop: 'deliveryAddr', label: '送货地址', type: 'input' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:UNIT_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'suppliers', path: '/sys/suppliers', title: '供应商管理', group: '基础资料',
    api: '/sys/suppliers', keywordField: 'supName', description: '操作 t_sys_supplier，维护供应商和合作信息',
    filters: [
      { prop: 'supCode', label: '供应商编码', type: 'input', placeholder: '请输入供应商编码' },
      { prop: 'category', label: '合作品类', type: 'input', placeholder: '请输入合作品类' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:SUPPLIER_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'supCode', label: '供应商编码', width: 130 }, { prop: 'supName', label: '供应商名称', width: 180 },
      { prop: 'category', label: '合作品类', width: 120 }, { prop: 'contact', label: '联系人', width: 110 },
      { prop: 'phone', label: '电话', width: 140 }, { prop: 'address', label: '送货/开票地址', minWidth: 180 },
      { prop: 'score', label: '评分', width: 90 }, ...commonColumns
    ],
    fields: [
      { prop: 'supCode', label: '供应商编码', type: 'input', required: true },
      { prop: 'supName', label: '供应商名称', type: 'input', required: true },
      { prop: 'shortName', label: '简称', type: 'input' }, { prop: 'category', label: '合作品类', type: 'input' },
      { prop: 'grade', label: '等级', type: 'input' }, { prop: 'contact', label: '联系人', type: 'input' },
      { prop: 'phone', label: '电话', type: 'input', pattern: /^(1[3-9]\d{9}|0\d{2,3}-?\d{7,8}(-\d{1,5})?|400-?\d{3}-?\d{4})$/, patternMessage: '电话格式不正确：请输入 11 位手机号（如 13800138000），或带区号的座机号（如 0371-12345678）' }, { prop: 'address', label: '送货/开票地址', type: 'input' },
      { prop: 'taxNo', label: '税号', type: 'input' },
      { prop: 'settleType', label: '结算方式', type: 'input' }, { prop: 'creditDays', label: '账期天数', type: 'number' },
      { prop: 'payMethod', label: '付款方式', type: 'input' }, { prop: 'score', label: '评分', type: 'input' },
      { prop: 'startDate', label: '开始日期', type: 'input' }, { prop: 'status', label: '状态', type: 'select', options: 'ENUM:SUPPLIER_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'banks', path: '/sys/banks', title: '银行账户', group: '基础资料',
    api: '/sys/banks', keywordField: 'accountName', description: '操作 t_sys_bank，维护单位和供应商的银行账户（公司公共账户请在“公共账户”页面维护）',
    filters: [
      { prop: 'accountType', label: '账户类型', type: 'select', options: 'DICT:ACCOUNT_TYPE', placeholder: '全部类型' },
      { prop: 'ownerType', label: '所属类型', type: 'select', options: 'DICT:OWNER_TYPE', placeholder: '全部所属类型' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'accountName', label: '账户名称', width: 170 }, { prop: 'bankName', label: '开户行', width: 180 },
      { prop: 'accountNo', label: '账号', width: 180 }, { prop: 'accountType', label: '账户类型', width: 100 },
      { prop: 'ownerType', label: '所属类型', width: 100 }, { prop: 'isDefault', label: '默认', width: 80, type: 'yesNo' }, ...commonColumns
    ],
    fields: [
      { prop: 'accountName', label: '账户名称', type: 'input', required: true },
      { prop: 'bankName', label: '开户行', type: 'input', required: true },
      { prop: 'branchName', label: '开户支行', type: 'input' },
      { prop: 'accountNo', label: '账号', type: 'input', required: true },
      { prop: 'accountType', label: '账户类型', type: 'number', default: 1 },
      { prop: 'ownerType', label: '所属类型', type: 'number', default: 1 },
      { prop: 'ownerId', label: '所属对象ID', type: 'number' },
      { prop: 'currency', label: '币种', type: 'input', default: 'CNY' },
      { prop: 'isDefault', label: '是否默认', type: 'select', options: 'DICT:YES_NO', default: 0 },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', default: 1 },
      { prop: 'effDate', label: '启用日期', type: 'input' },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'commons', path: '/sys/commons', title: '公共信息', group: '基础资料',
    api: '/sys/commons', keywordField: 'dictName', hideKeywordSearch: true, description: '操作 t_sys_common，维护颜色、尺码和面料字典',
    reloadOptionsOnMount: true,
    // 复制公共信息会打开新增弹窗并 POST /sys/commons，按新增权限控制。
    rowActions: [{ key: 'copyCommon', text: '复制', btn: 'warning', permission: 'add' }],
    filters: [
      { prop: 'dictType', label: '字典类型', type: 'input', placeholder: '请输入字典类型' },
      { prop: 'dictCode', label: '字典编码', type: 'input', placeholder: '请输入字典编码' },
      { prop: 'dictName', label: '字典名称', type: 'input', placeholder: '请输入字典名称' },
      { prop: 'pageName', label: '页面名称', type: 'input', placeholder: '请输入页面名称' },
      { prop: 'pageCode', label: '页面编码', type: 'input', placeholder: '请输入页面编码' }
    ],
    columns: [
      { prop: 'dictType', label: '字典类型', width: 120 }, { prop: 'dictCode', label: '字典编码', width: 120 },
      { prop: 'dictName', label: '字典名称', width: 150 },
      { prop: 'pageName', label: '页面名称', minWidth: 150 }, { prop: 'pageCode', label: '页面编码', minWidth: 150 },
      { prop: 'extValue', label: '扩展值', width: 150 },
      { prop: 'sortNo', label: '排序', width: 80 }, { prop: 'isSystem', label: '系统内置', width: 90, type: 'yesNo' }, ...commonColumns
    ],
    fields: [
      { prop: 'dictType', label: '字典类型', type: 'select', options: 'DICT_TYPES', filterable: true, allowCreate: true, required: true },
      { prop: 'dictCode', label: '字典编码', type: 'input', required: true },
      { prop: 'dictName', label: '字典名称', type: 'input', required: true },
      { prop: 'extValue', label: '扩展值', type: 'input' },
      { prop: 'sortNo', label: '排序', type: 'number', default: 0 },
      { prop: 'isSystem', label: '是否系统内置', type: 'select', options: 'DICT:YES_NO', default: 0 },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'styles', path: '/sys/styles', title: '款式管理', group: '基础资料',
    api: '/sys/styles', keywordField: 'styleName', description: '操作 t_sys_style，维护款号、品类和报价',
    createMode: 'page', createPath: '/styles/new', createLabel: '新增款式', detailPath: '/styles/:id', editPath: '/styles/:id',
    filters: [
      { prop: 'styleCode', label: '款号', type: 'input', placeholder: '请输入款号' },
      { prop: 'category', label: '品类', type: 'input', placeholder: '请输入品类' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:STYLE_STATUS', placeholder: '全部状态' }
    ],
    operationWidth: 220,
    rowActions: [{ key: 'copyStyle', text: '复制', btn: 'warning' }],
    columns: [
      { prop: 'styleCode', label: '款号', width: 120 }, { prop: 'styleName', label: '款式名称', width: 170 },
      { prop: 'category', label: '品类', width: 100 }, { prop: 'season', label: '季节', width: 90 },
      { prop: 'quotePrice', label: '报价', width: 100, type: 'money' }, ...commonColumns
    ],
    fields: [
      { prop: 'styleCode', label: '款号', type: 'input', required: true },
      { prop: 'styleName', label: '款式名称', type: 'input', required: true },
      { prop: 'custStyleCode', label: '客户款号', type: 'input' },
      { prop: 'category', label: '品类', type: 'input' },
      { prop: 'season', label: '季节', type: 'select', multiple: true, filterable: true, options: [
        { value: '春', label: '春' }, { value: '夏', label: '夏' }, { value: '秋', label: '秋' }, { value: '冬', label: '冬' }
      ] },
      { prop: 'year', label: '年份', type: 'year' }, { prop: 'gender', label: '适用性别', type: 'number' },
      { prop: 'techDesc', label: '工艺说明', type: 'textarea' }, { prop: 'quotePrice', label: '报价', type: 'number', default: 0 },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:STYLE_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'processes', path: '/sys/processes', title: '工序管理', group: '基础资料',
    api: '/sys/processes', keywordField: 'processName', description: '操作 t_sys_process，维护裁剪、缝制、整烫、包装等工序',
    filters: [
      { prop: 'processStage', label: '阶段工序', type: 'select', options: 'ENUM:PROCESS_STAGE', placeholder: '全部阶段' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'processCode', label: '工序编码', width: 120 }, { prop: 'processName', label: '工序名称', width: 150 },
      { prop: 'processType', label: '工序类型', width: 100, type: 'option', options: 'ENUM:PROCESS_STAGE' },
      { prop: 'processStage', label: '阶段工序', width: 100, type: 'option', options: 'ENUM:PROCESS_STAGE' },
      { prop: 'processDesc', label: '工序说明', minWidth: 190 },
      { prop: 'stdMinute', label: '标准工时', width: 100 }, { prop: 'basePrice', label: '基础工价', width: 100, type: 'money' },
      { prop: 'difficultyRate', label: '默认难度系数', width: 120 },
      { prop: 'isKey', label: '关键工序', width: 90, type: 'yesNo' }, ...commonColumns
    ],
    fields: [
      { prop: 'processCode', label: '工序编码', type: 'input', required: true },
      { prop: 'processName', label: '工序名称', type: 'input', required: true },
      { prop: 'processType', label: '工序类型', type: 'select', options: 'ENUM:PROCESS_STAGE', default: 2 },
      { prop: 'processStage', label: '阶段工序', type: 'select', options: 'ENUM:PROCESS_STAGE', default: 2 },
      { prop: 'processDesc', label: '工序说明', type: 'textarea' },
      { prop: 'deptId', label: '执行部门', type: 'number' }, { prop: 'stdMinute', label: '标准工时', type: 'number', default: 0 },
      { prop: 'basePrice', label: '基础工价', type: 'number', default: 0 },
      { prop: 'difficultyRate', label: '默认难度系数', type: 'number', default: 1, precision: 2 },
      { prop: 'needEquipment', label: '需要设备', type: 'input' },
      { prop: 'isKey', label: '是否关键工序', type: 'select', options: 'DICT:YES_NO', default: 0 },
      { prop: 'sortNo', label: '排序', type: 'number', default: 0 }, { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'materials', path: '/sys/materials', title: '物料管理', group: '基础资料',
    api: '/sys/materials', keywordField: 'matName', description: '操作 t_sys_material，维护面料、辅料和包装材料',
    filters: [
      { prop: 'matCode', label: '物料编码', type: 'input', placeholder: '请输入物料编码' },
      { prop: 'category', label: '类别', type: 'select', options: 'DICT:MATERIAL_CATEGORY', placeholder: '全部类别' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'matCode', label: '物料编码', width: 120 }, { prop: 'matName', label: '物料名称', width: 170 },
      { prop: 'category', label: '类别', width: 100, type: 'option', options: 'DICT:MATERIAL_CATEGORY' },
      { prop: 'matType', label: '细分类型', width: 110 }, { prop: 'spec', label: '规格', width: 130 },
      { prop: 'unit', label: '单位', width: 80 }, { prop: 'safetyQty', label: '安全库存', width: 100 }, ...commonColumns
    ],
    fields: [
      { prop: 'matCode', label: '物料编码', type: 'input', required: true },
      { prop: 'matName', label: '物料名称', type: 'input', required: true },
      { prop: 'category', label: '物料类别', type: 'select', options: 'DICT:MATERIAL_CATEGORY', default: 1 },
      { prop: 'matType', label: '细分类型', type: 'input' }, { prop: 'spec', label: '规格', type: 'input' },
      { prop: 'color', label: '颜色', type: 'input' }, { prop: 'gramWeight', label: '克重', type: 'number' },
      { prop: 'width', label: '幅宽', type: 'number' }, { prop: 'unit', label: '单位', type: 'input' },
      { prop: 'safetyQty', label: '安全库存', type: 'number', default: 0 }, { prop: 'stdPrice', label: '标准单价', type: 'number', default: 0 },
      { prop: 'taxRate', label: '税率', type: 'number', default: 0.13 }, { prop: 'supplierId', label: '默认供应商', type: 'number' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', default: 1 }, { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'staff-depts', path: '/ct/staff-depts', title: '人员部门关系', group: '组织权限',
    api: '/ct/staff-depts', keywordField: 'remark', hideKeywordSearch: true, description: '操作 t_ct_staff_dept，维护人员与部门的多对多关系',
    filters: [
      { prop: 'staffId', label: '人员', type: 'select', lookup: 'staffs', filterable: true, placeholder: '全部人员' },
      { prop: 'deptId', label: '部门', type: 'select', lookup: 'depts', filterable: true, placeholder: '全部部门' },
      { prop: 'status', label: '关系状态', type: 'select', options: 'ENUM:RELATION_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'staffId', label: '人员ID', width: 100 }, { prop: 'deptId', label: '部门ID', width: 100 },
      { prop: 'isPrimary', label: '主部门', width: 90, type: 'yesNo' }, { prop: 'joinDate', label: '加入日期', width: 120 },
      ...commonColumns
    ],
    fields: [
      { prop: 'staffId', label: '人员ID', type: 'number', required: true },
      { prop: 'deptId', label: '部门ID', type: 'number', required: true },
      { prop: 'isPrimary', label: '是否主部门', type: 'select', options: 'DICT:YES_NO', default: 0 },
      { prop: 'joinDate', label: '加入日期', type: 'input' },
      { prop: 'status', label: '关系状态', type: 'select', options: 'ENUM:RELATION_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'staff-roles', path: '/ct/staff-roles', title: '人员角色关系', group: '组织权限',
    api: '/ct/staff-roles', keywordField: 'remark', hideKeywordSearch: true, description: '操作 t_ct_staff_role，维护人员多角色和授予方式',
    filters: [
      { prop: 'staffId', label: '人员', type: 'select', lookup: 'staffs', filterable: true, placeholder: '全部人员' },
      { prop: 'roleId', label: '角色', type: 'select', lookup: 'roles', filterable: true, placeholder: '全部角色' },
      { prop: 'status', label: '关系状态', type: 'select', options: 'ENUM:RELATION_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'staffId', label: '人员ID', width: 100 }, { prop: 'roleId', label: '角色ID', width: 100 },
      { prop: 'grantType', label: '授予方式', width: 120, type: 'option', options: 'DICT:GRANT_TYPE' },
      ...commonColumns
    ],
    fields: [
      { prop: 'staffId', label: '人员ID', type: 'number', required: true },
      { prop: 'roleId', label: '角色ID', type: 'number', required: true },
      { prop: 'grantType', label: '授予方式', type: 'select', options: 'DICT:GRANT_TYPE', default: 1 },
      { prop: 'status', label: '关系状态', type: 'select', options: 'ENUM:RELATION_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'dept-roles', path: '/ct/dept-roles', title: '部门角色关系', group: '组织权限',
    api: '/ct/dept-roles', keywordField: 'remark', hideKeywordSearch: true, description: '操作 t_ct_dept_role，维护部门默认角色和生效日期',
    filters: [
      { prop: 'deptId', label: '部门', type: 'select', lookup: 'depts', filterable: true, placeholder: '全部部门' },
      { prop: 'roleId', label: '角色', type: 'select', lookup: 'roles', filterable: true, placeholder: '全部角色' },
      { prop: 'status', label: '关系状态', type: 'select', options: 'ENUM:RELATION_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'deptId', label: '部门ID', width: 100 }, { prop: 'roleId', label: '角色ID', width: 100 },
      { prop: 'effectiveDate', label: '生效日期', width: 120 }, ...commonColumns
    ],
    fields: [
      { prop: 'deptId', label: '部门ID', type: 'number', required: true },
      { prop: 'roleId', label: '角色ID', type: 'number', required: true },
      { prop: 'status', label: '关系状态', type: 'select', options: 'ENUM:RELATION_STATUS', default: 1 },
      { prop: 'effectiveDate', label: '生效日期', type: 'input' },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'permissions', path: '/ct/permissions', title: '权限管理', group: '组织权限',
    api: '/ct/permissions', keywordField: 'actionCode', hideKeywordSearch: true, description: '操作 t_ct_permission，按角色、部门或人员授予页面动作权限',
    filters: [
      { prop: 'subjectType', label: '主体类型', type: 'select', options: 'DICT:SUBJECT_TYPE', placeholder: '全部主体' },
      { prop: 'actionCode', label: '动作', type: 'select', options: 'DICT:ACTION_CODE', placeholder: '全部动作' },
      { prop: 'operState', label: '操作状态', type: 'select', options: 'DICT:OPER_STATE', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'subjectType', label: '主体类型', width: 100, type: 'option', options: 'DICT:SUBJECT_TYPE' },
      { prop: 'subjectId', label: '主体ID', width: 90 }, { prop: 'pageId', label: '页面ID', width: 90 },
      { prop: 'actionCode', label: '动作', width: 90, type: 'option', options: 'DICT:ACTION_CODE' },
      { prop: 'operState', label: '操作状态', width: 100, type: 'option', options: 'DICT:OPER_STATE' },
      { prop: 'grantSource', label: '授权来源', width: 110, type: 'option', options: 'DICT:GRANT_SOURCE' },
      { prop: 'effTime', label: '生效时间', width: 160 }, { prop: 'expireTime', label: '失效时间', width: 160 }
    ],
    fields: [
      { prop: 'subjectType', label: '主体类型', type: 'select', options: 'DICT:SUBJECT_TYPE', default: 1, required: true },
      { prop: 'subjectId', label: '主体ID', type: 'number', required: true },
      { prop: 'pageId', label: '页面ID', type: 'number', required: true },
      { prop: 'actionCode', label: '动作码', type: 'select', options: 'DICT:ACTION_CODE', default: PERMISSION_ACTION.VIEW, required: true },
      { prop: 'operState', label: '操作状态', type: 'select', options: 'DICT:OPER_STATE', default: 1 },
      { prop: 'grantSource', label: '授权来源', type: 'select', options: 'DICT:GRANT_SOURCE', default: 1 },
      { prop: 'effTime', label: '生效时间', type: 'input' },
      { prop: 'expireTime', label: '失效时间', type: 'input' },
      { prop: 'remark', label: '授权原因', type: 'textarea' }
    ]
  },
  {    key: 'style-processes', path: '/sys/style-processes', title: '款式工序', group: '基础资料',
    api: '/sys/style-processes', keywordField: 'processName', description: '操作 t_sys_style_process，维护款式的工序顺序、工时和计件单价',
    filters: [
      { prop: 'styleId', label: '所属款式', type: 'select', lookup: 'styles', filterable: true, placeholder: '全部款式' },
      { prop: 'processStage', label: '阶段工序', type: 'select', options: 'ENUM:PROCESS_STAGE', placeholder: '全部阶段' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'styleId', label: '款式ID', width: 90 }, { prop: 'processId', label: '工序ID', width: 90 },
      { prop: 'processName', label: '工序名称', width: 140 },
      { prop: 'processStage', label: '阶段工序', width: 100, type: 'option', options: 'ENUM:PROCESS_STAGE' },
      { prop: 'processDesc', label: '工序说明', minWidth: 190 }, { prop: 'seqNo', label: '顺序', width: 80 },
      { prop: 'stdMinute', label: '标准工时', width: 100 }, { prop: 'piecePrice', label: '计件单价', width: 110, type: 'money' },
      { prop: 'difficultyRate', label: '难度系数', width: 100 }, { prop: 'isOutsource', label: '可外协', width: 90, type: 'yesNo' },
      { prop: 'effDate', label: '生效日期', width: 120 }, ...commonColumns
    ],
    fields: [
      { prop: 'styleId', label: '所属款式', type: 'number', required: true },
      { prop: 'processId', label: '工序', type: 'number', required: true },
      { prop: 'processName', label: '工序名称', type: 'input', required: true },
      { prop: 'processStage', label: '阶段工序', type: 'select', options: 'ENUM:PROCESS_STAGE', default: 2 },
      { prop: 'processDesc', label: '工序说明', type: 'textarea' },
      { prop: 'seqNo', label: '工序顺序', type: 'number', default: 1 },
      { prop: 'stdMinute', label: '标准工时', type: 'number', default: 0, precision: 2 },
      { prop: 'piecePrice', label: '计件单价', type: 'number', default: 0, precision: 4 },
      { prop: 'difficultyRate', label: '难度系数', type: 'number', default: 1, precision: 2 },
      { prop: 'isOutsource', label: '是否可外协', type: 'select', options: 'DICT:YES_NO', default: 0 },
      { prop: 'effDate', label: '生效日期', type: 'input', required: true },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'style-materials', path: '/sys/style-materials', title: '款式用料', group: '基础资料',
    api: '/sys/style-materials', keywordField: 'part', description: '操作 t_sys_style_material，维护款式各部位单耗和主辅料（损耗率统一在款式详情设置）',
    filters: [
      { prop: 'styleId', label: '所属款式', type: 'select', lookup: 'styles', filterable: true, placeholder: '全部款式' },
      { prop: 'processStage', label: '工序类型', type: 'select', options: 'ENUM:PROCESS_STAGE', placeholder: '全部工序' },
      { prop: 'isMain', label: '是否主料', type: 'select', options: 'DICT:YES_NO', placeholder: '全部' }
    ],
    columns: [
      { prop: 'styleId', label: '款式ID', width: 90 }, { prop: 'materialId', label: '物料ID', width: 90 },
      { prop: 'part', label: '使用部位', width: 110 }, { prop: 'unit', label: '单位', width: 80 },
      { prop: 'unitConsume', label: '单耗', width: 100 },
      { prop: 'processStage', label: '工序类型', width: 105, type: 'option', options: 'ENUM:PROCESS_STAGE' },
      { prop: 'isMain', label: '主料', width: 80, type: 'yesNo' }, { prop: 'seqNo', label: '排序', width: 80 }
    ],
    fields: [
      { prop: 'styleId', label: '所属款式', type: 'number', required: true },
      { prop: 'materialId', label: '物料', type: 'number', required: true },
      { prop: 'part', label: '使用部位', type: 'input', default: '整件' },
      { prop: 'unit', label: '单位', type: 'input', default: '米' },
      { prop: 'unitConsume', label: '单件用量', type: 'number', default: 0, precision: 4 },
      { prop: 'processStage', label: '工序类型', type: 'select', options: 'ENUM:PROCESS_STAGE', default: 2 },
      { prop: 'isMain', label: '是否主料', type: 'select', options: 'DICT:YES_NO', default: 0 },
      { prop: 'seqNo', label: '排序', type: 'number', default: 0 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  },
  {    key: 'attachments', path: '/sys/attachments', title: '附件管理', group: '基础资料',
    api: '/sys/attachments', keywordField: 'fileName', description: '操作 t_sys_attach，集中管理业务图片、合同、工艺单和质检报告',
    filters: [
      { prop: 'bizType', label: '业务类型', type: 'input', placeholder: '请输入业务类型' },
      { prop: 'category', label: '附件分类', type: 'input', placeholder: '请输入附件分类' },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', placeholder: '全部状态' }
    ],
    columns: [
      { prop: 'fileName', label: '文件名', width: 180 }, { prop: 'bizType', label: '业务类型', width: 100 },
      { prop: 'bizId', label: '业务单据', width: 90 }, { prop: 'category', label: '分类', width: 110 },
      { prop: 'fileSize', label: '大小', width: 100, type: 'fileSize' }, { prop: 'versionNo', label: '版本', width: 70 },
      { prop: 'isPublic', label: '客户可见', width: 90, type: 'yesNo' },
      { prop: 'uploadTime', label: '上传时间', width: 170, type: 'datetime' }, ...commonColumns
    ],
    fields: [
      { prop: 'deptId', label: '归属部门', type: 'number' },
      { prop: 'bizType', label: '业务类型', type: 'select', options: 'DICT:ATTACH_BIZ_TYPE', required: true },
      { prop: 'bizId', label: '业务单据ID', type: 'number', required: true },
      { prop: 'category', label: '附件分类', type: 'input' },
      { prop: 'fileName', label: '原始文件名', type: 'input', required: true },
      { prop: 'fileExt', label: '扩展名', type: 'input' },
      { prop: 'fileSize', label: '文件大小(字节)', type: 'number', default: 0 },
      { prop: 'mimeType', label: 'MIME类型', type: 'input' },
      { prop: 'fileUrl', label: '存储路径', type: 'input', required: true },
      { prop: 'fileHash', label: '文件指纹', type: 'input' },
      { prop: 'versionNo', label: '版本号', type: 'number', default: 1 },
      { prop: 'isPublic', label: '是否客户可见', type: 'select', options: 'DICT:YES_NO', default: 0 },
      { prop: 'uploaderId', label: '上传人', type: 'number' },
      { prop: 'uploadTime', label: '上传时间', type: 'input' },
      { prop: 'sortNo', label: '排序', type: 'number', default: 0 },
      { prop: 'status', label: '状态', type: 'select', options: 'ENUM:ENABLE_STATUS', default: 1 },
      { prop: 'remark', label: '备注', type: 'textarea' }
    ]
  }
]

export const menuGroups = [
  { label: '总览', items: [{ title: '首页', path: '/', key: 'home' }] },
  { label: '组织权限', items: crudConfigs.filter(item => item.group === '组织权限') },
  { label: '基础资料', items: crudConfigs.filter(item => item.group === '基础资料') }
]
import { AUTH_SCOPE, AUTH_SCOPE_OPTIONS, PERMISSION_ACTION } from '../constants/business'
