import http from './http'

export const getQcPage = params => http.get('/qc/records/page', { params })
export const getQcDetail = id => http.get('/qc/records/' + id)
export const getEligibleQcTasks = () => http.get('/qc/tasks/eligible')
export const getQcDefects = () => http.get('/qc/defects')
export const createQcInspection = data => http.post('/qc/records', data)
export const processRepair = (id, data) => http.post('/qc/repairs/' + id + '/process', data)
