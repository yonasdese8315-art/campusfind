import { beforeEach, describe, expect, it, vi } from 'vitest'

const api = vi.hoisted(() => ({ get: vi.fn(), post: vi.fn(), put: vi.fn() }))

vi.mock('./api', () => ({ default: api }))

import itemService from './itemService'

describe('itemService public catalog requests', () => {
  beforeEach(() => {
    api.get.mockReset()
    api.post.mockReset()
    api.put.mockReset()
  })

  it('requests a server-filtered public page and drops empty filters', async () => {
    const page = { content: [], totalElements: 0, totalPages: 0 }
    api.get.mockResolvedValue({ data: page })

    const result = await itemService.listPublicPage({
      reportType: 'FOUND',
      keyword: '  key  ',
      categoryId: '',
      page: 2,
      size: 12,
      order: 'oldest',
    })

    expect(api.get).toHaveBeenCalledWith('/public/items/page', {
      params: { reportType: 'FOUND', keyword: '  key  ', page: 2, size: 12, order: 'oldest' },
    })
    expect(result).toEqual(page)
  })

  it('loads public item details using the public UUID endpoint', async () => {
    const item = { publicId: 'report-uuid', itemName: 'Blue wallet' }
    api.get.mockResolvedValue({ data: item })

    await expect(itemService.getPublicById('report-uuid')).resolves.toEqual(item)
    expect(api.get).toHaveBeenCalledWith('/public/items/report-uuid')
  })

  it('loads the signed-in user’s own reports from the ownership-scoped endpoint', async () => {
    api.get.mockResolvedValue({ data: [] })
    await expect(itemService.listMine()).resolves.toEqual([])
    expect(api.get).toHaveBeenCalledWith('/items/my', { params: {} })
  })

  it('loads report image bytes through the authenticated owner endpoint', async () => {
    const image = { imageId: 21 }
    const blob = new Blob(['image'])
    api.get
      .mockResolvedValueOnce({ data: [image] })
      .mockResolvedValueOnce({ data: blob })

    await expect(itemService.getFirstReportImageBlob(10)).resolves.toBe(blob)
    expect(api.get).toHaveBeenNthCalledWith(1, '/items/10/images')
    expect(api.get).toHaveBeenNthCalledWith(2, '/items/10/images/21/content', {
      responseType: 'blob',
      headers: { Accept: 'image/*' },
    })
  })

  it('submits optional private verification details with a new report', async () => {
    api.post.mockResolvedValue({ data: { reportId: 10 } })
    const payload = {
      itemName: 'Blue wallet',
      description: 'Wallet found near the library',
      verificationDetails: 'Small initials inside the card slot',
      categoryId: 2,
      reportType: 'FOUND',
      incidentDate: '2026-12-17',
    }

    await itemService.create(payload)

    expect(api.post).toHaveBeenCalledWith('/items', {
      itemName: payload.itemName,
      description: payload.description,
      verificationDetails: payload.verificationDetails,
      categoryId: 2,
      locationId: null,
      reportType: 'FOUND',
      incidentDate: payload.incidentDate,
    })
  })
})
