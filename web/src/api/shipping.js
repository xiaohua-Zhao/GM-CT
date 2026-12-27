import http from './http'

export const getDeliveryPage = params => http.get('/sh/deliveries/page', { params })
// 发货单选订单后读取订单明细（权限跟随成品发货页面）。
export const getDeliveryOrderDetail = orderId => http.get('/sh/deliveries/order-items/' + orderId)
export const getDelivery = id => http.get('/sh/deliveries/' + id)
export const createDelivery = data => http.post('/sh/deliveries', data)
export const confirmDelivery = id => http.post('/sh/deliveries/' + id + '/confirm')
export const signDelivery = id => http.post('/sh/deliveries/' + id + '/sign')
