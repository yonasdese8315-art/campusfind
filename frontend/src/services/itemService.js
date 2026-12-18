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

  async listPublic(params = {}) {
    const { data } = await api.get('/public/items', { params: cleanParams(params) })
    return data
  },

  async search(params = {}) {
    const query = cleanParams({ ...params, keyword: params.keyword ?? params.search })
    delete query.search
    const { data } = await api.get(resource, { params: query })
    return data
  },

  async getById(id) {
    const idValue = String(id)
    if (/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(idValue)) {
      return itemService.getByPublicId(idValue)
    }
    const { data } = await api.get(`${resource}/${encodeURIComponent(id)}`)
    return data
  },

  async getByPublicId(publicId) {
    const { data } = await api.get(`/public/items/${encodeURIComponent(publicId)}`)
    return data
  },

  async listMine() {
    const { data } = await api.get(`${resource}/my`)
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

  async getLocationConfig() {
    const { data } = await api.get('/locations/config')
    return data
  },

  async createLocation(payload) {
    const { data } = await api.post('/admin/locations', {
      campusName: payload.campusName || null,
      locationCategory: payload.locationCategory || 'OTHER',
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
