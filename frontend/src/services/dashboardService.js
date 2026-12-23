import api from './api'

const dashboardService = {
  async admin() {
    const { data } = await api.get('/dashboard/admin')
    return data
  },
  async officer() {
    const { data } = await api.get('/dashboard/officer')
    return data
  },
  async mine() {
    const { data } = await api.get('/dashboard/me')
    return data
  },
  async history() {
    const { data } = await api.get('/users/me/history')
    return data
  },
}

export default dashboardService
