import http from './http'

export const getReceiptPage = params => http.get('/pu/receipts/page', { params })
export const getReceipt = id => http.get('/pu/receipts/' + id)
export const getReceiptsByPo = poId => http.get('/pu/receipts/by-po/' + poId)
export const createReceipt = data => http.post('/pu/receipts', data)
export const confirmReceipt = id => http.post('/pu/receipts/' + id + '/confirm')