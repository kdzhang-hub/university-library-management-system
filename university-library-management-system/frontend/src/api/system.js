import request from './request'

export const getLogs = (params) => request.get('/api/logs', { params })
export const getConfigs = () => request.get('/api/configs')
export const updateConfig = (configKey, data) => request.put(`/api/configs/${configKey}`, data)

export const getRoles = (params) => request.get('/api/roles', { params })
export const createRole = (data) => request.post('/api/roles', data)
export const updateRole = (id, data) => request.put(`/api/roles/${id}`, data)
export const deleteRole = (id) => request.delete(`/api/roles/${id}`)

export const getUsers = (params) => request.get('/api/users', { params })
export const createUser = (data) => request.post('/api/users', data)
export const updateUser = (id, data) => request.put(`/api/users/${id}`, data)
export const disableUser = (id) => request.post(`/api/users/${id}/disable`)
export const resetPassword = (id) => request.post(`/api/users/${id}/reset-password`)
