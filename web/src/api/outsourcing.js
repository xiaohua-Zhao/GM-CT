import http from './http'

const OUT = '/oc/out-orders'
const IN = '/oc/in-orders'

// 委外加工
export const listOutOrders = params => http.get(OUT + '/list', { params })
export const createOutOrder = data => http.post(OUT, data)
export const getOutOrderDetail = id => http.get(OUT + '/' + id)
export const receiveOutOrder = (id, data) => http.post(OUT + '/' + id + '/receive', data)
export const outWarehouseAction = (id, data) => http.post(OUT + '/' + id + '/warehouse', data)
export const listStyleProcesses = styleId => http.get('/sys/style-processes/byStyle/' + styleId)

// 受托加工
export const listInOrders = params => http.get(IN + '/list', { params })
export const createInOrder = data => http.post(IN, data)
export const getInOrderDetail = id => http.get(IN + '/' + id)
export const deliverInOrder = (id, data) => http.post(IN + '/' + id + '/deliver', data)
export const inWarehouseAction = (id, data) => http.post(IN + '/' + id + '/warehouse', data)