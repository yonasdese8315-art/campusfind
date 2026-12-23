<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
const registeredEmail = typeof route.query.email === 'string' ? route.query.email : ''
const form = reactive({ email: registeredEmail, password: '' })
const emailReadOnly = ref(true)
const passwordReadOnly = ref(true)
const passwordInput = ref(null)
const showPassword = ref(false)

function clearPasswordField() {
  form.password = ''
  if (passwordInput.value) passwordInput.value.value = ''
}

onMounted(() => {
  // Clear values injected by browser autofill after the SPA mounts.
  clearPasswordField()
  window.addEventListener('pageshow', clearPasswordField)
  if (typeof route.query.error === 'string' && route.query.error) {
    auth.setError(route.query.error)
  }
})

onBeforeUnmount(() => window.removeEventListener('pageshow', clearPasswordField))

async function submit() {
  auth.clearError()
  try {
    await auth.login({ email: form.email.trim(), password: form.password })
    form.password = ''
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect
      ? route.query.redirect
      : auth.isOfficer.value
        ? '/admin'
        : '/dashboard'
    await router.push(redirect)
  } catch {
    // Store exposes the request error for the form.
  }
}
</script>

<template>
  <section class="login-shell">
    <div class="login-card">
      <div class="login-accent" aria-hidden="true"></div>

      <div class="login-body">
        <!-- Brand Icon -->
        <div class="login-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4" />
            <polyline points="10 17 15 12 10 7" />
            <line x1="15" y1="12" x2="3" y2="12" />
          </svg>
        </div>

        <p class="login-eyebrow">WELCOME BACK</p>
        <h1 class="login-title">Log in to CampusFind</h1>
        <p class="login-subtitle">Sign in to manage your reports, claims, and notifications.</p>

        <!-- Success Messages -->
        <div v-if="route.query.registered === '1'" class="alert alert--success" role="status">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M20 6 9 17l-5-5" />
          </svg>
          <span>Account created! Please log in with your email and password.</span>
        </div>

        <div v-if="route.query.passwordReset === '1'" class="alert alert--success" role="status">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M20 6 9 17l-5-5" />
          </svg>
          <span>Password reset. Please log in with your new password.</span>
        </div>

        <!-- Login Form -->
        <form class="login-form" autocomplete="off" @submit.prevent="submit">
          <div class="field-group">
            <label for="email">Email address</label>
            <input
              id="email"
              v-model.trim="form.email"
              type="email"
              :readonly="emailReadOnly"
              @focus="emailReadOnly = false"
              autocomplete="off"
              required
              placeholder="you@university.edu"
              :disabled="auth.loading.value"
            />
          </div>

          <div class="field-group">
            <label for="password">Password</label>
            <div class="password-wrapper">
              <input
                id="password"
                ref="passwordInput"
                v-model="form.password"
                :type="showPassword ? 'text' : 'password'"
                :readonly="passwordReadOnly"
                @focus="passwordReadOnly = false"
                autocomplete="off"
                required
                placeholder="Your password"
                :disabled="auth.loading.value"
              />
              <button
                type="button"
                class="toggle-password"
                @click="showPassword = !showPassword"
                :aria-label="showPassword ? 'Hide password' : 'Show password'"
                tabindex="-1"
              >
                <svg v-if="!showPassword" viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/>
                  <circle cx="12" cy="12" r="3"/>
                </svg>
                <svg v-else viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/>
                  <line x1="1" y1="1" x2="23" y2="23"/>
                </svg>
              </button>
            </div>
          </div>

          <div class="forgot-link-wrapper">
            <RouterLink to="/forgot-password" class="forgot-link">
              Forgot password?
            </RouterLink>
          </div>

          <div v-if="auth.error.value" class="alert alert--error" role="alert">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="9" />
              <path d="M12 8v4m0 4h.01" />
            </svg>
            <span>{{ auth.error.value }}</span>
          </div>

          <button class="primary-btn" type="submit" :disabled="auth.loading.value">
            <span v-if="auth.loading.value" class="btn-spinner" aria-hidden="true"></span>
            <span>{{ auth.loading.value ? 'Logging in…' : 'Log in' }}</span>
            <svg v-if="!auth.loading.value" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M5 12h14m-6-6 6 6-6 6" />
            </svg>
          </button>
        </form>

        <div class="divider">
          <span>OR</span>
        </div>

        <a :href="googleSignInUrl" class="google-btn">
          <svg width="18" height="18" viewBox="0 0 18 18" xmlns="http://www.w3.org/2000/svg">
            <path fill="#4285F4" d="M17.64 9.2c0-.637-.057-1.251-.164-1.84H9v3.481h4.844c-.209 1.125-.843 2.078-1.796 2.717v2.258h2.908c1.702-1.567 2.684-3.875 2.684-6.615z"/>
            <path fill="#34A853" d="M9 18c2.43 0 4.467-.806 5.956-2.184l-2.908-2.258c-.806.54-1.837.86-3.048.86-2.344 0-4.328-1.584-5.036-3.711H.957v2.332C2.438 15.983 5.482 18 9 18z"/>
            <path fill="#FBBC05" d="M3.964 10.707c-.18-.54-.282-1.117-.282-1.707 0-.593.102-1.17.282-1.709V4.958H.957C.347 6.173 0 7.548 0 9s.348 2.827.957 4.042l3.007-2.335z"/>
            <path fill="#EA4335" d="M9 3.58c1.321 0 2.508.454 3.44 1.345l2.582-2.58C13.463.891 11.426 0 9 0 5.482 0 2.438 2.017.957 4.958L3.964 7.29C4.672 5.163 6.656 3.58 9 3.58z"/>
          </svg>
          <span>Sign in with Google</span>
        </a>

        <div class="auth-switch">
          <span>New to CampusFind?</span>
          <RouterLink to="/register">Create an account</RouterLink>
        </div>
      </div>
    </div>
  </section>
</template>

<script>
export default {
  computed: {
    googleSignInUrl() {
      // Strip the /api suffix because Spring Security serves OAuth2 at the backend root.
      const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
      const backendOrigin = apiBaseUrl.replace(/\/api\/?$/, '').replace(/\/+$/, '') || 'http://localhost:8080'
      return `${backendOrigin}/oauth2/authorization/google`
    }
  }
}
</script>

<style scoped>
.login-shell {
  padding: 60px 24px 80px;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  min-height: calc(100vh - 180px);
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 50%, #f1f5f9 100%);
  animation: fadeIn 0.6s var(--ease-out);
}

.login-card {
  width: 100%;
  max-width: 480px;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-2xl);
  overflow: hidden;
  box-shadow: var(--shadow-2xl);
  animation: scaleIn 0.5s var(--ease-out) 0.1s both;
}

.login-accent {
  height: 5px;
  background: linear-gradient(90deg, #2563eb 0%, #3b82f6 50%, #60a5fa 100%);
  position: relative;
  overflow: hidden;
}

.login-accent::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.4), transparent);
  animation: shimmer 2s linear infinite;
}

@keyframes shimmer {
  from { transform: translateX(-100%); }
  to { transform: translateX(100%); }
}

.login-body {
  padding: 44px 40px 38px;
}

.login-icon {
  width: 64px;
  height: 64px;
  border-radius: var(--radius-xl);
  background: rgba(59, 130, 246, 0.1);
  color: var(--color-primary-600);
  display: grid;
  place-items: center;
  margin-bottom: 24px;
  border: 1px solid rgba(59, 130, 246, 0.2);
  box-shadow: 0 4px 16px rgba(59, 130, 246, 0.1);
  transition: all var(--transition-base);
  animation: scaleIn 0.5s var(--ease-out) 0.2s both;
}

.login-icon:hover {
  transform: scale(1.05) rotate(5deg);
  box-shadow: 0 6px 24px rgba(59, 130, 246, 0.2);
}

.login-eyebrow {
  margin: 0;
  font: 600 11px 'DM Mono', monospace;
  letter-spacing: 1.5px;
  color: var(--color-primary-600);
  text-transform: uppercase;
  animation: slideUp 0.5s var(--ease-out) 0.3s both;
}

.login-title {
  margin: 12px 0 12px;
  color: var(--bdu-navy);
  font: 800 30px/1.2 Manrope, sans-serif;
  letter-spacing: -0.02em;
  animation: slideUp 0.5s var(--ease-out) 0.4s both;
}

.login-subtitle {
  margin: 0 0 28px;
  color: var(--color-neutral-600);
  font-size: 15px;
  line-height: 1.65;
  animation: slideUp 0.5s var(--ease-out) 0.5s both;
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
  margin-bottom: 24px;
  animation: slideUp 0.5s var(--ease-out) 0.6s both;
}

.field-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.field-group label {
  font-size: 14px;
  font-weight: 700;
  color: var(--bdu-navy);
  letter-spacing: -0.01em;
}

.field-group input {
  width: 100%;
  padding: 14px 16px;
  border: 2px solid rgba(203, 213, 225, 0.8);
  border-radius: var(--radius-lg);
  background: #ffffff;
  color: var(--bdu-navy);
  font: 500 15px 'DM Sans', sans-serif;
  transition: all var(--transition-base);
  box-shadow: var(--shadow-xs);
}

.field-group input:hover:not(:disabled) {
  border-color: rgba(148, 163, 184, 0.8);
}

.field-group input:focus {
  outline: none;
  border-color: #3b82f6;
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.12), var(--shadow-sm);
}

.field-group input:disabled {
  background: #f8fafc;
  color: #94a3b8;
  cursor: not-allowed;
  border-color: #e2e8f0;
}

.password-wrapper {
  position: relative;
  width: 100%;
}

.password-wrapper input {
  padding-right: 48px;
}

.toggle-password {
  position: absolute;
  right: 12px;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  color: #64748b;
  cursor: pointer;
  padding: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-md);
  transition: all var(--transition-fast);
}

.toggle-password:hover {
  color: var(--color-primary-600);
  background: rgba(59, 130, 246, 0.08);
}

.toggle-password:active {
  transform: translateY(-50%) scale(0.95);
}

.forgot-link-wrapper {
  text-align: right;
  margin-top: -10px;
}

.forgot-link {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-primary-600);
  text-decoration: none;
  transition: all var(--transition-fast);
  position: relative;
}

.forgot-link::after {
  content: '';
  position: absolute;
  bottom: -2px;
  left: 0;
  width: 0;
  height: 2px;
  background: var(--color-primary-600);
  transition: width var(--transition-fast);
}

.forgot-link:hover {
  color: var(--color-primary-700);
}

.forgot-link:hover::after {
  width: 100%;
}

.alert {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 16px;
  border-radius: var(--radius-lg);
  font-size: 14px;
  line-height: 1.5;
  animation: slideDown 0.4s var(--ease-out);
}

.alert svg {
  flex-shrink: 0;
  margin-top: 2px;
}

.alert--success {
  background: rgba(34, 197, 94, 0.1);
  color: #166534;
  border: 1px solid rgba(34, 197, 94, 0.3);
}

.alert--error {
  background: rgba(239, 68, 68, 0.1);
  color: #991b1b;
  border: 1px solid rgba(239, 68, 68, 0.3);
}

.primary-btn {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 14px 20px;
  border: 0;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%);
  color: #ffffff;
  font: 700 15px 'DM Sans', sans-serif;
  letter-spacing: -0.01em;
  cursor: pointer;
  transition: all var(--transition-base);
  box-shadow: 0 2px 8px rgba(37, 99, 235, 0.3);
  position: relative;
  overflow: hidden;
}

.primary-btn::before {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.2), transparent);
  opacity: 0;
  transition: opacity var(--transition-base);
}

.primary-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(37, 99, 235, 0.4);
}

.primary-btn:hover:not(:disabled)::before {
  opacity: 1;
}

.primary-btn:active:not(:disabled) {
  transform: translateY(0);
}

.primary-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
}

.btn-spinner {
  display: inline-block;
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #ffffff;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.divider {
  display: flex;
  align-items: center;
  margin: 24px 0;
  color: #94a3b8;
  font: 700 12px 'DM Mono', monospace;
  letter-spacing: 1px;
  animation: fadeIn 0.5s var(--ease-out) 0.7s both;
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  height: 2px;
  background: linear-gradient(90deg, #e2e8f0, #cbd5e1);
}

.divider span {
  padding: 0 16px;
}

.google-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  width: 100%;
  padding: 14px 20px;
  border: 2px solid rgba(203, 213, 225, 0.8);
  border-radius: var(--radius-lg);
  background: #ffffff;
  color: var(--bdu-navy);
  font: 700 15px 'DM Sans', sans-serif;
  letter-spacing: -0.01em;
  text-decoration: none;
  transition: all var(--transition-base);
  cursor: pointer;
  box-shadow: var(--shadow-xs);
  animation: slideUp 0.5s var(--ease-out) 0.8s both;
}

.google-btn svg {
  flex-shrink: 0;
}

.google-btn:hover {
  border-color: rgba(148, 163, 184, 0.8);
  background: rgba(248, 250, 252, 0.8);
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.auth-switch {
  margin-top: 24px;
  text-align: center;
  font-size: 14px;
  color: var(--color-neutral-600);
  animation: fadeIn 0.5s var(--ease-out) 0.9s both;
}

.auth-switch span {
  margin-right: 6px;
}

.auth-switch a {
  color: var(--color-primary-600);
  font-weight: 700;
  text-decoration: none;
  transition: all var(--transition-fast);
  position: relative;
}

.auth-switch a::after {
  content: '';
  position: absolute;
  bottom: -2px;
  left: 0;
  width: 0;
  height: 2px;
  background: var(--color-primary-600);
  transition: width var(--transition-fast);
}

.auth-switch a:hover {
  color: var(--color-primary-700);
}

.auth-switch a:hover::after {
  width: 100%;
}

@media (max-width: 540px) {
  .login-shell {
    padding: 40px 20px;
  }

  .login-body {
    padding: 32px 28px;
  }

  .login-title {
    font-size: 26px;
  }

  .login-subtitle {
    font-size: 14px;
  }
}
</style>
