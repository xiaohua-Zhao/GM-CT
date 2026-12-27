import http from './http'

// 二维码分页列表（带工序进度摘要与预警）
export const getQrCodePage = params => http.get('/pl/qr-codes/page', { params })
// 可生成二维码的订单与款式选项
export const getQrCodeOptions = () => http.get('/pl/qr-codes/options')
// 生成二维码弹框：生产订单分页查询（订单编码模糊、状态、客户、日期）
export const getQrEligibleOrders = params => http.get('/pl/qr-codes/eligible-orders', { params })
// 生成二维码（一订单一款式唯一）
export const generateQrCode = data => http.post('/pl/qr-codes/generate', data)
// 二维码详情与工序进度
export const getQrCodeDetail = id => http.get(`/pl/qr-codes/${id}`)
// 扫码页按二维码编号读取
export const getQrCodeByNo = qrNo => http.get(`/pl/qr-codes/by-no/${encodeURIComponent(qrNo)}`)
// 扫码确认报工（固定扣一包）
export const scanQrCode = data => http.post('/pl/qr-codes/scan', data)
// 组长撤销扫码记录
export const revokeQrScan = data => http.post('/pl/qr-codes/revoke', data)
// 作废二维码
export const voidQrCode = id => http.post(`/pl/qr-codes/${id}/void`)
// 标签打印数据
export const getQrCodeLabels = ids => http.get('/pl/qr-codes/labels', { params: { ids: Array.isArray(ids) ? ids.join(',') : ids } })