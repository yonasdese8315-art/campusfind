import api from './api'

const claimService = {
  async create(payload) {
    const reportPublicId = payload.reportPublicId || payload.reportId
    const { data: claim } = await api.post(`/claims/reports/${encodeURIComponent(reportPublicId)}`, {
      verificationAnswer: payload.verificationAnswer || payload.proofDescription,
    })
    if (payload.proofFile && claim?.publicId) {
      const formData = new FormData()
      formData.append('file', payload.proofFile)
      try {
        await api.post(`/claims/${encodeURIComponent(claim.publicId)}/evidence`, formData)
      } catch (error) {
        return { ...claim, evidenceUploadError: error.message }
      }
    }
    return claim
  },

  async listMine(params = {}) {
    const { data } = await api.get('/claims/me', { params })
    return data
  },

  async listPending(params = {}) {
    const { data } = await api.get('/claims/pending', { params })
    return data
  },

  async listAssigned() {
    const { data } = await api.get('/claims/assigned')
    return data
  },

  async listApprovedAwaitingCollection() {
    const { data } = await api.get('/claims/approved-awaiting-collection')
    return data
  },

  async listAllForAdmin() {
    const { data } = await api.get('/admin/claims')
    return data
  },

  async reassign(publicId, officerPublicId, reason) {
    const { data } = await api.put(`/admin/claims/${encodeURIComponent(publicId)}/assignment`, {
      officerPublicId,
      reason: reason.trim(),
    })
    return data
  },

  async respondToAdditionalInformation(publicId, message) {
    const { data } = await api.post(`/claims/${encodeURIComponent(publicId)}/additional-information`, { message })
    return data
  },

  async getById(id) {
    const { data } = await api.get(`/claims/${encodeURIComponent(id)}`)
    return data
  },

  async listEvidence(claimPublicId) {
    const { data } = await api.get(`/claims/${encodeURIComponent(claimPublicId)}/evidence`)
    return data
  },

  async downloadEvidence(claimPublicId, evidenceId) {
    const response = await api.get(
      `/claims/${encodeURIComponent(claimPublicId)}/evidence/${encodeURIComponent(evidenceId)}/download`,
      { responseType: 'blob' },
    )
    return {
      blob: response.data,
      contentDisposition: response.headers?.['content-disposition'] || '',
    }
  },

  async decide(id, { decision, verificationNote = '' }) {
    const normalized = String(decision).toUpperCase()
    const { data } = await api.patch(`/claims/${encodeURIComponent(id)}/review`, {
      decision: normalized,
      reviewNote: verificationNote.trim() || null,
    })
    return data
  },

  async takeResponsibility(publicId) {
    const { data } = await api.post(`/claims/${encodeURIComponent(publicId)}/take-responsibility`)
    return data
  },

  async startReview(publicId) {
    const { data } = await api.patch(`/claims/${encodeURIComponent(publicId)}/start-review`)
    return data
  },

  async requestAdditionalInformation(publicId, reviewNote) {
    const { data } = await api.patch(`/claims/${encodeURIComponent(publicId)}/review`, {
      decision: 'ADDITIONAL_INFORMATION_REQUIRED',
      reviewNote: reviewNote.trim(),
    })
    return data
  },
}

export default claimService
