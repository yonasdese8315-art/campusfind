import { beforeEach, describe, expect, it, vi } from 'vitest'

const api = vi.hoisted(() => ({ get: vi.fn(), post: vi.fn(), patch: vi.fn() }))

vi.mock('./api', () => ({ default: api }))

import claimService from './claimService'

describe('claimService evidence requests', () => {
  beforeEach(() => {
    api.get.mockReset()
    api.post.mockReset()
    api.patch.mockReset()
  })

  it('submits a claim using the report public UUID and verification answer', async () => {
    const claim = { publicId: 'claim-uuid', status: 'PENDING' }
    api.post.mockResolvedValue({ data: claim })

    await expect(claimService.create({
      reportPublicId: 'report-uuid',
      verificationAnswer: 'Unique scratch beside the camera',
    })).resolves.toEqual(claim)

    expect(api.post).toHaveBeenCalledWith('/claims/reports/report-uuid', {
      verificationAnswer: 'Unique scratch beside the camera',
    })
  })

  it('loads only the authenticated user’s claims from the current contract', async () => {
    api.get.mockResolvedValue({ data: [] })
    await expect(claimService.listMine()).resolves.toEqual([])
    expect(api.get).toHaveBeenCalledWith('/claims/me', { params: {} })
  })

  it('lists evidence for a claim through its protected API route', async () => {
    const evidence = [{ evidenceId: 14, fileName: 'proof.png' }]
    api.get.mockResolvedValue({ data: evidence })

    await expect(claimService.listEvidence('claim-id')).resolves.toEqual(evidence)
    expect(api.get).toHaveBeenCalledWith('/claims/claim-id/evidence')
  })

  it('downloads evidence as a blob and preserves the server filename header', async () => {
    const blob = new Blob(['evidence'])
    api.get.mockResolvedValue({
      data: blob,
      headers: { 'content-disposition': 'attachment; filename="proof.png"' },
    })

    const result = await claimService.downloadEvidence('claim-id', 14)

    expect(api.get).toHaveBeenCalledWith('/claims/claim-id/evidence/14/download', {
      responseType: 'blob',
    })
    expect(result).toEqual({
      blob,
      contentDisposition: 'attachment; filename="proof.png"',
    })
  })
})
