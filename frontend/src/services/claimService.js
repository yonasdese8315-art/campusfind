import api from './api'

const claimService = {
  async create(payload) {
    if (payload.proofFile) {
      const formData = new FormData()
      formData.append('reportId', String(payload.reportId))
      formData.append('proofDescription', payload.proofDescription)
      formData.append('proofFile', payload.proofFile)
      const { data } = await api.post('/claims', formData)
      return data
    }

    const { data } = await api.post('/claims', {
      reportId: Number(payload.reportId),
      proofDescription: payload.proofDescription,
    })
    return data
  },

  async listMine(params = {}) {
    const { data } = await api.get('/claims/my', { params })
    return data
  },

  async listPending(params = {}) {
    const { data } = await api.get('/officer/claims/pending', { params })
    return data
  },

  async getById(id) {
    const { data } = await api.get(`/claims/${encodeURIComponent(id)}`)
    return data
  },

  async decide(id, { decision, verificationNote = '' }) {
    const normalized = String(decision).toUpperCase()
    const { data } = await api.put(`/officer/claims/${encodeURIComponent(id)}/decision`, {
      claimStatus: normalized,
      decision: normalized,
      verificationNote: verificationNote.trim() || null,
    })
    return data
  },
}

export default claimService
