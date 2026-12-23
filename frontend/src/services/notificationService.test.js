import { beforeEach, describe, expect, it, vi } from 'vitest'

const api = vi.hoisted(() => ({ get: vi.fn(), patch: vi.fn() }))

vi.mock('./api', () => ({ default: api }))

import notificationService from './notificationService'

describe('notificationService', () => {
  beforeEach(() => {
    api.get.mockReset()
    api.patch.mockReset()
  })

  it('loads the unread count used by the header badge', async () => {
    api.get.mockResolvedValue({ data: 3 })

    await expect(notificationService.unreadCount()).resolves.toBe(3)
    expect(api.get).toHaveBeenCalledWith('/notifications/unread-count')
  })

  it('marks a notification read with the backend PATCH route', async () => {
    api.patch.mockResolvedValue({ data: { notificationId: 12, read: true } })

    await notificationService.markAsRead(12)

    expect(api.patch).toHaveBeenCalledWith('/notifications/12/read')
  })
})
