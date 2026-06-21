import request from './request'

export const getBooks = (params) => request.get('/api/books', { params })
export const getBook = (isbn) => request.get(`/api/books/${isbn}`)
export const createBook = (data) => request.post('/api/books', data)
export const updateBook = (isbn, data) => request.put(`/api/books/${isbn}`, data)
export const deleteBook = (isbn) => request.delete(`/api/books/${isbn}`)
export const purchaseBook = (isbn, data) => request.post(`/api/books/${isbn}/purchase`, data)
export const disposeBook = (isbn, data) => request.post(`/api/books/${isbn}/dispose`, data)
export const disposeLostBook = (isbn, data) => request.post(`/api/books/${isbn}/dispose-lost`, data)

export const getPublishers = (params) => request.get('/api/publishers', { params })
export const createPublisher = (data) => request.post('/api/publishers', data)
export const updatePublisher = (id, data) => request.put(`/api/publishers/${id}`, data)
export const deletePublisher = (id) => request.delete(`/api/publishers/${id}`)
export const getPublisherContactByBook = (isbn) => request.get(`/api/publishers/book/${isbn}/contact`)

export const getCategories = (params) => request.get('/api/categories', { params })
export const createCategory = (data) => request.post('/api/categories', data)
export const updateCategory = (id, data) => request.put(`/api/categories/${id}`, data)
export const deleteCategory = (id) => request.delete(`/api/categories/${id}`)

export const getLocations = (params) => request.get('/api/locations', { params })
export const createLocation = (data) => request.post('/api/locations', data)
export const updateLocation = (id, data) => request.put(`/api/locations/${id}`, data)
export const deleteLocation = (id) => request.delete(`/api/locations/${id}`)
