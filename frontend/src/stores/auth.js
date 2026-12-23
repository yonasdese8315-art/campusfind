import { computed, reactive } from 'vue'
import authService from '../services/authService'

function normalizeRole(role) {
  const raw = typeof role === 'string' ? role : role?.roleName || role?.name || role?.authority
  return String(raw || '')
    .trim()
    .toUpperCase()
    .replace(/^ROLE_/, '')
}

function extractRoles(user) {
  if (!user) return []
  const candidates = [
    user.role,
    user.roleName,
    ...(Array.isArray(user.roles) ? user.roles : user.roles ? [user.roles] : []),
    ...(Array.isArray(user.authorities) ? user.authorities : user.authorities ? [user.authorities] : []),
  ]
  const roles = new Set(candidates.map(normalizeRole).filter(Boolean))
  return [...roles]
}

const state = reactive({
  user: null,
  token: authService.getToken(),
  loading: false,
  initialized: false,
  error: '',
})

async function initialize() {
  if (!state.token) {
    state.initialized = true
    return null
  }

  state.loading = true
  state.error = ''
  try {
    state.user = await authService.getCurrentUser()
    return state.user
  } catch (error) {
    state.user = null
    state.token = null
    localStorage.removeItem('campusfind_token')
    state.error = error.message
    return null
  } finally {
    state.loading = false
    state.initialized = true
  }
}

function setTokenDirectly(token) {
  state.token = token
  authService.setToken(token)
}

function setError(message) {
  state.error = message
}

async function login(credentials) {
  state.loading = true
  state.error = ''
  try {
    const response = await authService.login(credentials)
    state.token = authService.getToken()
    state.user = response?.user || response?.userResponse || null
    if (!state.user && state.token) {
      try {
        state.user = await authService.getCurrentUser()
      } catch {
        // Fallback if profile fetch is deferred.
      }
    }
    state.initialized = true
    return response
  } catch (error) {
    authService.clearSession()
    state.user = null
    state.token = null
    state.initialized = true
    state.error = error.message
    throw error
  } finally {
    state.loading = false
  }
}

async function register(details) {
  state.loading = true
  state.error = ''
  try {
    return await authService.register(details)
  } catch (error) {
    state.error = error.message
    throw error
  } finally {
    state.loading = false
  }
}

async function logout() {
  state.loading = true
  state.error = ''
  try {
    await authService.logout()
  } finally {
    state.user = null
    state.token = null
    state.initialized = true
    state.loading = false
  }
}

function setUser(updatedUser) {
  state.user = updatedUser
}

function clearError() {
  state.error = ''
}

function handleUnauthorized() {
  state.user = null
  state.token = null
  state.initialized = true
}

if (typeof window !== 'undefined') {
  window.addEventListener('campusfind:unauthorized', handleUnauthorized)
}

export function useAuthStore() {
  const roles = computed(() => extractRoles(state.user))
  const isAdmin = computed(() => roles.value.includes('ADMIN'))
  const isOfficer = computed(() => roles.value.includes('OFFICER'))
  const isWorkspaceUser = computed(() => isOfficer.value || isAdmin.value)

  function hasRole(roleName) {
    return roles.value.includes(normalizeRole(roleName))
  }

  return {
    user: computed(() => state.user),
    token: computed(() => state.token),
    loading: computed(() => state.loading),
    initialized: computed(() => state.initialized),
    error: computed(() => state.error),
    roles,
    isAdmin,
    isOfficer,
    isWorkspaceUser,
    isAuthenticated: computed(() => Boolean(state.token)),
    hasRole,
    setUser,
    initialize,
    login,
    register,
    logout,
    clearError,
    setTokenDirectly,
    setError,
  }
}
