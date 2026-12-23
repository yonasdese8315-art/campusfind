import api, { AUTH_TOKEN_KEY } from './api'

function saveToken(responseData) {
  const token = responseData?.token || responseData?.accessToken || responseData?.jwt
  if (token) {
    localStorage.setItem(AUTH_TOKEN_KEY, token)
  }
  return responseData
}

function setToken(token) {
  if (token) {
    localStorage.setItem(AUTH_TOKEN_KEY, token)
  }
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

  async requestPasswordReset(email) {
    const response = await api.post('/auth/forgot-password', { email }, { skipAuth: true })
    return {
      message: response.apiMessage,
      devResetLink: response.data?.devResetLink || null,
    }
  },

  async resetPassword(token, newPassword) {
    const response = await api.post('/auth/reset-password', { token, newPassword }, { skipAuth: true })
    return response.apiMessage
  },

  // OTP-based password reset methods
  async requestOTP(email) {
    const response = await api.post('/auth/password-reset/request-otp', { email }, { skipAuth: true })
    return {
      message: response.apiMessage,
      expiresAt: response.data?.expiresAt || null,
      expirySeconds: response.data?.expirySeconds || 300,
    }
  },

  async verifyOTP(email, otpCode) {
    const response = await api.post(
      '/auth/password-reset/verify-otp',
      { email, otpCode },
      { skipAuth: true },
    )
    return {
      message: response.apiMessage || response.data?.message || '',
      otpId: response.data?.otpId || null,
      resetToken: response.data?.resetToken || null,
    }
  },

  async resendOTP(email) {
    const response = await api.post('/auth/password-reset/resend-otp', { email }, { skipAuth: true })
    return {
      message: response.apiMessage,
      expiresAt: response.data?.expiresAt || null,
      expirySeconds: response.data?.expirySeconds || 300,
    }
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
  
  setToken,

  isAuthenticated() {
    return Boolean(localStorage.getItem(AUTH_TOKEN_KEY))
  },

  clearSession() {
    localStorage.removeItem(AUTH_TOKEN_KEY)
  },
}

export default authService
