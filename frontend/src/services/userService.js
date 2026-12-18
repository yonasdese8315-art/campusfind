import api from './api'

const userService = {
  async getMe() {
    const { data } = await api.get('/users/me')
    return data
  },

  async updateProfile(changes) {
    const { data } = await api.put('/users/me', {
      fullName: changes.fullName,
      email: changes.email,
      phone: changes.phone || null,
      userType: changes.userType,
    })
    return data
  },

  async uploadProfileImage(file) {
    const formData = new FormData()
    formData.append('file', file)
    const { data } = await api.post('/users/me/profile-image', formData)
    return data
  },

  async changePassword(payload) {
    const { data } = await api.put('/users/me/password', {
      currentPassword: payload.currentPassword,
      newPassword: payload.newPassword,
    })
    return data
  },

  async list(params = {}) {
    const query = {}
    if (params.status) query.status = params.status
    if (params.userType) query.userType = params.userType
    const { data } = await api.get('/admin/users', { params: query })
    return data
  },

  async getById(id) {
    const { data } = await api.get(`/admin/users/${encodeURIComponent(id)}`)
    return data
  },

  async updateStatus(id, accountStatus) {
    const { data } = await api.put(`/admin/users/${encodeURIComponent(id)}/status`, {
      accountStatus,
    })
    return data
  },

  async updateRoles(id, roles) {
    const { data } = await api.put(`/admin/users/${encodeURIComponent(id)}/roles`, {
      roles,
    })
    return data
  },

  async updateVerification(id, verification) {
    const { data } = await api.put(`/admin/users/${encodeURIComponent(id)}/verification`, {
      emailVerified: verification.emailVerified,
      phoneVerified: verification.phoneVerified,
    })
    return data
  },

  async getAuditLogs(params = {}) {
    const query = {}
    if (params.action) query.action = params.action
    if (params.actorUserId) query.actorUserId = params.actorUserId
    const { data } = await api.get('/admin/audit-logs', { params: query })
    return data
  },
}

export default userService
