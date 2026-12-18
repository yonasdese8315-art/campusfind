import api, { AUTH_TOKEN_KEY } from './api'

function saveToken(responseData) {
  const token = responseData?.token || responseData?.accessToken || responseData?.jwt
  if (token) {
    localStorage.setItem(AUTH_TOKEN_KEY, token)
  }
  return responseData
}

const authService = {
  async login(credentials) {
    const { data } = await api.post('/auth/login', {
      email: credentials.email,
      password: credentials.password,
    })
    return saveToken(data)
  },

  async register(details) {
    const { data } = await api.post('/auth/register', {
      fullName: details.fullName,
      email: details.email,
      password: details.password,
      phone: details.phone || null,
      userType: details.userType || 'STUDENT',
    })
    return data
  },

  async getCurrentUser() {
    const { data } = await api.get('/users/me')
    return data
  },

  async logout() {
    try {
      await api.post('/auth/logout')
    } finally {
      localStorage.removeItem(AUTH_TOKEN_KEY)
    }
  },

  getToken() {
    return localStorage.getItem(AUTH_TOKEN_KEY)
  },

  isAuthenticated() {
    return Boolean(localStorage.getItem(AUTH_TOKEN_KEY))
  },
}

export default authService
