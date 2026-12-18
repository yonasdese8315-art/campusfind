import api from './api'

const notificationService = {
  async list(params = {}) {
    const { data } = await api.get('/notifications', { params })
    return data
  },

  async markAsRead(id) {
    const { data } = await api.patch(`/notifications/${encodeURIComponent(id)}/read`)
    return data
  },

  async unreadCount() {
    const { data } = await api.get('/notifications/unread-count')
    return Number(data) || 0
  },

  async markAllAsRead() {
    const { data } = await api.patch('/notifications/read-all')
    return Number(data) || 0
  },
}

export default notificationService
