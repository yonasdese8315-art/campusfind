import api from './api'

const claimService = {
  async create(payload) {
    if (!payload.reportPublicId) {
      throw new Error('This item is missing its public ID. Refresh the item page and try again.')
    }

    const { data: claim } = await api.post(
      `/claims/reports/${encodeURIComponent(payload.reportPublicId)}`,
      { verificationAnswer: payload.proofDescription },
    )

    let evidenceUploadFailed = false
    if (payload.proofFile && claim?.publicId) {
      const formData = new FormData()
      formData.append('file', payload.proofFile)
      try {
        await api.post(`/claims/${encodeURIComponent(claim.publicId)}/evidence`, formData)
      } catch {
        evidenceUploadFailed = true
      }
    }

    return {
      claim,
      evidenceUploadFailed,
    }
  },

  async listMine(params = {}) {
    const { data } = await api.get('/claims/me', { params })
    return data
  },

  async list(params = {}) {
    return this.listMine(params)
  },

  async listPending(params = {}) {
    const { data } = await api.get('/claims/pending', { params })
    return data
  },

  async getById(id) {
    const { data } = await api.get(`/claims/${encodeURIComponent(id)}`)
    return data
  },

  async decide(id, { decision, verificationNote = '' }) {
    const normalized = String(decision).toUpperCase()
    const { data } = await api.patch(`/claims/${encodeURIComponent(id)}/review`, {
      decision: normalized,
      reviewNote: verificationNote.trim() || null,
    })
    return data
  },

  async cancel(id) {
    const { data } = await api.patch(`/claims/${encodeURIComponent(id)}/cancel`)
    return data
  },
}

export default claimService
