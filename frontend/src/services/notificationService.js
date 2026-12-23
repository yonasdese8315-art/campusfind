import api from './api'

const notificationService = {
  async list(params = {}) {
    const { data } = await api.get('/notifications', { params })
    return data
  },

  async unreadCount() {
    const { data } = await api.get('/notifications/unread-count')
    const count = data?.unreadCount ?? data?.count ?? data
    return Number(count) || 0
  },

  async markAsRead(id) {
    const { data } = await api.patch(`/notifications/${encodeURIComponent(id)}/read`)
    return data
  },

  async markAllAsRead() {
    const { data } = await api.patch('/notifications/read-all')
    return data
  },
}

export default notificationService
