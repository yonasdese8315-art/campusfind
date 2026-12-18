import api from './api'

const notificationService = {
  async list(params = {}) {
    const { data } = await api.get('/notifications', { params })
    return data
  },

  async markAsRead(id) {
    const { data } = await api.put(`/notifications/${encodeURIComponent(id)}/read`)
    return data
  },
}

export default notificationService
