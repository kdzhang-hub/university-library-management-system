import request from './request'

export const initializeCsrf = () => request.get('/api/auth/csrf', { silentAuth: true })
export const login = (data) => request.post('/api/auth/login', data)
export const logout = () => request.post('/api/auth/logout')
export const getSession = () => request.get('/api/auth/me', { silentAuth: true })
export const changePassword = (data) => request.put('/api/auth/password', data)
