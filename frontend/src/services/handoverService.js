import api from './api'

const handoverService = {
  async create(payload) {
    const { data } = await api.post('/handovers', {
      reportPublicId: payload.reportPublicId,
      claimPublicId: payload.claimPublicId || null,
      officeId: Number(payload.officeId),
      handoverType: payload.handoverType,
      giverName: payload.giverName,
      recipientName: payload.recipientName,
      identityVerified: Boolean(payload.identityVerified),
      notes: payload.notes?.trim() || null,
    })
    return data
  },

  async listMine() {
    const { data } = await api.get('/handovers/me')
    return data
  },

  async listAll() {
    const { data } = await api.get('/handovers')
    return data
  },
}

export default handoverService
