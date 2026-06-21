import request from './request'

export const getInventoryStats = () => request.get('/api/statistics/inventory')
export const getBorrowDetails = (params) => request.get('/api/statistics/borrows', { params })
export const getOverdueStats = () => request.get('/api/statistics/overdue')
export const getCategoryStats = (params) => request.get('/api/statistics/category', { params })
export const getReaderStats = (params) => request.get('/api/statistics/reader', { params })
export const getDepartmentStats = (params) => request.get('/api/statistics/department', { params })

// 后端 Excel 导出（Base64 格式，用于替代前端 xlsx 导出，保证与后端统计口径一致）
export const exportCategoryExcel = (params) => request.get('/api/statistics/category/export', { params })
export const exportReaderExcel = (params) => request.get('/api/statistics/reader/export', { params })
export const exportDepartmentExcel = (params) => request.get('/api/statistics/department/export', { params })
