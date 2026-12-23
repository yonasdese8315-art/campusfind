import axios from 'axios'

export const AUTH_TOKEN_KEY = 'campusfind_token'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 15000,
  headers: { Accept: 'application/json' },
})

api.interceptors.request.use((config) => {
  if (config.skipAuth) {
    config.headers?.delete?.('Authorization')
    if (config.headers && !config.headers.delete) delete config.headers.Authorization
    return config
  }

  const token = localStorage.getItem(AUTH_TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (
      payload &&
      typeof payload === 'object' &&
      !Array.isArray(payload) &&
      'success' in payload &&
      'data' in payload
    ) {
      response.apiMessage = payload.message || ''
      response.apiTimestamp = payload.timestamp || null
      response.data = payload.data
    }
    return response
  },
  (error) => {
    if (error.response?.status === 401 && !error.config?.skipAuth) {
      localStorage.removeItem(AUTH_TOKEN_KEY)
      window.dispatchEvent(new Event('campusfind:unauthorized'))
    }

    const status = error.response?.status
    const isProxyDown = status === 502 || status === 503 || status === 504 || !error.response

    const message =
      error.response?.data?.message ||
      error.response?.data?.error ||
      (isProxyDown
        ? 'Cannot reach the CampusFind backend on http://localhost:8080. Start the Spring Boot server and try again.'
        : error.message) ||
      'The request could not be completed.'

    return Promise.reject(
      Object.assign(new Error(message), {
        status: error.response?.status,
        data: error.response?.data,
        cause: error,
      }),
    )
  },
)

export default api
