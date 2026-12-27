import http from './http'

// 获取指定采购订单详情。
export const getPurchaseOrder = id => http.get('/pu/orders/' + id)
// 查询采购单真实付款进度（财务应付与实付流水，只读）。
export const getPurchaseFinanceProgress = id => http.get('/pu/orders/' + id + '/finance-progress')
// 查询采购可关联订单：评审可做且状态在生产中之前。
export const getEligiblePurchaseOrders = params => http.get('/pu/orders/eligible-orders', { params })
// 采购详情回显已关联订单（权限跟随采购页面）。
export const getPurchaseRelatedOrder = orderId => http.get('/pu/orders/related-order/' + orderId)
// 查询启用供应商，支持名称和编码模糊过滤。
export const getEnabledSuppliers = params => http.get('/sys/suppliers/enabled', { params })
// 查询单个供应商，用于回显历史已停用供应商。
export const getSupplier = id => http.get('/sys/suppliers/' + id)
// 更新指定采购订单基础信息。
export const updatePurchaseOrder = (id, data) => http.put('/pu/orders/' + id, data)
// 查询指定采购订单的全部明细。
export const getPurchaseItems = poId => http.get('/pu/order-items/by-po/' + poId)
// 新增采购明细。
export const createPurchaseItem = data => http.post('/pu/order-items', data)
// 修改指定采购明细。
export const updatePurchaseItem = (id, data) => http.put('/pu/order-items/' + id, data)
// 删除指定采购明细。
export const deletePurchaseItem = id => http.delete('/pu/order-items/' + id)
// 查询指定采购订单的付款计划。
export const getPurchasePlans = poId => http.get('/fin/plans/by-purchase/' + poId)
// 新增采购付款计划。
export const createPurchasePlan = data => http.post('/fin/plans', data)
// 修改采购付款计划。
export const updatePurchasePlan = (id, data) => http.put('/fin/plans/' + id, data)
// 删除采购付款计划。
export const deletePurchasePlan = id => http.delete('/fin/plans/' + id)
// 查询指定采购订单关联的发票。
export const getPurchaseInvoices = poId => http.get('/fin/invoices/by-purchase/' + poId)
// 评审流程 A：提交评审并指定评审人。
export const submitPurchaseReview = (id, reviewerId) => http.post('/pu/orders/' + id + '/submit-review', { reviewerId })
// 评审流程 B：本人直接评审通过。
export const selfApprovePurchase = id => http.post('/pu/orders/' + id + '/self-approve')
// 评审人评审：result 1 通过 / 2 不通过（不通过必填原因）。
export const reviewPurchaseOrder = (id, data) => http.post('/pu/orders/' + id + '/review', data)
// 撤回已提交的评审。
export const withdrawPurchaseReview = id => http.post('/pu/orders/' + id + '/withdraw-review')
// 关闭采购单（仅评审阶段且无到货记录）。
export const closePurchaseOrder = id => http.post('/pu/orders/' + id + '/close')
// 确认到货完成（部分到货且无待入库确认到货单时）。
export const finishPurchaseArrival = id => http.post('/pu/orders/' + id + '/arrive-finish')
// 按采购单查询到货记录。
export const getPurchaseReceiptsByPo = poId => http.get('/pu/receipts/by-po/' + poId)
// 到货登记：生成到货记录 + 待确认入库单。
export const createPurchaseArrival = data => http.post('/pu/receipts', data)
// 确认入库。
export const confirmPurchaseReceipt = id => http.post('/pu/receipts/' + id + '/confirm')
