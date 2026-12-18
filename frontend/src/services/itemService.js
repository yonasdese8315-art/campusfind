import api from './api'

const resource = '/items'

function cleanParams(params = {}) {
  const query = {}
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      query[key] = value
    }
  })
  return query
}

const itemService = {
  async list(params = {}) {
    const { data } = await api.get(resource, { params: cleanParams(params) })
    return data
  },

  async search(params = {}) {
    const query = cleanParams(params)
    try {
      const { data } = await api.get(`${resource}/search`, { params: query })
      return data
    } catch (error) {
      if (error.status === 404) {
        const { data } = await api.get(resource, { params: query })
        return data
      }
      throw error
    }
  },

  async getById(id) {
    const { data } = await api.get(`${resource}/${encodeURIComponent(id)}`)
    return data
  },

  async create(payload) {
    const body = {
      itemName: payload.itemName,
      description: payload.description,
      categoryId: payload.categoryId ? Number(payload.categoryId) : null,
      locationId: payload.locationId ? Number(payload.locationId) : null,
      reportType: String(payload.reportType || 'LOST').toUpperCase(),
      incidentDate: payload.incidentDate,
    }
    const { data } = await api.post(resource, body)
    const createdId = data?.reportId ?? data?.id
    if (payload.image && createdId) {
      await itemService.uploadImage(createdId, payload.image)
    }
    return data
  },

  async update(id, payload) {
    const body = {
      itemName: payload.itemName,
      description: payload.description,
      categoryId: payload.categoryId ? Number(payload.categoryId) : null,
      locationId: payload.locationId ? Number(payload.locationId) : null,
      reportType: String(payload.reportType || 'LOST').toUpperCase(),
      status: payload.status || undefined,
      incidentDate: payload.incidentDate,
    }
    const { data } = await api.put(`${resource}/${encodeURIComponent(id)}`, body)
    if (payload.image) {
      await itemService.uploadImage(id, payload.image)
    }
    return data
  },

  async remove(id) {
    const { data } = await api.delete(`${resource}/${encodeURIComponent(id)}`)
    return data
  },

  async uploadImage(id, file) {
    const formData = new FormData()
    formData.append('file', file)
    const { data } = await api.post(`${resource}/${encodeURIComponent(id)}/images`, formData)
    return data
  },

  async getCategories() {
    const { data } = await api.get('/categories')
    return data
  },

  async createCategory(payload) {
    const { data } = await api.post('/admin/categories', {
      categoryName: payload.categoryName,
      description: payload.description || null,
    })
    return data
  },

  async getLocations() {
    const { data } = await api.get('/locations')
    return data
  },

  async createLocation(payload) {
    const { data } = await api.post('/admin/locations', {
      buildingName: payload.buildingName,
      roomNumber: payload.roomNumber || null,
      description: payload.description || null,
    })
    return data
  },

  async getMatches(reportId) {
    const params = reportId ? { reportId } : {}
    const { data } = await api.get('/matches', { params })
    return data
  },
}

export default itemService
