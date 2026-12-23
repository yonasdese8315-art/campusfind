import { beforeEach, describe, expect, it, vi } from 'vitest'

const authServiceMock = vi.hoisted(() => ({
  getToken: vi.fn(),
  getCurrentUser: vi.fn(),
  login: vi.fn(),
  register: vi.fn(),
  logout: vi.fn(),
  clearSession: vi.fn(),
}))

vi.mock('../services/authService', () => ({ default: authServiceMock }))

describe('auth store', () => {
  let auth

  beforeEach(async () => {
    vi.resetModules()
    vi.clearAllMocks()
    authServiceMock.getToken.mockReturnValue('saved-token')
    vi.stubGlobal('localStorage', {
      getItem: vi.fn(() => null),
      setItem: vi.fn(),
      removeItem: vi.fn(),
    })
    const { useAuthStore } = await import('./auth')
    auth = useAuthStore()
  })

  it('preserves assigned roles without granting inherited permissions', async () => {
    authServiceMock.getCurrentUser.mockResolvedValue({
      userId: 5,
      roles: ['ROLE_ADMIN'],
    })

    await auth.initialize()

    expect(auth.user.value.userId).toBe(5)
    expect(auth.isAdmin.value).toBe(true)
    expect(auth.isOfficer.value).toBe(false)
    expect(auth.hasRole('USER')).toBe(false)
    expect(auth.isWorkspaceUser.value).toBe(true)
    expect(auth.isAuthenticated.value).toBe(true)
  })

  it('clears the session after a failed login', async () => {
    authServiceMock.login.mockRejectedValue({ message: 'Invalid credentials' })

    await expect(auth.login({ email: 'user@example.edu', password: 'bad' }))
      .rejects.toMatchObject({ message: 'Invalid credentials' })

    expect(authServiceMock.clearSession).toHaveBeenCalled()
    expect(auth.token.value).toBe(null)
    expect(auth.user.value).toBe(null)
    expect(auth.error.value).toBe('Invalid credentials')
  })

  it('uses the login response token and user', async () => {
    authServiceMock.login.mockResolvedValue({ token: 'fresh-token', user: { roles: ['USER'] } })
    authServiceMock.getToken.mockReturnValue('fresh-token')

    await auth.login({ email: 'user@example.edu', password: 'correct' })

    expect(auth.token.value).toBe('fresh-token')
    expect(auth.user.value.roles).toEqual(['USER'])
  })
})
