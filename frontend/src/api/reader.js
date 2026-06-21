import request from './request'

export const getReaderTypes = (params) => request.get('/api/reader-types', { params })
export const createReaderType = (data) => request.post('/api/reader-types', data)
export const updateReaderType = (id, data) => request.put(`/api/reader-types/${id}`, data)
export const deleteReaderType = (id) => request.delete(`/api/reader-types/${id}`)

export const getReaders = (params) => request.get('/api/readers', { params })
export const createReader = (data) => request.post('/api/readers', data)
export const updateReader = (readerId, data) => request.put(`/api/readers/${readerId}`, data)
export const markReaderLoss = (readerId) => request.post(`/api/readers/${readerId}/loss`)
export const unlockReader = (readerId) => request.post(`/api/readers/${readerId}/unlock`)
export const cancelReader = (readerId) => request.post(`/api/readers/${readerId}/cancel`)
export const updateMyPhone = (data) => request.put('/api/readers/me/phone', data)
