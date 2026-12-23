import { beforeEach, describe, expect, it, vi } from 'vitest'

const api = vi.hoisted(() => ({ get: vi.fn(), post: vi.fn() }))
vi.mock('./api', () => ({ default: api }))

import conversationService from './conversationService'

describe('conversationService', () => {
  beforeEach(() => {
    api.get.mockReset()
    api.post.mockReset()
  })

  it('loads only the signed-in member conversation list', async () => {
    const saved = [{ publicId: 'thread-1', messages: [] }]
    api.get.mockResolvedValue({ data: saved })

    await expect(conversationService.list()).resolves.toEqual(saved)
    expect(api.get).toHaveBeenCalledWith('/conversations')
  })

  it('creates a claim conversation with a public claim ID and its first message', async () => {
    const created = { publicId: 'thread-1', members: [], messages: [] }
    api.post.mockResolvedValue({ data: created })

    await expect(conversationService.create({ claimId: 'claim-public-id', message: 'Please help' }))
      .resolves.toEqual(created)
    expect(api.post).toHaveBeenCalledWith('/conversations', {
      claimId: 'claim-public-id',
      message: 'Please help',
    })
  })

  it('creates a found-report conversation with a public report ID', async () => {
    const created = { publicId: 'thread-2', members: [], messages: [] }
    api.post.mockResolvedValue({ data: created })

    await expect(conversationService.create({ itemReportId: 'report-public-id', message: 'Hello' }))
      .resolves.toEqual(created)
    expect(api.post).toHaveBeenCalledWith('/conversations', {
      itemReportId: 'report-public-id',
      message: 'Hello',
    })
  })

  it('loads full history and appends replies to the selected thread', async () => {
    const thread = { publicId: 'thread-1', messages: [{ body: 'Reply' }] }
    api.get.mockResolvedValue({ data: thread })
    api.post.mockResolvedValue({ data: thread })

    await expect(conversationService.get('thread-1')).resolves.toEqual(thread)
    await expect(conversationService.send('thread-1', 'Reply')).resolves.toEqual(thread)
    expect(api.get).toHaveBeenCalledWith('/conversations/thread-1')
    expect(api.post).toHaveBeenCalledWith('/conversations/thread-1/messages', { body: 'Reply' })
  })
})
