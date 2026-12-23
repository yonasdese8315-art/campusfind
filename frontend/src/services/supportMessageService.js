import api from './api'

const supportMessageService = {
  async submit(message) {
    const response = await api.post('/support-messages', message, { skipAuth: true })
    return { message: response.apiMessage }
  },

  async listInbox() {
    const response = await api.get('/support-messages')
    return response.data
  },

  async updateStatus(publicId, status) {
    const response = await api.patch(`/support-messages/${publicId}/status`, { status })
    return response.data
  },
}

export default supportMessageService
