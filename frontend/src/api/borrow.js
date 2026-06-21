import request from './request'

export const getBorrows = (params) => request.get('/api/borrows', { params })
export const borrowBook = (data) => request.post('/api/borrows', data)
export const returnBook = (borrowId, data = {}) => request.post(`/api/borrows/${borrowId}/return`, data)
export const renewBook = (borrowId) => request.post(`/api/borrows/${borrowId}/renew`)
