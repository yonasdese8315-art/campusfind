import api from './api'

const handoverService = {
  async create(payload) {
    const { data } = await api.post('/officer/handovers', {
      claimId: Number(payload.claimId),
      locationId: payload.locationId ? Number(payload.locationId) : null,
      handoverDate: payload.handoverDate || null,
      handoverNote: payload.handoverNote?.trim() || null,
    })
    return data
  },

  async getById(id) {
    const { data } = await api.get(`/handovers/${encodeURIComponent(id)}`)
    return data
  },

  async list(params = {}) {
    const { data } = await api.get('/officer/handovers', { params })
    return data
  },
}

export default handoverService
