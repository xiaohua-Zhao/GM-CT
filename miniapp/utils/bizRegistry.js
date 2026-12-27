// 通用业务列表页配置：覆盖生产/业务、仓库、财务等页面。
// 所有接口与 Web 后台共用（/api 下同一套接口），权限资源与后台 t_ct_page.route_path 保持一致。
// 字段类型 t：'' 文本；'m' 金额；'e' 枚举；'d' 字典；'dt' 时间；'yn' 是/否。

function f(p, l, t, k) {
  return { p, l, t: t || '', k: k || '' }
}

const GROUPS = [
  { key: 'biz', name: '生产与业务' },
  { key: 'warehouse', name: '仓储管理' },
  { key: 'finance', name: '财务管理' },
  { key: 'other', name: '计件与设备' }
]

const OUT_STATUS = { 1: '待发出', 2: '已发出', 3: '加工中', 4: '已回货', 5: '结算完成', 6: '取消' }
const IN_STATUS = { 1: '待接单', 2: '已接单', 3: '生产中', 4: '已交付', 5: '结算完成', 6: '取消' }
const QC_RESULT = { 1: '合格', 2: '不合格' }

const STAGE_CHIPS = [
  { label: '全部', value: '' },
  { label: '裁剪', value: 1 },
  { label: '缝制', value: 2 },
  { label: '剪线', value: 3 },
  { label: '整烫', value: 4 },
  { label: '包装', value: 5 },
  { label: '质检', value: 6 }
]

const MODULES = [
  // ===================== 生产与业务 =====================
  {
    key: 'prod-tasks',
    name: '工序任务',
    icon: '🧵',
    group: 'biz',
    description: '各工序任务、进度与质检状态',
    // 后端 /api/pl/tasks/** 允许「全部工序任务」或任一工序页（裁剪/缝制/剪线/整烫/包装）权限
    resources: ['/production/tasks', '/production/cutting', '/production/sewing', '/production/trimming', '/production/ironing', '/production/packing'],
    api: '/pl/tasks',
    chips: STAGE_CHIPS,
    chipParam: 'stage',
    titleProp: 'taskNo',
    status: { field: 'status', type: 'e', key: 'PROD_TASK_STATUS' },
    fields: [
      f('processStage', '工序', 'e', 'PROCESS_STAGE'),
      f('qtyPlan', '计划数量'),
      f('qtyDone', '完成数量'),
      f('qcStatus', '质检', 'e', 'QC_STATUS'),
      f('startDatePlan', '计划开始'),
      f('endDatePlan', '计划结束')
    ],
    detailFields: [
      f('processStage', '工序', 'e', 'PROCESS_STAGE'),
      f('qtyPlan', '计划数量'),
      f('qtyDone', '完成数量'),
      f('status', '任务状态', 'e', 'PROD_TASK_STATUS'),
      f('qcStatus', '质检状态', 'e', 'QC_STATUS'),
      f('qcQtyCheck', '累计抽检'),
      f('qcQtyPass', '累计合格'),
      f('qcQtyReject', '累计不合格'),
      f('startDatePlan', '计划开始'),
      f('endDatePlan', '计划结束'),
      f('updatedAt', '更新时间', 'dt'),
      f('remark', '备注')
    ]
  },
  {
    key: 'purchases',
    name: '采购管理',
    icon: '🛒',
    group: 'biz',
    description: '采购订单、评审与到货进度',
    resource: '/purchases',
    api: '/pu/orders',
    titleProp: 'poNo',
    status: { field: 'status', type: 'e', key: 'PURCHASE_STATUS' },
    fields: [
      f('poDate', '采购日期'),
      f('qtyTotal', '采购数量'),
      f('qtyReceived', '已到货'),
      f('amountTax', '价税合计', 'm'),
      f('expectArriveDate', '预计到货')
    ],
    detailFields: [
      f('companyName', '所属公司'),
      f('sourceType', '需求来源', 'e', 'PURCHASE_SOURCE_TYPE'),
      f('poType', '采购类型', 'd', 'PURCHASE_TYPE'),
      f('poDate', '采购日期'),
      f('expectArriveDate', '预计到货'),
      f('qtyTotal', '采购数量'),
      f('qtyReceived', '已到货数量'),
      f('amount', '采购金额', 'm'),
      f('amountTax', '价税合计', 'm'),
      f('status', '采购状态', 'e', 'PURCHASE_STATUS'),
      f('stockInNo', '入库单号'),
      f('remark', '备注'),
      f('updatedAt', '更新时间', 'dt')
    ]
  },
  {
    key: 'purchase-receipts',
    name: '到货记录',
    icon: '📦',
    group: 'biz',
    description: '采购到货登记与入库确认',
    resource: '/purchases?tab=purchase-receipts',
    api: '/pu/receipts',
    titleProp: 'receiptNo',
    subtitleFields: [f('poNo', '采购单')],
    status: { field: 'status', type: 'e', key: 'RECEIPT_STATUS' },
    fields: [
      f('supplierName', '供应商'),
      f('warehouseName', '仓库'),
      f('receiptDate', '到货日期'),
      f('qtyTotal', '到货数量'),
      f('qtyPassTotal', '合格数'),
      f('qtyRejectTotal', '不合格数')
    ],
    detailFields: [
      f('poNo', '采购单号'),
      f('supplierName', '供应商'),
      f('warehouseName', '仓库'),
      f('receiptDate', '到货日期'),
      f('qtyTotal', '到货数量'),
      f('qtyPassTotal', '合格数'),
      f('qtyRejectTotal', '不合格数'),
      f('stockInNo', '入库单号'),
      f('inspectorName', '验收人'),
      f('confirmedAt', '确认时间'),
      f('status', '状态', 'e', 'RECEIPT_STATUS'),
      f('remark', '备注')
    ]
  },
  {
    key: 'samples',
    name: '样衣管理',
    icon: '👕',
    group: 'biz',
    description: '样衣登记、寄送与客户确认',
    resource: '/samples',
    api: '/sm/samples',
    titleProp: 'sampleNo',
    subtitleFields: [f('customerName', '客户')],
    status: { field: 'status', type: 'e', key: 'SAMPLE_STATUS' },
    fields: [
      f('orderNo', '订单号'),
      f('sampleType', '类型', 'd', 'SAMPLE_TYPE'),
      f('roundNo', '轮次'),
      f('qty', '数量'),
      f('sendDate', '寄出日期'),
      f('confirmResult', '确认结果', 'e', 'SAMPLE_CONFIRM_RESULT')
    ],
    detailFields: [
      f('orderNo', '订单号'),
      f('customerName', '客户公司'),
      f('contactName', '联系人'),
      f('contactPhone', '联系电话'),
      f('sampleType', '样衣类型', 'd', 'SAMPLE_TYPE'),
      f('roundNo', '轮次'),
      f('qty', '数量'),
      f('fee', '打样费用', 'm'),
      f('courierNo', '快递单号'),
      f('sendDate', '寄出日期'),
      f('expectBackDate', '预计回复'),
      f('backDate', '实际回复'),
      f('status', '状态', 'e', 'SAMPLE_STATUS'),
      f('confirmResult', '确认结果', 'e', 'SAMPLE_CONFIRM_RESULT'),
      f('confirmDate', '确认日期'),
      f('remark', '备注')
    ]
  },
  {
    key: 'quality',
    name: '质检管理',
    icon: '🔍',
    group: 'biz',
    description: '生产抽检记录、缺陷与结果',
    resource: '/quality',
    api: '/qc/records',
    titleProp: 'qcNo',
    subtitleFields: [f('styleCode', '款号')],
    status: { field: 'result', map: QC_RESULT },
    fields: [
      f('qcDate', '质检日期'),
      f('processStage', '工序', 'e', 'PROCESS_STAGE'),
      f('styleCode', '款号'),
      f('qtySample', '抽检数'),
      f('qtyPass', '合格数'),
      f('qtyReject', '不合格数')
    ],
    detailFields: [
      f('qcDate', '质检日期'),
      f('processStage', '工序', 'e', 'PROCESS_STAGE'),
      f('styleCode', '款号'),
      f('color', '颜色'),
      f('size', '尺码'),
      f('qtyBatch', '批量数'),
      f('qtySample', '抽检数'),
      f('qtyPass', '合格数'),
      f('qtyReject', '不合格数'),
      f('defectName', '缺陷名称'),
      f('status', '状态', 'e', 'QC_RECORD_STATUS'),
      f('remark', '备注')
    ]
  },
  {
    key: 'shipping',
    name: '成品发货',
    icon: '🚚',
    group: 'biz',
    description: '发货单、出库与客户签收',
    resource: '/shipping',
    api: '/sh/deliveries',
    titleProp: 'deliveryNo',
    subtitleFields: [f('deliveryDate', '发货日期')],
    status: { field: 'status', type: 'e', key: 'DELIVERY_STATUS' },
    fields: [
      f('qty', '发货数量'),
      f('signStatus', '签收', 'e', 'DELIVERY_SIGN_STATUS'),
      f('logisticsCompany', '承运商'),
      f('trackingNo', '物流单号'),
      f('stockOutNo', '出库单号')
    ],
    detailFields: [
      f('qty', '发货数量'),
      f('deliveryDate', '发货日期'),
      f('logisticsCompany', '承运商'),
      f('trackingNo', '物流单号'),
      f('plateNo', '车牌号'),
      f('driverName', '司机'),
      f('driverPhone', '司机电话'),
      f('stockOutNo', '出库单号'),
      f('status', '状态', 'e', 'DELIVERY_STATUS'),
      f('signStatus', '签收状态', 'e', 'DELIVERY_SIGN_STATUS'),
      f('signDate', '签收日期'),
      f('remark', '备注')
    ]
  },
  {
    key: 'outsourcing-out',
    name: '委外加工',
    icon: '🏭',
    group: 'biz',
    description: '委外发出、回货与结算',
    resource: '/outsourcing',
    api: '/oc/out-orders',
    listPath: '/oc/out-orders/list',
    listMode: 'array',
    titleProp: 'outNo',
    subtitleFields: [f('orderNo', '订单')],
    status: { field: 'status', map: OUT_STATUS },
    fields: [
      f('supplierName', '供应商'),
      f('processStage', '工序', 'e', 'PROCESS_STAGE'),
      f('qtyOut', '发出数量'),
      f('qtyBack', '回货数量'),
      f('amount', '金额', 'm'),
      f('sendDate', '发出日期'),
      f('expectBackDate', '预计回货')
    ],
    detailFields: [
      f('orderNo', '订单号'),
      f('supplierName', '供应商'),
      f('styleName', '款式'),
      f('processStage', '工序', 'e', 'PROCESS_STAGE'),
      f('qtyOut', '发出数量'),
      f('qtyBack', '回货数量'),
      f('price', '单价', 'm'),
      f('amount', '金额', 'm'),
      f('sendDate', '发出日期'),
      f('expectBackDate', '预计回货'),
      f('backDate', '实际回货'),
      f('settleNo', '结算单号'),
      f('remark', '备注')
    ]
  },
  {
    key: 'outsourcing-in',
    name: '受托加工',
    icon: '🧶',
    group: 'biz',
    description: '受托接单、交付与结算',
    resource: '/outsourcing',
    api: '/oc/in-orders',
    listPath: '/oc/in-orders/list',
    listMode: 'array',
    titleProp: 'inNo',
    subtitleFields: [f('unitName', '客户')],
    status: { field: 'status', map: IN_STATUS },
    fields: [
      f('clientNo', '客户单号'),
      f('styleName', '款式'),
      f('qtyIn', '接单数量'),
      f('qtyDelivered', '已交付'),
      f('amount', '金额', 'm'),
      f('deliverDatePlan', '计划交付')
    ],
    detailFields: [
      f('clientNo', '客户单号'),
      f('unitName', '客户'),
      f('styleName', '款式'),
      f('qtyIn', '接单数量'),
      f('qtyDelivered', '已交付'),
      f('price', '单价', 'm'),
      f('amount', '金额', 'm'),
      f('receiveDate', '接单日期'),
      f('deliverDatePlan', '计划交付'),
      f('deliverDateAct', '实际交付'),
      f('settleNo', '结算单号'),
      f('remark', '备注')
    ]
  },
  {
    key: 'qr-codes',
    name: '生产二维码',
    icon: '🔳',
    group: 'biz',
    description: '订单二维码与各工序进度预警',
    resource: '/production/qr-codes',
    api: '/pl/qr-codes',
    idField: 'qrId',
    titleProp: 'qrNo',
    subtitleFields: [f('orderNo', '订单'), f('styleCode', '款号')],
    status: { field: 'statusName', type: 'text' },
    fields: [
      f('styleName', '款式'),
      f('totalQty', '总数量'),
      f('packQty', '包装数'),
      f('warningCount', '预警数'),
      f('processSummary', '工序进度')
    ],
    detailFields: [
      f('orderNo', '订单号'),
      f('styleCode', '款号'),
      f('styleName', '款式'),
      f('totalQty', '总数量'),
      f('packQty', '已包装'),
      f('packTotal', '包装总数'),
      f('processDone', '已完成工序'),
      f('processTotal', '工序总数'),
      f('processSummary', '工序进度'),
      f('warningCount', '预警数量'),
      f('warningFirst', '首要预警'),
      f('createdAt', '创建时间', 'dt'),
      f('remark', '备注')
    ]
  },
  {
    key: 'misc-orders',
    name: '其他订单',
    icon: '🗂️',
    group: 'biz',
    description: '设备、固资、装修等费用单据',
    resource: '/misc?tab=misc-orders',
    api: '/ms/orders',
    titleProp: 'miscNo',
    subtitleFields: [f('title', '事由')],
    status: { field: 'status', type: 'e', key: 'MS_ORDER_STATUS' },
    fields: [
      f('orderType', '单据类型', 'd', 'MISC_ORDER_TYPE'),
      f('applyDate', '申请日期'),
      f('amountTax', '价税合计', 'm'),
      f('refNo', '关联单号')
    ],
    detailFields: [
      f('title', '事由'),
      f('companyName', '所属公司'),
      f('orderType', '单据类型', 'd', 'MISC_ORDER_TYPE'),
      f('refNo', '关联单号'),
      f('contractNo', '合同/发票号'),
      f('applyDate', '申请日期'),
      f('amount', '不含税金额', 'm'),
      f('amountTax', '价税合计', 'm'),
      f('payDatePlan', '预计付款'),
      f('expectDate', '预计完成'),
      f('finishDate', '实际完成'),
      f('nextDueDate', '下次到期'),
      f('certNo', '证书/验收单号'),
      f('status', '状态', 'e', 'MS_ORDER_STATUS'),
      f('remark', '备注')
    ]
  },
  {
    key: 'misc-items',
    name: '其他订单明细',
    icon: '📋',
    group: 'biz',
    description: '其他订单的项目、数量与金额',
    resource: '/misc?tab=misc-order-items',
    api: '/ms/order-items',
    titleProp: 'itemName',
    subtitleFields: [f('spec', '规格')],
    fields: [
      f('unit', '单位'),
      f('qty', '数量'),
      f('price', '单价', 'm'),
      f('amount', '金额', 'm'),
      f('assetFlag', '计入固资', 'yn')
    ],
    detailFields: [
      f('spec', '规格型号'),
      f('unit', '单位'),
      f('qty', '数量'),
      f('price', '单价', 'm'),
      f('amount', '金额', 'm'),
      f('assetFlag', '计入固资', 'yn'),
      f('remark', '备注')
    ]
  },

  // ===================== 仓储管理 =====================
  {
    key: 'warehouses',
    name: '仓库管理',
    icon: '🏬',
    group: 'warehouse',
    description: '仓库台账、库位与仓管员',
    resource: '/warehouse?tab=warehouses',
    api: '/st/warehouses',
    keywordPlaceholder: '仓库编码 / 名称',
    titleProp: 'whName',
    subtitleFields: [f('whCode', '编码')],
    status: { field: 'status', type: 'e', key: 'WAREHOUSE_STATUS' },
    fields: [
      f('whType', '仓库类型', 'd', 'WAREHOUSE_TYPE'),
      f('location', '库位地址')
    ],
    detailFields: [
      f('whCode', '仓库编码'),
      f('whName', '仓库名称'),
      f('whType', '仓库类型', 'd', 'WAREHOUSE_TYPE'),
      f('location', '库位地址'),
      f('status', '状态', 'e', 'WAREHOUSE_STATUS'),
      f('remark', '备注')
    ]
  },
  {
    key: 'stocks',
    name: '库存管理',
    icon: '📦',
    group: 'warehouse',
    description: '现存数量、占用与安全库存',
    resource: '/warehouse?tab=stocks',
    api: '/st/stocks',
    keywordPlaceholder: '物品编码 / 名称 / 规格',
    titleProp: 'itemName',
    subtitleFields: [f('itemCode', '编码'), f('spec', '规格')],
    status: { field: 'status', type: 'e', key: 'STOCK_STATUS' },
    fields: [
      f('qtyOnHand', '现存数量'),
      f('lockedQty', '占用数量'),
      f('avgPrice', '结存均价', 'm'),
      f('safetyQty', '安全库存'),
      f('color', '颜色'),
      f('size', '尺码')
    ],
    detailFields: [
      f('itemCode', '物品编码'),
      f('itemName', '物品名称'),
      f('spec', '规格'),
      f('color', '颜色'),
      f('size', '尺码'),
      f('qtyOnHand', '现存数量'),
      f('lockedQty', '占用数量'),
      f('avgPrice', '结存均价', 'm'),
      f('safetyQty', '安全库存'),
      f('status', '状态', 'e', 'STOCK_STATUS')
    ]
  },
  {
    key: 'stock-flows',
    name: '出入库流水',
    icon: '📜',
    group: 'warehouse',
    description: '入库、出库与记账状态',
    resource: '/warehouse?tab=stock-flows',
    api: '/st/flows',
    keywordPlaceholder: '流水号 / 物品 / 来源单号',
    titleProp: 'flowNo',
    subtitleFields: [f('sourceNo', '来源单据')],
    status: { field: 'status', type: 'e', key: 'STOCK_FLOW_STATUS' },
    fields: [
      f('direction', '方向', 'e', 'STOCK_DIRECTION'),
      f('bizType', '业务类型', 'e', 'STOCK_BIZ_TYPE'),
      f('itemName', '物品名称'),
      f('qty', '数量'),
      f('amount', '金额', 'm'),
      f('flowDate', '业务日期')
    ],
    detailFields: [
      f('sourceNo', '关联单据'),
      f('direction', '方向', 'e', 'STOCK_DIRECTION'),
      f('bizType', '业务类型', 'e', 'STOCK_BIZ_TYPE'),
      f('itemName', '物品名称'),
      f('spec', '规格'),
      f('qty', '数量'),
      f('price', '单价', 'm'),
      f('amount', '金额', 'm'),
      f('batchNo', '批次号'),
      f('flowDate', '业务日期'),
      f('status', '记账状态', 'e', 'STOCK_FLOW_STATUS'),
      f('remark', '备注')
    ]
  },

  // ===================== 财务管理 =====================
  {
    key: 'finance-settles',
    name: '结算管理',
    icon: '🧮',
    group: 'finance',
    description: '客户/供应商对账与结算跟踪',
    resource: '/finance?tab=finance-settles',
    api: '/fin/settles',
    titleProp: 'settleNo',
    subtitleFields: [f('partnerName', '往来对象')],
    status: { field: 'status', type: 'e', key: 'FIN_SETTLE_STATUS' },
    fields: [
      f('settleType', '结算类型', 'd', 'SETTLE_TYPE'),
      f('periodStart', '结算起日'),
      f('periodEnd', '结算止日'),
      f('settleAmount', '结算金额', 'm'),
      f('paidAmount', '已收付', 'm'),
      f('settleDate', '结算日期')
    ],
    detailFields: [
      f('settleType', '结算类型', 'd', 'SETTLE_TYPE'),
      f('partnerName', '往来对象'),
      f('periodStart', '结算起日'),
      f('periodEnd', '结算止日'),
      f('settleAmount', '结算金额', 'm'),
      f('paidAmount', '已收付金额', 'm'),
      f('settleDate', '结算日期'),
      f('status', '状态', 'e', 'FIN_SETTLE_STATUS'),
      f('remark', '备注')
    ]
  },
  {
    key: 'finance-receivables',
    name: '应收管理',
    icon: '💰',
    group: 'finance',
    description: '应收单、已收金额与未收余额',
    resource: '/finance?tab=finance-receivables',
    api: '/fin/receivables',
    titleProp: 'flowNo',
    subtitleFields: [f('partnerName', '客户')],
    status: { field: 'settleStatus', type: 'e', key: 'FIN_FLOW_SETTLE_STATUS' },
    fields: [
      f('flowCategory', '类别', 'd', 'FIN_AR_CATEGORY'),
      f('taxInclusive', '价税合计', 'm'),
      f('settledAmount', '已收金额', 'm'),
      f('balance', '未收余额', 'm'),
      f('dueDate', '到期日'),
      f('overdueDays', '逾期天数')
    ],
    detailFields: [
      f('partnerName', '客户'),
      f('flowCategory', '应收类别', 'd', 'FIN_AR_CATEGORY'),
      f('nodeType', '款项类型', 'd', 'FIN_PLAN_NODE'),
      f('sourceNo', '来源单号'),
      f('bizDate', '业务日期'),
      f('dueDate', '到期日'),
      f('overdueDays', '逾期天数'),
      f('taxInclusive', '价税合计', 'm'),
      f('amount', '未税金额', 'm'),
      f('taxAmount', '税额', 'm'),
      f('settledAmount', '已收金额', 'm'),
      f('balance', '未收余额', 'm'),
      f('salesmanName', '业务员'),
      f('settleStatus', '结清状态', 'e', 'FIN_FLOW_SETTLE_STATUS'),
      f('description', '描述'),
      f('remark', '备注')
    ]
  },
  {
    key: 'finance-payables',
    name: '应付管理',
    icon: '💳',
    group: 'finance',
    description: '应付单、已付金额与未付余额',
    resource: '/finance?tab=finance-payables',
    api: '/fin/payables',
    titleProp: 'flowNo',
    subtitleFields: [f('partnerName', '供应商')],
    status: { field: 'settleStatus', type: 'e', key: 'FIN_FLOW_SETTLE_STATUS' },
    fields: [
      f('flowCategory', '类别', 'd', 'FIN_AP_CATEGORY'),
      f('taxInclusive', '价税合计', 'm'),
      f('settledAmount', '已付金额', 'm'),
      f('balance', '未付余额', 'm'),
      f('dueDate', '到期日'),
      f('overdueDays', '逾期天数')
    ],
    detailFields: [
      f('partnerName', '供应商'),
      f('flowCategory', '应付类别', 'd', 'FIN_AP_CATEGORY'),
      f('nodeType', '款项类型', 'd', 'FIN_PLAN_NODE'),
      f('sourceNo', '来源单号'),
      f('bizDate', '业务日期'),
      f('dueDate', '到期日'),
      f('overdueDays', '逾期天数'),
      f('taxInclusive', '价税合计', 'm'),
      f('amount', '未税金额', 'm'),
      f('taxAmount', '税额', 'm'),
      f('settledAmount', '已付金额', 'm'),
      f('balance', '未付余额', 'm'),
      f('invoiceNo', '发票号'),
      f('salesmanName', '采购员'),
      f('settleStatus', '结清状态', 'e', 'FIN_FLOW_SETTLE_STATUS'),
      f('status', '审核状态', 'e', 'FIN_FLOW_STATUS'),
      f('description', '描述'),
      f('remark', '备注')
    ]
  },
  {
    key: 'finance-flows',
    name: '资金流水',
    icon: '📈',
    group: 'finance',
    description: '收付款流水、核销与审核状态',
    resource: '/finance?tab=finance-flows',
    api: '/fin/flows',
    titleProp: 'flowNo',
    subtitleFields: [f('partnerName', '往来对象')],
    status: { field: 'status', type: 'e', key: 'FIN_FLOW_STATUS' },
    fields: [
      f('flowType', '流水类型', 'd', 'FIN_FLOW_TYPE'),
      f('amount', '发生金额', 'm'),
      f('settledAmount', '已核销', 'm'),
      f('bizDate', '业务日期'),
      f('sourceNo', '来源单号')
    ],
    detailFields: [
      f('flowType', '流水类型', 'd', 'FIN_FLOW_TYPE'),
      f('partnerName', '往来对象'),
      f('sourceNo', '来源单号'),
      f('bizDate', '业务日期'),
      f('amount', '发生金额', 'm'),
      f('settledAmount', '已核销金额', 'm'),
      f('settleStatus', '结清状态', 'e', 'FIN_PLAN_STATUS'),
      f('status', '审核状态', 'e', 'FIN_FLOW_STATUS'),
      f('remark', '备注')
    ]
  },
  {
    key: 'finance-plans',
    name: '收付款计划',
    icon: '🗓️',
    group: 'finance',
    description: '收付款节点、计划金额与实收付',
    resource: '/finance?tab=finance-plans',
    api: '/fin/plans',
    titleProp: 'planNo',
    subtitleFields: [f('partnerName', '往来对象')],
    status: { field: 'status', type: 'e', key: 'FIN_PLAN_STATUS' },
    fields: [
      f('direction', '方向', 'd', 'PLAN_DIRECTION'),
      f('planDate', '计划日期'),
      f('planAmount', '计划金额', 'm'),
      f('paidAmount', '已收付', 'm'),
      f('sourceNo', '来源单号')
    ],
    detailFields: [
      f('direction', '方向', 'd', 'PLAN_DIRECTION'),
      f('partnerName', '往来对象'),
      f('sourceNo', '来源单号'),
      f('seqNo', '序号'),
      f('planDate', '计划日期'),
      f('planAmount', '计划金额', 'm'),
      f('paidAmount', '财务已收付', 'm'),
      f('status', '状态', 'e', 'FIN_PLAN_STATUS'),
      f('remark', '备注')
    ]
  },
  {
    key: 'finance-invoices',
    name: '发票管理',
    icon: '🧾',
    group: 'finance',
    description: '开票登记、关联订单与采购',
    resource: '/finance?tab=finance-invoices',
    api: '/fin/invoices',
    titleProp: 'invoiceNo',
    subtitleFields: [f('partnerName', '往来对象')],
    status: { field: 'status', type: 'e', key: 'FIN_INVOICE_STATUS' },
    fields: [
      f('invoiceType', '发票类型', 'd', 'INVOICE_TYPE'),
      f('totalAmount', '价税合计', 'm'),
      f('invoiceDate', '开票日期'),
      f('orderNo', '订单号'),
      f('poNo', '采购单号')
    ],
    detailFields: [
      f('invoiceType', '发票类型', 'd', 'INVOICE_TYPE'),
      f('partnerName', '往来对象'),
      f('totalAmount', '价税合计', 'm'),
      f('invoiceDate', '开票日期'),
      f('orderNo', '订单号'),
      f('poNo', '采购单号'),
      f('status', '状态', 'e', 'FIN_INVOICE_STATUS'),
      f('remark', '备注')
    ]
  },
  {
    key: 'public-accounts',
    name: '公共账户',
    icon: '🏦',
    group: 'finance',
    description: '内部账户余额与当月收支',
    resource: '/public-accounts',
    api: '/fin/company-accounts',
    listMode: 'array',
    keywordPlaceholder: '账户名称 / 账号',
    titleProp: 'accountName',
    subtitleFields: [f('accountNo', '账号')],
    status: { field: 'status', type: 'e', key: 'ENABLE_STATUS' },
    fields: [
      f('bankName', '开户行'),
      f('currentBalance', '当前余额', 'm'),
      f('currentMonthIncome', '本月收入', 'm'),
      f('currentMonthExpense', '本月支出', 'm'),
      f('managerName', '管理人员'),
      f('currency', '币种')
    ],
    detailFields: [
      f('bankName', '银行'),
      f('branchName', '开户支行'),
      f('accountName', '账户名称'),
      f('accountNo', '账号'),
      f('currency', '币种'),
      f('openingBalance', '期初余额', 'm'),
      f('currentBalance', '当前余额', 'm'),
      f('currentMonthIncome', '本月收入', 'm'),
      f('currentMonthExpense', '本月支出', 'm'),
      f('lastMonthIncome', '上月收入', 'm'),
      f('lastMonthExpense', '上月支出', 'm'),
      f('managerName', '管理人员'),
      f('effDate', '启用日期'),
      f('remark', '备注')
    ]
  }
]

function getModule(key) {
  return MODULES.find(item => item.key === key) || null
}

function modulesOfGroup(groupKey) {
  return MODULES.filter(item => item.group === groupKey)
}

module.exports = { GROUPS, MODULES, getModule, modulesOfGroup }
