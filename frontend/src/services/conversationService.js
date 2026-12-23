import api from './api'

export default {
  async list() {
    const response = await api.get('/conversations')
    return response.data
  },

  async get(publicId) {
    const response = await api.get(`/conversations/${publicId}`)
    return response.data
  },

  async create({ claimId, itemReportId, message }) {
    const request = { message }
    if (claimId) request.claimId = claimId
    if (itemReportId) request.itemReportId = itemReportId
    const response = await api.post('/conversations', request)
    return response.data
  },

  async send(publicId, body) {
    const response = await api.post(`/conversations/${publicId}/messages`, { body })
    return response.data
  },
}
