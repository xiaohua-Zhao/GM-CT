// 财务、计件工资、仓库和设备模块的 CRUD 页面配置。
export const operationsConfigs = [
  {
    "key": "finance-settles",
    "path": "/finance-settles",
    "title": "结算管理",
    "api": "/fin/settles",
    "keywordField": "settle_no",
    "autoCodeField": "settleNo",
    "codeBizType": "FIN_SETTLE",
    "description": "和客户、供应商对账时才用；确认后跟踪收付款，平时收款付款不依赖它",
    "filters": [
      { "prop": "settleType", "label": "结算类型", "type": "select", "options": "DICT:SETTLE_TYPE", "placeholder": "全部类型" },
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:FIN_SETTLE_STATUS", "placeholder": "全部状态" },
      { "prop": "partnerName", "label": "往来对象", "type": "input", "placeholder": "往来客户 / 供应商名称" },
      { "prop": "settleDate", "label": "结算日期", "type": "daterange" }
    ],
    "hideDelete": true,
    "operationWidth": 180,
    "rowActions": [
      { "key": "settleConfirm", "text": "确认", "btn": "success", "permission": "approve", "visible": row => Number(row.status) === 1 },
      { "key": "settleItems", "text": "明细", "btn": "info", "permission": "view" },
      { "key": "settleVoid", "text": "作废", "btn": "danger", "permission": "approve", "visible": row => Number(row.status) !== 5 }
    ],
    "columns": [
      {
        "prop": "settleNo",
        "label": "结算单号",
        "width": 130
      },
      {
        "prop": "settleType",
        "label": "结算类型",
        "width": 130,
        "type": "option",
        "options": "DICT:SETTLE_TYPE"
      },
      {
        "prop": "partnerName",
        "label": "往来对象名称",
        "width": 130
      },
      {
        "prop": "periodStart",
        "label": "结算起日",
        "width": 130
      },
      {
        "prop": "periodEnd",
        "label": "结算止日",
        "width": 130
      },
      {
        "prop": "settleAmount",
        "label": "结算金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "paidAmount",
        "label": "已收付金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "settleDate",
        "label": "结算日期",
        "width": 130
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:FIN_SETTLE_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "settleNo",
        "label": "结算单号",
        "type": "input"
      },
      {
        "prop": "settleType",
        "label": "结算类型",
        "type": "select",
        "options": "DICT:SETTLE_TYPE"
      },
      {
        "prop": "partnerType",
        "label": "往来类型",
        "type": "select",
        "options": "DICT:PARTNER_TYPE"
      },
      {
        "prop": "partnerId",
        "label": "往来对象ID",
        "type": "number"
      },
      {
        "prop": "partnerName",
        "label": "往来对象名称",
        "type": "input"
      },
      {
        "prop": "periodStart",
        "label": "结算起日",
        "type": "date"
      },
      {
        "prop": "periodEnd",
        "label": "结算止日",
        "type": "date"
      },
      {
        "prop": "flowCnt",
        "label": "汇总笔数",
        "type": "number"
      },
      {
        "prop": "amountTotal",
        "label": "结算合计",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "discountAmount",
        "label": "折让金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "settleAmount",
        "label": "结算金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "paidAmount",
        "label": "已收付金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "settleDate",
        "label": "结算日期",
        "type": "date",
        "required": true
      },
      {
        "prop": "status",
        "label": "状态",
        "type": "select",
        "options": "ENUM:FIN_SETTLE_STATUS"
      },
      {
        "prop": "confirmBy",
        "label": "确认人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "confirmTime",
        "label": "确认时间",
        "type": "datetime"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "finance-flows",
    "path": "/finance-flows",
    "title": "资金流水",
    "api": "/fin/flows",
    "keywordField": "flow_no",
    "autoCodeField": "flowNo",
    "codeBizType": "FIN_FLOW",
    "description": "收款、付款、费用支出、其他收入统一登记；支持一笔款项核销多张应收应付单据并实时预览账户余额",
    "fixedFilters": { "scope": "flows" },
    "filters": [
      { "prop": "flowType", "label": "流水类型", "type": "select", "options": "DICT:FIN_FLOW_TYPE", "placeholder": "全部类型" },
      { "prop": "settleStatus", "label": "结清状态", "type": "select", "options": "ENUM:FIN_FLOW_SETTLE_STATUS", "placeholder": "全部状态" },
      { "prop": "status", "label": "审核状态", "type": "select", "options": "ENUM:FIN_FLOW_STATUS", "placeholder": "全部状态" },
      { "prop": "partnerName", "label": "往来对象", "type": "input", "placeholder": "客户 / 供应商名称" },
      { "prop": "sourceNo", "label": "订单/来源单号", "type": "input", "placeholder": "关联订单或来源单号" },
      { "prop": "bizDate", "label": "业务日期", "type": "daterange" }
    ],
    "hideAdd": true,
    "toolbarActions": [
      { "key": "quickCreate", "text": "新增资金流水", "btn": "primary", "permission": "edit" }
    ],
    "operationWidth": 240,
    "rowActions": [
      {
        "key": "flowRelations",
        "text": "关联计划",
        "btn": "warning",
        "permission": "view",
        "visible": row => [1, 2].includes(Number(row.flowType))
      }
    ],
    "columns": [
      {
        "prop": "flowNo",
        "label": "流水单号",
        "width": 130
      },
      {
        "prop": "flowType",
        "label": "流水类型",
        "width": 130,
        "type": "option",
        "options": "DICT:FIN_FLOW_TYPE"
      },
      {
        "prop": "partnerName",
        "label": "往来对象名称",
        "width": 130
      },
      {
        "prop": "sourceNo",
        "label": "来源单号",
        "width": 130
      },
      {
        "prop": "accountId",
        "label": "收付账户",
        "width": 150,
        "type": "lookup",
        "lookup": "companyAccounts"
      },
      {
        "prop": "bizDate",
        "label": "业务日期",
        "width": 130
      },
      {
        "prop": "amount",
        "label": "发生金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "settledAmount",
        "label": "已核销金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "settleStatus",
        "label": "结清状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:FIN_PLAN_STATUS"
      },
      {
        "prop": "status",
        "label": "审核状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:FIN_FLOW_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "flowNo",
        "label": "流水单号",
        "type": "input"
      },
      {
        "prop": "businessKey",
        "label": "幂等业务键",
        "type": "input"
      },
      {
        "prop": "flowType",
        "label": "流水类型",
        "type": "select",
        "options": "DICT:FIN_FLOW_TYPE"
      },
      {
        "prop": "partnerType",
        "label": "往来类型",
        "type": "select",
        "options": "DICT:PARTNER_TYPE"
      },
      {
        "prop": "partnerId",
        "label": "往来对象ID",
        "type": "number"
      },
      {
        "prop": "partnerName",
        "label": "往来对象名称",
        "type": "input"
      },
      {
        "prop": "sourceType",
        "label": "来源类型",
        "type": "select",
        "options": "DICT:FLOW_SOURCE_TYPE"
      },
      {
        "prop": "sourceId",
        "label": "来源单据ID",
        "type": "number"
      },
      {
        "prop": "sourceNo",
        "label": "来源单号",
        "type": "input"
      },
      {
        "prop": "bizDate",
        "label": "业务日期",
        "type": "date",
        "required": true
      },
      {
        "prop": "dueDate",
        "label": "到期日期",
        "type": "date"
      },
      {
        "prop": "amount",
        "label": "发生金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "settledAmount",
        "label": "已核销金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "settleStatus",
        "label": "结清状态",
        "type": "select",
        "options": "ENUM:FIN_PLAN_STATUS"
      },
      {
        "prop": "sourceFlowId",
        "label": "核销对象流水",
        "type": "number",
        "lookup": "financeFlows"
      },
      {
        "prop": "finSettleId",
        "label": "结算单",
        "type": "number",
        "lookup": "settlements"
      },
      {
        "prop": "finPlanId",
        "label": "收付款计划",
        "type": "number",
        "lookup": "financePlans"
      },
      {
        "prop": "accountId",
        "label": "收付账户",
        "type": "number",
        "lookup": "companyAccounts"
      },
      {
        "prop": "payMethod",
        "label": "收付方式",
        "type": "select",
        "options": "DICT:PAY_METHOD"
      },
      {
        "prop": "invoiceNo",
        "label": "发票号",
        "type": "input"
      },
      {
        "prop": "operatorId",
        "label": "经办人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "status",
        "label": "审核状态",
        "type": "select",
        "options": "ENUM:FIN_FLOW_STATUS"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "finance-receivables",
    "path": "/finance?tab=finance-receivables",
    "title": "应收管理",
    "api": "/fin/receivables",
    "keywordField": "flow_no",
    "keywordLabel": "关键词",
    "searchPlaceholder": "应收单号 / 客户 / 来源订单号 / 发票号",
    "description": "查看已审核应收、客户回款进度和逾期情况，行上直接收款、开票、调整",
    "summaryApi": "/fin/receivables/summary",
    "selectable": true,
    "toolbarActions": [
      { "key": "financeBatchInvoice", "text": "生成发票", "btn": "primary", "plain": true, "permission": "edit" },
      { "key": "financeReceivableCreate", "text": "新增应收", "btn": "primary", "permission": "add" }
    ],
    "hideAdd": true,
    "hideEdit": true,
    "hideDelete": true,
    "operationWidth": 220,
    "rowActions": [
      { "key": "financeReceipt", "text": "收款", "btn": "success", "permission": "edit" },
      { "key": "financeInvoice", "text": "开票", "btn": "primary", "permission": "edit" },
      { "key": "financeAdjust", "text": "调整", "btn": "warning", "permission": "edit" },
      { "key": "financeDetail", "text": "明细", "btn": "info", "permission": "view" }
    ],
    "emptyText": "暂无应收数据",
    "filters": [
      { "prop": "flowCategory", "label": "应收类别", "type": "select", "options": "DICT:FIN_AR_CATEGORY" },
      { "prop": "settleStatus", "label": "结清状态", "type": "select", "options": "ENUM:FIN_FLOW_SETTLE_STATUS" },
      { "prop": "partnerName", "label": "客户", "type": "input", "placeholder": "客户名称", "filterable": true },
      { "prop": "bizDate", "label": "业务日期", "type": "daterange", "startProp": "dateFrom", "endProp": "dateTo" },
      { "prop": "overdueOnly", "label": "仅看逾期", "type": "switch" }
    ],
    "columns": [
      { "prop": "flowNo", "label": "应收单号", "width": 140 },
      { "prop": "partnerName", "label": "客户", "width": 150 },
      { "prop": "flowCategory", "label": "应收类别", "width": 110, "type": "option", "options": "DICT:FIN_AR_CATEGORY" },
      { "prop": "nodeType", "label": "款项类型", "width": 120, "type": "option", "options": "DICT:FIN_PLAN_NODE" },
      { "prop": "sourceNo", "label": "来源单号", "width": 140, "type": "sourceLink" },
      { "prop": "bizDate", "label": "业务日期", "width": 110 },
      { "prop": "dueDate", "label": "到期日", "width": 110 },
      { "prop": "overdueDays", "label": "逾期天数", "width": 90 },
      { "prop": "taxInclusive", "label": "价税合计（含税）", "width": 130, "type": "money" },
      { "prop": "amount", "label": "未税金额", "width": 110, "type": "money" },
      { "prop": "taxAmount", "label": "税额", "width": 100, "type": "money" },
      { "prop": "settledAmount", "label": "已收金额", "width": 110, "type": "money" },
      { "prop": "balance", "label": "未收余额", "width": 110, "type": "money" },
      { "prop": "settleStatus", "label": "结清状态", "width": 110, "type": "option", "options": "ENUM:FIN_FLOW_SETTLE_STATUS" },
      { "prop": "salesmanName", "label": "业务员", "width": 100 },
      { "prop": "description", "label": "描述", "minWidth": 150 },
      { "prop": "remark", "label": "备注", "minWidth": 160 }
    ],
    "fields": []
  },
  {
    "key": "finance-payables",
    "path": "/finance?tab=finance-payables",
    "title": "应付管理",
    "api": "/fin/payables",
    "keywordField": "flow_no",
    "keywordLabel": "关键词",
    "searchPlaceholder": "应付单号 / 供应商 / 来源订单号 / 发票号",
    "description": "查看已审核应付、供应商付款进度和逾期情况，行上直接付款、收票、调整",
    "summaryApi": "/fin/payables/summary",
    "selectable": true,
    "toolbarActions": [
      { "key": "financeBatchInvoice", "text": "生成发票", "btn": "primary", "plain": true, "permission": "edit" },
      { "key": "financePayableCreate", "text": "新增应付", "btn": "primary", "permission": "add" }
    ],
    "hideAdd": true,
    "hideEdit": true,
    "hideDelete": true,
    "operationWidth": 220,
    "rowActions": [
      { "key": "financePayment", "text": "付款", "btn": "success", "permission": "edit" },
      { "key": "financeInvoice", "text": "收票", "btn": "primary", "permission": "edit" },
      { "key": "financeAdjust", "text": "调整", "btn": "warning", "permission": "edit" },
      { "key": "financeDetail", "text": "明细", "btn": "info", "permission": "view" }
    ],
    "emptyText": "暂无应付数据",
    "filters": [
      { "prop": "flowCategory", "label": "应付类别", "type": "select", "options": "DICT:FIN_AP_CATEGORY" },
      { "prop": "settleStatus", "label": "结清状态", "type": "select", "options": "ENUM:FIN_FLOW_SETTLE_STATUS" },
      { "prop": "partnerName", "label": "供应商", "type": "input", "placeholder": "供应商名称" },
      { "prop": "bizDate", "label": "业务日期", "type": "daterange", "startProp": "dateFrom", "endProp": "dateTo" },
      { "prop": "overdueOnly", "label": "仅看逾期", "type": "switch" }
    ],
    "columns": [
      { "prop": "flowNo", "label": "应付单号", "width": 140 },
      { "prop": "partnerName", "label": "供应商", "width": 150 },
      { "prop": "flowCategory", "label": "应付类别", "width": 110, "type": "option", "options": "DICT:FIN_AP_CATEGORY" },
      { "prop": "nodeType", "label": "款项类型", "width": 120, "type": "option", "options": "DICT:FIN_PLAN_NODE" },
      { "prop": "sourceNo", "label": "来源单号", "width": 140, "type": "sourceLink" },
      { "prop": "bizDate", "label": "业务日期", "width": 110 },
      { "prop": "dueDate", "label": "到期日", "width": 110 },
      { "prop": "overdueDays", "label": "逾期天数", "width": 90 },
      { "prop": "taxInclusive", "label": "价税合计（含税）", "width": 130, "type": "money" },
      { "prop": "amount", "label": "未税金额", "width": 110, "type": "money" },
      { "prop": "taxAmount", "label": "税额", "width": 100, "type": "money" },
      { "prop": "settledAmount", "label": "已付金额", "width": 110, "type": "money" },
      { "prop": "balance", "label": "未付余额", "width": 110, "type": "money" },
      { "prop": "settleStatus", "label": "结清状态", "width": 110, "type": "option", "options": "ENUM:FIN_FLOW_SETTLE_STATUS" },
      { "prop": "invoiceNo", "label": "发票号", "width": 140 },
      { "prop": "salesmanName", "label": "采购员", "width": 100 },
      { "prop": "status", "label": "审核状态", "width": 110, "type": "option", "options": "ENUM:FIN_FLOW_STATUS" },
      { "prop": "description", "label": "描述", "minWidth": 150 },
      { "prop": "remark", "label": "备注", "minWidth": 160 }
    ],
    "fields": []
  },
  {
    "key": "wage-reports",
    "path": "/wage-reports",
    "title": "报工流水",
    "api": "/wg/reports",
    "keywordField": "report_no",
    "autoCodeField": "reportNo",
    "codeBizType": "PIECE_REPORT",
    "description": "工人报工流水：组长、生产部负责人在这里确认件数，确认后才推进进度并进入工资汇总",
    "rowActionPermission": "approve",
    "rowActions": [
      { "key": "confirmReport", "text": "确认", "btn": "success", "visible": row => Number(row.status) === 1 },
      { "key": "rejectReport", "text": "退回", "btn": "warning", "visible": row => Number(row.status) === 1 },
      { "key": "revokeConfirmReport", "text": "撤销确认", "btn": "info", "visible": row => Number(row.status) === 2 }
    ],
    "toolbarActions": [{ "key": "batchConfirmReports", "text": "批量确认", "btn": "success", "plain": true, "permission": "approve" }],
    "selectable": true,
    "filters": [
      { "prop": "status", "label": "报工状态", "type": "select", "options": "ENUM:PIECE_REPORT_STATUS", "placeholder": "全部状态" },
      { "prop": "orderId", "label": "订单", "type": "select", "lookup": "orders", "filterable": true, "placeholder": "全部订单" },
      { "prop": "processStage", "label": "工序", "type": "select", "options": "ENUM:PROCESS_STAGE", "placeholder": "全部工序" },
      { "prop": "deptId", "label": "部门", "type": "select", "lookup": "depts", "filterable": true, "placeholder": "全部部门" },
      { "prop": "staffId", "label": "工人", "type": "select", "lookup": "staffs", "filterable": true, "placeholder": "全部工人" },
      { "prop": "workDate", "label": "报工日期", "type": "daterange", "startProp": "dateFrom", "endProp": "dateTo" }
    ],
    "columns": [
      {
        "prop": "reportNo",
        "label": "报工批次号",
        "width": 130
      },
      {
        "prop": "staffId",
        "label": "工人",
        "width": 130,
        "type": "lookup",
        "lookup": "staffs"
      },
      {
        "prop": "processStage",
        "label": "工序",
        "width": 130,
        "type": "option",
        "options": "ENUM:PROCESS_STAGE"
      },
      {
        "prop": "taskId",
        "label": "工序任务",
        "width": 130,
        "type": "lookup",
        "lookup": "prodTasks"
      },
      {
        "prop": "workDate",
        "label": "报工日期",
        "width": 130
      },
      {
        "prop": "qty",
        "label": "完成件数",
        "width": 130
      },
      {
        "prop": "qtyReject",
        "label": "不合格件数",
        "width": 130
      },
      {
        "prop": "price",
        "label": "单件工价",
        "width": 130
      },
      {
        "prop": "amount",
        "label": "计件金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "status",
        "label": "审批状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:PIECE_REPORT_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "reportNo",
        "label": "报工批次号",
        "type": "input"
      },
      {
        "prop": "seqNo",
        "label": "行号",
        "type": "number"
      },
      {
        "prop": "prodPlanId",
        "label": "生产计划",
        "type": "number",
        "lookup": "prodPlans",
        "required": true
      },
      {
        "prop": "taskId",
        "label": "工序任务",
        "type": "number",
        "lookup": "prodTasks",
        "required": true
      },
      {
        "prop": "orderId",
        "label": "订单",
        "type": "number",
        "lookup": "orders",
        "required": true
      },
      {
        "prop": "processStage",
        "label": "工序",
        "type": "select",
        "options": "ENUM:PROCESS_STAGE"
      },
      {
        "prop": "leaderId",
        "label": "提交组长",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "staffId",
        "label": "工人",
        "type": "number",
        "lookup": "staffs",
        "required": true
      },
      {
        "prop": "workDate",
        "label": "报工日期",
        "type": "date",
        "required": true
      },
      {
        "prop": "qty",
        "label": "完成件数",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "qtyReject",
        "label": "不合格件数",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "qcRecordId",
        "label": "质检记录ID",
        "type": "number"
      },
      {
        "prop": "price",
        "label": "单件工价",
        "type": "number",
        "precision": 4
      },
      {
        "prop": "amount",
        "label": "计件金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "status",
        "label": "审批状态",
        "type": "select",
        "options": "ENUM:PIECE_REPORT_STATUS"
      },
      {
        "prop": "auditorId",
        "label": "财务审批人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "auditTime",
        "label": "审批时间",
        "type": "datetime"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "wage-bills",
    "path": "/wage-bills",
    "title": "工资单",
    "api": "/wg/bills",
    "keywordField": "bill_no",
    "autoCodeField": "billNo",
    "codeBizType": "WAGE_BILL",
    "description": "工资单：按订单结算生成后提交财务，计件工资只在这里累计",
    "filters": [
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:WAGE_BILL_STATUS", "placeholder": "全部状态" },
      { "prop": "orderId", "label": "关联订单", "type": "select", "lookup": "orders", "filterable": true, "placeholder": "全部订单" },
      { "prop": "period", "label": "工资月份", "type": "input", "placeholder": "如 2026-12" },
      { "prop": "staffId", "label": "员工", "type": "select", "lookup": "staffs", "filterable": true, "placeholder": "全部员工" }
    ],
    "selectable": true,
    "toolbarActions": [
      { "key": "generateWageBillsByOrder", "text": "按订单生成工资单", "btn": "primary", "plain": true, "permission": "edit" },
      { "key": "submitWageBillsToFinance", "text": "提交财务", "btn": "success", "plain": true, "permission": "edit" },
      { "key": "generateWageBillsByMonth", "text": "按月上汇总", "btn": "warning", "plain": true, "permission": "edit" }
    ],
    "columns": [
      {
        "prop": "billNo",
        "label": "工资单号",
        "width": 130
      },
      {
        "prop": "period",
        "label": "工资月份",
        "width": 110
      },
      {
        "prop": "orderId",
        "label": "关联订单",
        "width": 130,
        "type": "lookup",
        "lookup": "orders"
      },
      {
        "prop": "staffId",
        "label": "员工",
        "width": 130,
        "type": "lookup",
        "lookup": "staffs"
      },
      {
        "prop": "staffCategory",
        "label": "人员类别",
        "width": 130,
        "type": "option",
        "options": "DICT:STAFF_CATEGORY"
      },
      {
        "prop": "wageType",
        "label": "计薪方式",
        "width": 130,
        "type": "option",
        "options": "DICT:WAGE_TYPE"
      },
      {
        "prop": "amountPiece",
        "label": "计件工资",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "performance",
        "label": "绩效",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "amountPayable",
        "label": "应发金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "paidAmount",
        "label": "实发金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:WAGE_BILL_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "billNo",
        "label": "工资单号",
        "type": "input"
      },
      {
        "prop": "period",
        "label": "工资月份",
        "type": "input",
        "required": true
      },
      {
        "prop": "staffId",
        "label": "员工",
        "type": "number",
        "lookup": "staffs",
        "required": true
      },
      {
        "prop": "staffCategory",
        "label": "人员类别",
        "type": "select",
        "options": "DICT:STAFF_CATEGORY"
      },
      {
        "prop": "wageType",
        "label": "计薪方式",
        "type": "select",
        "options": "DICT:WAGE_TYPE"
      },
      {
        "prop": "qtyTotal",
        "label": "计件总数量",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "amountPiece",
        "label": "计件工资",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "amountTime",
        "label": "底薪/月薪",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "performance",
        "label": "绩效",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "attendDays",
        "label": "出勤天数",
        "type": "number",
        "precision": 1
      },
      {
        "prop": "bonus",
        "label": "奖励",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "deduct",
        "label": "扣款",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "amountPayable",
        "label": "应发金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "paidAmount",
        "label": "实发金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "payDate",
        "label": "发放日期",
        "type": "date"
      },
      {
        "prop": "leaderConfirmedBy",
        "label": "组长确认人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "leaderConfirmedAt",
        "label": "组长确认时间",
        "type": "datetime"
      },
      {
        "prop": "laborReviewedBy",
        "label": "劳资审核人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "laborReviewedAt",
        "label": "劳资审核时间",
        "type": "datetime"
      },
      {
        "prop": "submittedToFinanceBy",
        "label": "提交财务人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "submittedToFinanceAt",
        "label": "提交财务时间",
        "type": "datetime"
      },
      {
        "prop": "financeReviewedBy",
        "label": "财务核对人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "financeReviewedAt",
        "label": "财务核对时间",
        "type": "datetime"
      },
      {
        "prop": "approvedBy",
        "label": "老板批准人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "approvedAt",
        "label": "批准时间",
        "type": "datetime"
      },
      {
        "prop": "payMethod",
        "label": "发放方式",
        "type": "select",
        "options": "DICT:WAGE_PAY_METHOD"
      },
      {
        "prop": "paymentBatchId",
        "label": "发放批次",
        "type": "number",
        "lookup": "wageBatches"
      },
      {
        "prop": "paidBy",
        "label": "出纳",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "paidAt",
        "label": "实际发放时间",
        "type": "datetime"
      },
      {
        "prop": "status",
        "label": "状态",
        "type": "select",
        "options": "ENUM:WAGE_BILL_STATUS"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "wage-batches",
    "path": "/wage-batches",
    "title": "工资发放批次",
    "api": "/wg/payment-batches",
    "keywordField": "batch_no",
    "autoCodeField": "batchNo",
    "codeBizType": "WAGE_BATCH",
    "description": "维护工资发放申请、核对、批准和实发批次",
    "filters": [
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:WAGE_BATCH_STATUS", "placeholder": "全部状态" },
      { "prop": "period", "label": "工资月份", "type": "input", "placeholder": "如 2026-12" }
    ],
    "columns": [
      {
        "prop": "batchNo",
        "label": "发放批次号",
        "width": 130
      },
      {
        "prop": "period",
        "label": "工资月份",
        "width": 130
      },
      {
        "prop": "totalAmount",
        "label": "应发合计",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "staffCount",
        "label": "人数",
        "width": 130
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:WAGE_BATCH_STATUS"
      },
      {
        "prop": "paymentMethod",
        "label": "发放方式",
        "width": 130,
        "type": "option",
        "options": "DICT:WAGE_PAY_METHOD"
      },
      {
        "prop": "paidAt",
        "label": "发放时间",
        "width": 130,
        "type": "datetime"
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "batchNo",
        "label": "发放批次号",
        "type": "input"
      },
      {
        "prop": "period",
        "label": "工资月份",
        "type": "input",
        "required": true
      },
      {
        "prop": "totalAmount",
        "label": "应发合计",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "staffCount",
        "label": "人数",
        "type": "number"
      },
      {
        "prop": "status",
        "label": "状态",
        "type": "select",
        "options": "ENUM:WAGE_BATCH_STATUS"
      },
      {
        "prop": "paymentMethod",
        "label": "发放方式",
        "type": "select",
        "options": "DICT:WAGE_PAY_METHOD"
      },
      {
        "prop": "laborSubmittedBy",
        "label": "劳资提交人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "laborSubmittedAt",
        "label": "劳资提交时间",
        "type": "datetime"
      },
      {
        "prop": "financeConfirmedBy",
        "label": "财务核对人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "financeConfirmedAt",
        "label": "财务核对时间",
        "type": "datetime"
      },
      {
        "prop": "approvedBy",
        "label": "批准人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "approvedAt",
        "label": "批准时间",
        "type": "datetime"
      },
      {
        "prop": "paidBy",
        "label": "发放人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "paidAt",
        "label": "发放时间",
        "type": "datetime"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "wage-payment-items",
    "path": "/wage-payment-items",
    "title": "工资发放明细",
    "api": "/wg/payment-items",
    "keywordField": "remark",
    "hideKeywordSearch": true,
    "description": "维护每张工资单在发放批次中的实发明细",
    "filters": [
      { "prop": "paymentBatchId", "label": "发放批次", "type": "select", "lookup": "wageBatches", "filterable": true, "placeholder": "全部批次" },
      { "prop": "staffId", "label": "员工", "type": "select", "lookup": "staffs", "filterable": true, "placeholder": "全部员工" },
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:WAGE_ITEM_STATUS", "placeholder": "全部状态" }
    ],
    "columns": [
      {
        "prop": "paymentBatchId",
        "label": "工资发放批次",
        "width": 130,
        "type": "lookup",
        "lookup": "wageBatches"
      },
      {
        "prop": "billId",
        "label": "工资单",
        "width": 130,
        "type": "lookup",
        "lookup": "wageBills"
      },
      {
        "prop": "staffId",
        "label": "员工",
        "width": 130,
        "type": "lookup",
        "lookup": "staffs"
      },
      {
        "prop": "amount",
        "label": "实发金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "paymentMethod",
        "label": "发放方式",
        "width": 130,
        "type": "option",
        "options": "DICT:WAGE_PAY_METHOD"
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:WAGE_ITEM_STATUS"
      },
      {
        "prop": "paidAt",
        "label": "发放时间",
        "width": 130,
        "type": "datetime"
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "paymentBatchId",
        "label": "工资发放批次",
        "type": "number",
        "lookup": "wageBatches",
        "required": true
      },
      {
        "prop": "billId",
        "label": "工资单",
        "type": "number",
        "lookup": "wageBills",
        "required": true
      },
      {
        "prop": "staffId",
        "label": "员工",
        "type": "number",
        "lookup": "staffs",
        "required": true
      },
      {
        "prop": "amount",
        "label": "实发金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "paymentMethod",
        "label": "发放方式",
        "type": "select",
        "options": "DICT:WAGE_PAY_METHOD"
      },
      {
        "prop": "finFlowId",
        "label": "资金流水",
        "type": "number",
        "lookup": "financeFlows"
      },
      {
        "prop": "status",
        "label": "状态",
        "type": "select",
        "options": "ENUM:WAGE_ITEM_STATUS"
      },
      {
        "prop": "paidAt",
        "label": "发放时间",
        "type": "datetime"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "warehouses",
    "path": "/warehouses",
    "title": "仓库管理",
    "api": "/st/warehouses",
    "keywordField": "wh_name",
    "autoCodeField": "whCode",
    "codeBizType": "WAREHOUSE",
    "description": "维护原料、辅料、成品、半成品和不良品仓库",
    "filters": [
      { "prop": "whType", "label": "仓库类型", "type": "select", "options": "DICT:WAREHOUSE_TYPE", "placeholder": "全部类型" },
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:WAREHOUSE_STATUS", "placeholder": "全部状态" }
    ],
    "columns": [
      {
        "prop": "whCode",
        "label": "仓库编码",
        "width": 130
      },
      {
        "prop": "whName",
        "label": "仓库名称",
        "width": 130
      },
      {
        "prop": "whType",
        "label": "仓库类型",
        "width": 130,
        "type": "option",
        "options": "DICT:WAREHOUSE_TYPE"
      },
      {
        "prop": "location",
        "label": "库位地址",
        "width": 130
      },
      {
        "prop": "managerId",
        "label": "仓管员",
        "width": 130,
        "type": "lookup",
        "lookup": "staffs"
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:WAREHOUSE_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "whCode",
        "label": "仓库编码",
        "type": "input"
      },
      {
        "prop": "whName",
        "label": "仓库名称",
        "type": "input",
        "required": true
      },
      {
        "prop": "whType",
        "label": "仓库类型",
        "type": "select",
        "options": "DICT:WAREHOUSE_TYPE"
      },
      {
        "prop": "location",
        "label": "库位地址",
        "type": "input"
      },
      {
        "prop": "managerId",
        "label": "仓管员",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "status",
        "label": "状态",
        "type": "select",
        "options": "ENUM:WAREHOUSE_STATUS"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "stocks",
    "path": "/stocks",
    "title": "库存管理",
    "api": "/st/stocks",
    "keywordField": "item_name",
    "description": "维护材料与成品现存、占用、均价和安全库存",
    "filters": [
      { "prop": "warehouseId", "label": "仓库", "type": "select", "lookup": "warehouses", "filterable": true, "placeholder": "全部仓库" },
      { "prop": "itemCode", "label": "物料编码", "type": "input", "placeholder": "物料 / 款号编码" },
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:STOCK_STATUS", "placeholder": "全部状态" }
    ],
    "columns": [
      {
        "prop": "warehouseId",
        "label": "仓库",
        "width": 130,
        "type": "lookup",
        "lookup": "warehouses"
      },
      {
        "prop": "itemCode",
        "label": "物品编码",
        "width": 130
      },
      {
        "prop": "itemName",
        "label": "物品名称",
        "width": 130
      },
      {
        "prop": "spec",
        "label": "规格",
        "width": 130
      },
      {
        "prop": "color",
        "label": "颜色",
        "width": 130
      },
      {
        "prop": "size",
        "label": "尺码",
        "width": 130
      },
      {
        "prop": "qtyOnHand",
        "label": "现存数量",
        "width": 130
      },
      {
        "prop": "lockedQty",
        "label": "占用数量",
        "width": 130
      },
      {
        "prop": "avgPrice",
        "label": "结存均价",
        "width": 130
      },
      {
        "prop": "safetyQty",
        "label": "安全库存",
        "width": 130
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:STOCK_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "warehouseId",
        "label": "仓库",
        "type": "number",
        "lookup": "warehouses",
        "required": true
      },
      {
        "prop": "itemType",
        "label": "物品类型",
        "type": "select",
        "options": "DICT:ITEM_TYPE"
      },
      {
        "prop": "itemId",
        "label": "物品ID",
        "type": "number",
        "required": true
      },
      {
        "prop": "itemCode",
        "label": "物品编码",
        "type": "input",
        "required": true
      },
      {
        "prop": "itemName",
        "label": "物品名称",
        "type": "input",
        "required": true
      },
      {
        "prop": "spec",
        "label": "规格",
        "type": "input"
      },
      {
        "prop": "color",
        "label": "颜色",
        "type": "input"
      },
      {
        "prop": "size",
        "label": "尺码",
        "type": "input"
      },
      {
        "prop": "unit",
        "label": "单位",
        "type": "input"
      },
      {
        "prop": "qtyOnHand",
        "label": "现存数量",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "lockedQty",
        "label": "占用数量",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "avgPrice",
        "label": "结存均价",
        "type": "number",
        "precision": 4
      },
      {
        "prop": "safetyQty",
        "label": "安全库存",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "lastInDate",
        "label": "最后入库日",
        "type": "date"
      },
      {
        "prop": "lastOutDate",
        "label": "最后出库日",
        "type": "date"
      },
      {
        "prop": "status",
        "label": "状态",
        "type": "select",
        "options": "ENUM:STOCK_STATUS"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "stock-flows",
    "path": "/stock-flows",
    "title": "出入库流水",
    "api": "/st/flows",
    "keywordField": "item_name",
    "autoCodeField": "flowNo",
    "codeBizType": "STOCK_FLOW",
    "description": "维护材料与成品出入库、批次和来源信息",
    "filters": [
      { "prop": "warehouseId", "label": "仓库", "type": "select", "lookup": "warehouses", "filterable": true, "placeholder": "全部仓库" },
      { "prop": "direction", "label": "方向", "type": "select", "options": "DICT:STOCK_DIRECTION", "placeholder": "全部方向" },
      { "prop": "bizType", "label": "业务类型", "type": "select", "options": "DICT:STOCK_BIZ_TYPE", "placeholder": "全部业务类型" },
      { "prop": "sourceNo", "label": "订单/来源单号", "type": "input", "placeholder": "关联订单、发货或采购单号" },
      { "prop": "status", "label": "记账状态", "type": "select", "options": "ENUM:STOCK_FLOW_STATUS", "placeholder": "全部状态" },
      { "prop": "flowDate", "label": "业务日期", "type": "daterange" }
    ],
    "selectable": true,
    "rowActionPermission": "approve",
    "toolbarActions": [
      { "key": "batchConfirmStockFlows", "text": "批量确认出入库", "btn": "success", "plain": true, "permission": "approve" },
      { "key": "batchDeleteStockFlows", "text": "批量删除", "btn": "danger", "plain": true, "permission": "delete" }
    ],
    "columns": [
      {
        "prop": "flowNo",
        "label": "出入库单号",
        "width": 130
      },
      {
        "prop": "sourceNo",
        "label": "关联单据",
        "width": 150
      },
      {
        "prop": "direction",
        "label": "方向",
        "width": 130,
        "type": "option",
        "options": "DICT:STOCK_DIRECTION"
      },
      {
        "prop": "bizType",
        "label": "业务类型",
        "width": 130,
        "type": "option",
        "options": "DICT:STOCK_BIZ_TYPE"
      },
      {
        "prop": "warehouseId",
        "label": "仓库",
        "width": 130,
        "type": "lookup",
        "lookup": "warehouses"
      },
      {
        "prop": "itemName",
        "label": "物品名称",
        "width": 130
      },
      {
        "prop": "qty",
        "label": "数量",
        "width": 130
      },
      {
        "prop": "price",
        "label": "单价",
        "width": 130
      },
      {
        "prop": "amount",
        "label": "金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "batchNo",
        "label": "批次号",
        "width": 130
      },
      {
        "prop": "flowDate",
        "label": "业务日期",
        "width": 130
      },
      {
        "prop": "status",
        "label": "记账状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:STOCK_FLOW_STATUS"
      }
    ],
    "rowActions": [
      {
        "key": "confirmStockFlow",
        "text": row => Number(row.direction) === 2 ? '确认出库' : '确认入库',
        "btn": "success",
        "visible": row => Number(row.status) === 10
      }
    ],
    "fields": [
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "flowNo",
        "label": "出入库单号",
        "type": "input"
      },
      {
        "prop": "seqNo",
        "label": "行号",
        "type": "number"
      },
      {
        "prop": "direction",
        "label": "方向",
        "type": "select",
        "options": "DICT:STOCK_DIRECTION"
      },
      {
        "prop": "bizType",
        "label": "业务类型",
        "type": "select",
        "options": "DICT:STOCK_BIZ_TYPE"
      },
      {
        "prop": "warehouseId",
        "label": "仓库",
        "type": "number",
        "lookup": "warehouses",
        "required": true
      },
      {
        "prop": "itemType",
        "label": "物品类型",
        "type": "select",
        "options": "DICT:ITEM_TYPE"
      },
      {
        "prop": "itemId",
        "label": "物品ID",
        "type": "number",
        "required": true
      },
      {
        "prop": "itemCode",
        "label": "物品编码",
        "type": "input",
        "required": true
      },
      {
        "prop": "itemName",
        "label": "物品名称",
        "type": "input",
        "required": true
      },
      {
        "prop": "color",
        "label": "颜色",
        "type": "input"
      },
      {
        "prop": "size",
        "label": "尺码",
        "type": "input"
      },
      {
        "prop": "unit",
        "label": "单位",
        "type": "input"
      },
      {
        "prop": "qty",
        "label": "数量",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "price",
        "label": "单价",
        "type": "number",
        "precision": 4
      },
      {
        "prop": "amount",
        "label": "金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "batchNo",
        "label": "批次号",
        "type": "input"
      },
      {
        "prop": "sourceType",
        "label": "来源类型",
        "type": "select",
        "options": "DICT:STOCK_SOURCE_TYPE",
        "default": 6
      },
      {
        "prop": "sourceNo",
        "label": "关联单据",
        "type": "input"
      },
      {
        "prop": "taskId",
        "label": "关联工序任务",
        "type": "number",
        "lookup": "prodTasks"
      },
      {
        "prop": "supplierId",
        "label": "供应商",
        "type": "number",
        "lookup": "suppliers"
      },
      {
        "prop": "flowDate",
        "label": "业务日期",
        "type": "date",
        "required": true
      },
      {
        "prop": "operatorId",
        "label": "经办人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "status",
        "label": "记账状态",
        "type": "select",
        "options": "ENUM:STOCK_FLOW_STATUS",
        "default": 10
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "devices",
    "path": "/devices",
    "title": "设备台账",
    "api": "/dv/devices",
    "keywordField": "device_no",
    "autoCodeField": "deviceNo",
    "codeBizType": "DEVICE",
    "description": "维护设备档案、归属、保管人、借调和状态",
    "filters": [
      { "prop": "deviceName", "label": "设备名称", "type": "input", "placeholder": "设备名称" },
      { "prop": "deviceType", "label": "设备类型", "type": "select", "options": "DICT:DEVICE_TYPE", "placeholder": "全部类型" },
      { "prop": "deptId", "label": "归属部门", "type": "select", "lookup": "depts", "filterable": true, "placeholder": "全部部门" },
      { "prop": "status", "label": "设备状态", "type": "select", "options": "ENUM:DEVICE_STATUS", "placeholder": "全部状态" }
    ],
    "rowActions": [
      { "key": "deviceDispatch", "text": "调度", "btn": "primary", "permission": "add", "resource": "/equipment?tab=device-dispatches" },
      { "key": "deviceRepair", "text": "报修", "btn": "warning", "permission": "add", "resource": "/equipment?tab=device-repairs" },
      { "key": "deviceMaintain", "text": "保养", "btn": "success", "permission": "add", "resource": "/equipment?tab=device-repairs" }
    ],
    "columns": [
      {
        "prop": "deviceNo",
        "label": "设备编号",
        "width": 130
      },
      {
        "prop": "companyName",
        "label": "所属公司",
        "width": 130
      },
      {
        "prop": "deviceName",
        "label": "设备名称",
        "width": 130
      },
      {
        "prop": "deviceType",
        "label": "设备类型",
        "width": 130,
        "type": "option",
        "options": "DICT:DEVICE_TYPE"
      },
      {
        "prop": "deptId",
        "label": "归属部门",
        "width": 130,
        "type": "lookup",
        "lookup": "depts"
      },
      {
        "prop": "keeperId",
        "label": "保管人",
        "width": 130,
        "type": "lookup",
        "lookup": "staffs"
      },
      {
        "prop": "location",
        "label": "存放位置",
        "width": 130
      },
      {
        "prop": "status",
        "label": "设备状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:DEVICE_STATUS"
      },
      {
        "prop": "borrowDate",
        "label": "借调日期",
        "width": 130,
        "when": function (row) { return Number(row.status) === 4 }
      },
      {
        "prop": "reporterName",
        "label": "报修人",
        "width": 95,
        "when": function (row) { return Number(row.status) === 7 }
      },
      {
        "prop": "dispatcherName",
        "label": "调度师傅",
        "width": 100,
        "when": function (row) { return Number(row.status) === 6 }
      },
      {
        "prop": "dispatchNo",
        "label": "调度车次",
        "width": 150,
        "when": function (row) { return Number(row.status) === 6 }
      },
      {
        "prop": "dispatchTarget",
        "label": "调度部门",
        "minWidth": 160,
        "when": function (row) { return Number(row.status) === 6 }
      }
    ],
    "fields": [
      {
        "prop": "companyId",
        "label": "所属公司",
        "type": "company",
        "required": true
      },
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "deviceNo",
        "label": "设备编号",
        "type": "input"
      },
      {
        "prop": "deviceName",
        "label": "设备名称",
        "type": "input",
        "required": true
      },
      {
        "prop": "deviceType",
        "label": "设备类型",
        "type": "select",
        "options": "DICT:DEVICE_TYPE"
      },
      {
        "prop": "brand",
        "label": "品牌",
        "type": "input"
      },
      {
        "prop": "model",
        "label": "型号",
        "type": "input"
      },
      {
        "prop": "serialNo",
        "label": "出厂编号",
        "type": "input"
      },
      {
        "prop": "factoryId",
        "label": "归属分厂",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "location",
        "label": "存放位置",
        "type": "input"
      },
      {
        "prop": "keeperId",
        "label": "保管人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "purchaseDate",
        "label": "购入日期",
        "type": "date"
      },
      {
        "prop": "price",
        "label": "设备原值",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "status",
        "label": "设备状态",
        "type": "select",
        "options": "ENUM:DEVICE_STATUS"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "device-logs",
    "path": "/device-logs",
    "title": "设备保养维修",
    "api": "/dv/device-logs",
    "keywordField": "log_no",
    "autoCodeField": "logNo",
    "codeBizType": "DEVICE_LOG",
    "description": "维护点检、保养、维修、借调和报废记录",
    "filters": [
      { "prop": "logType", "label": "记录类型", "type": "select", "options": "DICT:DEVICE_LOG_TYPE", "placeholder": "全部类型" },
      { "prop": "deviceId", "label": "设备", "type": "select", "lookup": "devices", "filterable": true, "placeholder": "全部设备" },
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:DEVICE_LOG_STATUS", "placeholder": "全部状态" },
      { "prop": "logDate", "label": "记录日期", "type": "daterange" }
    ],
    "columns": [
      {
        "prop": "logNo",
        "label": "记录单号",
        "width": 130
      },
      {
        "prop": "companyName",
        "label": "所属公司",
        "width": 130
      },
      {
        "prop": "deviceId",
        "label": "设备",
        "width": 130,
        "type": "lookup",
        "lookup": "devices"
      },
      {
        "prop": "logType",
        "label": "记录类型",
        "width": 130,
        "type": "option",
        "options": "DICT:DEVICE_LOG_TYPE"
      },
      {
        "prop": "logDate",
        "label": "记录日期",
        "width": 130
      },
      {
        "prop": "handlerId",
        "label": "处理人",
        "width": 130,
        "type": "lookup",
        "lookup": "staffs"
      },
      {
        "prop": "costAmount",
        "label": "维修/保养费用",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "nextDate",
        "label": "下次保养日期",
        "width": 130
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 130,
        "type": "option",
        "options": "ENUM:DEVICE_LOG_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "companyId",
        "label": "所属公司",
        "type": "company",
        "required": true
      },
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "deviceId",
        "label": "设备",
        "type": "number",
        "lookup": "devices",
        "required": true
      },
      {
        "prop": "logNo",
        "label": "记录单号",
        "type": "input"
      },
      {
        "prop": "logType",
        "label": "记录类型",
        "type": "select",
        "options": "DICT:DEVICE_LOG_TYPE"
      },
      {
        "prop": "logDate",
        "label": "记录日期",
        "type": "date",
        "required": true
      },
      {
        "prop": "handlerId",
        "label": "处理人",
        "type": "number",
        "lookup": "staffs"
      },
      {
        "prop": "faultDesc",
        "label": "故障描述",
        "type": "textarea"
      },
      {
        "prop": "logContent",
        "label": "处理内容",
        "type": "textarea"
      },
      {
        "prop": "costAmount",
        "label": "维修/保养费用",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "nextDate",
        "label": "下次保养日期",
        "type": "date"
      },
      {
        "prop": "status",
        "label": "状态",
        "type": "select",
        "options": "ENUM:DEVICE_LOG_STATUS"
      },
      {
        "prop": "attachCount",
        "label": "附件数量",
        "type": "number"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "finance-plans",
    "path": "/finance-plans",
    "title": "收付款计划",
    "api": "/fin/plans",
    "keywordField": "plan_no",
    "autoCodeField": "planNo",
    "codeBizType": "FIN_PLAN",
    "description": "维护订单和采购单对应的收付款计划",
    "filters": [
      { "prop": "direction", "label": "收付方向", "type": "select", "options": "DICT:PLAN_DIRECTION", "placeholder": "全部方向" },
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:FIN_PLAN_STATUS", "placeholder": "全部状态" },
      { "prop": "sourceNo", "label": "订单/来源单号", "type": "input", "placeholder": "关联订单或来源单号" },
      { "prop": "planDate", "label": "计划日期", "type": "daterange" }
    ],
    "operationWidth": 260,
    "rowActions": [
      {
        "key": "planRelations",
        "text": "关联应收/应付",
        "btn": "warning",
        "permission": "view"
      }
    ],
    "columns": [
      {
        "prop": "planNo",
        "label": "计划单号",
        "width": 145
      },
      {
        "prop": "direction",
        "label": "方向",
        "width": 90,
        "type": "option",
        "options": "DICT:PLAN_DIRECTION"
      },
      {
        "prop": "partnerName",
        "label": "往来对象",
        "width": 150
      },
      {
        "prop": "sourceNo",
        "label": "来源单号",
        "width": 145
      },
      {
        "prop": "seqNo",
        "label": "序号",
        "width": 75
      },
      {
        "prop": "planDate",
        "label": "计划日期",
        "width": 110
      },
      {
        "prop": "planAmount",
        "label": "计划金额",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "paidAmount",
        "label": "财务已收付",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 100,
        "type": "option",
        "options": "ENUM:FIN_PLAN_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "planNo",
        "label": "计划单号",
        "type": "input",
        "required": true
      },
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "direction",
        "label": "收付方向",
        "type": "select",
        "default": 1,
        "options": "DICT:PLAN_DIRECTION"
      },
      {
        "prop": "sourceType",
        "label": "来源类型",
        "type": "select",
        "default": 1,
        "options": "DICT:FIN_PLAN_SOURCE_TYPE"
      },
      {
        "prop": "sourceId",
        "label": "来源单据ID",
        "type": "number"
      },
      {
        "prop": "sourceNo",
        "label": "来源单号",
        "type": "input"
      },
      {
        "prop": "partnerType",
        "label": "往来类型",
        "type": "select",
        "default": 1,
        "options": "DICT:PARTNER_TYPE"
      },
      {
        "prop": "partnerId",
        "label": "往来对象ID",
        "type": "number"
      },
      {
        "prop": "partnerName",
        "label": "往来对象名称",
        "type": "input"
      },
      {
        "prop": "seqNo",
        "label": "节点序号",
        "type": "number",
        "default": 1
      },
      {
        "prop": "nodeType",
        "label": "节点类型",
        "type": "select",
        "default": 1,
        "options": "DICT:FIN_PLAN_NODE"
      },
      {
        "prop": "ratio",
        "label": "比例",
        "type": "number",
        "precision": 4
      },
      {
        "prop": "planDate",
        "label": "计划日期",
        "type": "date",
        "required": true
      },
      {
        "prop": "planAmount",
        "label": "计划金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  },
  {
    "key": "finance-invoices",
    "path": "/finance-invoices",
    "title": "发票管理",
    "api": "/fin/invoices",
    "keywordField": "invoice_no",
    "description": "维护销项、进项发票及订单、采购单、结算和流水关联",
    "filters": [
      { "prop": "invoiceType", "label": "发票类型", "type": "select", "options": "DICT:INVOICE_TYPE", "placeholder": "全部类型" },
      { "prop": "status", "label": "状态", "type": "select", "options": "ENUM:FIN_INVOICE_STATUS", "placeholder": "全部状态" },
      { "prop": "orderNo", "label": "订单号", "type": "input", "placeholder": "关联订单号" },
      { "prop": "partnerName", "label": "往来单位", "type": "input", "placeholder": "客户 / 供应商名称" },
      { "prop": "invoiceDate", "label": "开票日期", "type": "daterange" }
    ],
    "columns": [
      {
        "prop": "invoiceNo",
        "label": "发票号",
        "width": 150
      },
      {
        "prop": "invoiceType",
        "label": "发票类型",
        "width": 100,
        "type": "option",
        "options": "DICT:INVOICE_TYPE"
      },
      {
        "prop": "partnerName",
        "label": "往来对象",
        "width": 150
      },
      {
        "prop": "orderNo",
        "label": "订单号",
        "width": 145
      },
      {
        "prop": "poNo",
        "label": "采购单号",
        "width": 145
      },
      {
        "prop": "totalAmount",
        "label": "价税合计",
        "width": 110,
        "type": "money"
      },
      {
        "prop": "invoiceDate",
        "label": "开票日期",
        "width": 110
      },
      {
        "prop": "status",
        "label": "状态",
        "width": 100,
        "type": "option",
        "options": "ENUM:FIN_INVOICE_STATUS"
      }
    ],
    "fields": [
      {
        "prop": "invoiceNo",
        "label": "发票号",
        "type": "input",
        "required": true
      },
      {
        "prop": "deptId",
        "label": "归属部门",
        "type": "number",
        "lookup": "depts"
      },
      {
        "prop": "invoiceType",
        "label": "发票类型",
        "type": "select",
        "default": 1,
        "options": "DICT:INVOICE_TYPE"
      },
      {
        "prop": "invoiceKind",
        "label": "票种",
        "type": "select",
        "default": 1,
        "options": "DICT:INVOICE_KIND"
      },
      {
        "prop": "invoiceTitle",
        "label": "发票抬头",
        "type": "input"
      },
      {
        "prop": "taxNo",
        "label": "税号",
        "type": "input"
      },
      {
        "prop": "partnerType",
        "label": "往来类型",
        "type": "select",
        "default": 1,
        "options": "DICT:PARTNER_TYPE"
      },
      {
        "prop": "partnerId",
        "label": "往来对象ID",
        "type": "number"
      },
      {
        "prop": "partnerName",
        "label": "往来对象名称",
        "type": "input"
      },
      {
        "prop": "orderId",
        "label": "订单",
        "type": "number",
        "lookup": "orders"
      },
      {
        "prop": "orderNo",
        "label": "订单号快照",
        "type": "input"
      },
      {
        "prop": "poId",
        "label": "采购单",
        "type": "number",
        "lookup": "purchaseOrders"
      },
      {
        "prop": "poNo",
        "label": "采购单号快照",
        "type": "input"
      },
      {
        "prop": "finSettleId",
        "label": "结算单",
        "type": "number",
        "lookup": "settlements"
      },
      {
        "prop": "finFlowId",
        "label": "资金流水",
        "type": "number",
        "lookup": "financeFlows"
      },
      {
        "prop": "amount",
        "label": "不含税金额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "taxRate",
        "label": "税率",
        "type": "number",
        "precision": 4
      },
      {
        "prop": "taxAmount",
        "label": "税额",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "totalAmount",
        "label": "价税合计",
        "type": "number",
        "precision": 2
      },
      {
        "prop": "invoiceDate",
        "label": "开票日期",
        "type": "date"
      },
      {
        "prop": "status",
        "label": "状态",
        "type": "select",
        "default": 1,
        "options": "ENUM:FIN_INVOICE_STATUS"
      },
      {
        "prop": "remark",
        "label": "备注",
        "type": "textarea"
      }
    ]
  }
]
