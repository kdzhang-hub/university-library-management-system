import request from './request'

export const getFines = (params) => request.get('/api/fines', { params })
export const getUnpaidFines = (params) => request.get('/api/fines/unpaid', { params })
export const payFine = (fineId, data) => request.post(`/api/fines/${fineId}/pay`, data)
