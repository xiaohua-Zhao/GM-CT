import http from './http'

export const getDeliveryPage = params => http.get('/sh/deliveries/page', { params })
export const getDelivery = id => http.get('/sh/deliveries/' + id)
export const createDelivery = data => http.post('/sh/deliveries', data)
export const confirmDelivery = id => http.post('/sh/deliveries/' + id + '/confirm')
export const signDelivery = id => http.post('/sh/deliveries/' + id + '/sign')
