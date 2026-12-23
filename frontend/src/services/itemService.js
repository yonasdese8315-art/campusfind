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

  async listPublicPage(params = {}) {
    const { data } = await api.get('/public/items/page', { params: cleanParams(params) })
    return data
  },

  async listMine(params = {}) {
    const { data } = await api.get(`${resource}/my`, { params: cleanParams(params) })
    return data
  },

  async getPublicById(publicId) {
    const { data } = await api.get(`/public/items/${encodeURIComponent(publicId)}`)
    return data
  },

  async listFoundReportsPendingReview() {
    const { data } = await api.get('/officer/items/pending-review')
    return data
  },

  async listFoundReportsAwaitingReceipt() {
    const { data } = await api.get('/officer/items/awaiting-receipt')
    return data
  },

  async reviewFoundReport(publicId, decision, reason = '') {
    const { data } = await api.patch(`/officer/items/${encodeURIComponent(publicId)}/review`, {
      decision,
      reason: reason.trim() || null,
    })
    return data
  },

  async getById(id) {
    const { data } = await api.get(`${resource}/${encodeURIComponent(id)}`)
    return data
  },

  async getReportImages(reportId) {
    const { data } = await api.get(`${resource}/${encodeURIComponent(reportId)}/images`)
    return data
  },

  async getReportImageContent(reportId, imageId) {
    const { data } = await api.get(
      `${resource}/${encodeURIComponent(reportId)}/images/${encodeURIComponent(imageId)}/content`,
      { responseType: 'blob', headers: { Accept: 'image/*' } },
    )
    return data
  },

  async getFirstReportImageBlob(reportId) {
    const images = await itemService.getReportImages(reportId)
    const firstImage = Array.isArray(images) ? images[0] : null
    return firstImage ? itemService.getReportImageContent(reportId, firstImage.imageId) : null
  },

  async create(payload) {
    const body = {
      itemName: payload.itemName,
      description: payload.description,
      verificationDetails: payload.verificationDetails || null,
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
      verificationDetails: payload.verificationDetails ?? null,
      categoryId: payload.categoryId ? Number(payload.categoryId) : null,
      locationId: payload.locationId ? Number(payload.locationId) : null,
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

  async getAdminCategories() {
    const { data } = await api.get('/admin/categories')
    return data
  },

  async updateCategoryStatus(categoryId, active) {
    const { data } = await api.patch(`/admin/categories/${encodeURIComponent(categoryId)}/status`, { active })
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

  async getAdminLocations() {
    const { data } = await api.get('/admin/locations')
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

  async updateLocation(locationId, payload) {
    const { data } = await api.put(`/admin/locations/${encodeURIComponent(locationId)}`, {
      campusName: payload.campusName || null,
      locationCategory: payload.locationCategory || 'OTHER',
      buildingName: payload.buildingName,
      roomNumber: payload.roomNumber || null,
      description: payload.description || null,
      latitude: payload.latitude,
      longitude: payload.longitude,
      coordinatesVerified: payload.coordinatesVerified,
      coordinateSource: payload.coordinateSource,
      active: payload.active,
    })
    return data
  },

  async updateLocationStatus(locationId, active) {
    const { data } = await api.patch(`/admin/locations/${encodeURIComponent(locationId)}/status`, { active })
    return data
  },

  async getMatches(reportId) {
    const params = reportId ? { reportId } : {}
    const { data } = await api.get('/matches', { params })
    return data
  },
}

export default itemService
