import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createMemoryHistory } from 'vue-router'

const routerState = vi.hoisted(() => ({ store: null }))
vi.mock('../stores/auth', () => ({ useAuthStore: () => routerState.store }))
vi.mock('../components/locations/CampusMap.vue', () => ({ default: { template: '<div />' } }))

describe('role aware router', () => {
  let createCampusFindRouter

  beforeEach(async () => {
    vi.resetModules()
    const module = await import('./index')
    createCampusFindRouter = module.createCampusFindRouter
  })

  function authStore({ authenticated = true, roles = [] } = {}) {
    return {
      initialize: vi.fn().mockResolvedValue(null),
      isAuthenticated: { value: authenticated },
      token: { value: authenticated ? 'test-token' : null },
      initialized: { value: true },
      user: { value: authenticated ? { roles } : null },
      isAdmin: { value: roles.includes('ADMIN') },
      isOfficer: { value: roles.includes('OFFICER') },
      isWorkspaceUser: { value: roles.includes('ADMIN') || roles.includes('OFFICER') },
      hasRole: (role) => roles.includes(role),
    }
  }

  it('allows admins into admin-only pages', async () => {
    routerState.store = authStore({ roles: ['ADMIN'] })
    const router = createCampusFindRouter(createMemoryHistory())

    await router.push('/admin/users')

    expect(router.currentRoute.value.name).toBe('AdminUsers')
  })

  it('redirects officers from admin-only pages to the officer dashboard', async () => {
    routerState.store = authStore({ roles: ['OFFICER'] })
    const router = createCampusFindRouter(createMemoryHistory())

    await router.push('/admin/users')

    expect(router.currentRoute.value.name).toBe('AdminDashboard')
  })

  it('sends guests to login with the requested protected path', async () => {
    routerState.store = authStore({ authenticated: false })
    const router = createCampusFindRouter(createMemoryHistory())

    await router.push('/messages?filter=closed')

    expect(router.currentRoute.value.name).toBe('Login')
    expect(router.currentRoute.value.query.redirect).toBe('/messages?filter=closed')
  })

  it('registers My Reports as a protected user workflow', async () => {
    routerState.store = authStore({ roles: ['USER'] })
    const router = createCampusFindRouter(createMemoryHistory())
    await router.push('/my-reports')
    expect(router.currentRoute.value.name).toBe('MyReports')
  })

  it('allows every signed-in role to open saved conversations', async () => {
    for (const roles of [['USER'], ['OFFICER'], ['ADMIN']]) {
      routerState.store = authStore({ roles })
      const router = createCampusFindRouter(createMemoryHistory())
      await router.push('/messages')
      expect(router.currentRoute.value.name).toBe('Messages')
    }
  })
})
