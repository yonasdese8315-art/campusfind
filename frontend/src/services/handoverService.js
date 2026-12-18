import api from './api'

const handoverService = {
  async create(payload) {
    const { data } = await api.post('/handovers', {
      reportPublicId: payload.reportPublicId,
      claimPublicId: payload.claimPublicId || null,
      officeId: Number(payload.officeId),
      handoverType: payload.handoverType || 'RELEASED',
      giverName: payload.giverName.trim(),
      recipientName: payload.recipientName.trim(),
      identityVerified: Boolean(payload.identityVerified),
      notes: payload.notes?.trim() || null,
    })
    return data
  },

  async list() {
    const { data } = await api.get('/handovers/me')
    return data
  },
}

export default handoverService
