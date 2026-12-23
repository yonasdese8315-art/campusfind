<script setup>
import { reactive, ref, computed } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { calculateStrength, getStrengthDescription, getStrengthColor } from '../utils/passwordStrength'

const router = useRouter()
const auth = useAuthStore()
const localError = ref('')
const success = ref('')
const showPassword = ref(false)
const showConfirmPassword = ref(false)

const userTypes = [
  { value: 'STUDENT', label: 'Student — Registered university student' },
  { value: 'STAFF', label: 'Staff — University lecturer, admin, or personnel' },
  { value: 'GUEST', label: 'Guest — Registered temporary campus visitor' },
  { value: 'EXTERNAL', label: 'External — Community member outside the university' },
]

const form = reactive({
  fullName: '',
  email: '',
  phone: '',
  userType: 'STUDENT',
  password: '',
  confirmPassword: '',
})

// Compute password strength
const passwordStrength = computed(() => {
  if (!form.password) return null
  return calculateStrength(form.password)
})

const strengthText = computed(() => {
  if (!passwordStrength.value) return ''
  return getStrengthDescription(passwordStrength.value)
})

const strengthColor = computed(() => {
  if (!passwordStrength.value) return '#94a3b8'
  return getStrengthColor(passwordStrength.value)
})

const strengthWidth = computed(() => {
  if (passwordStrength.value === 'strong') return '100%'
  if (passwordStrength.value === 'medium') return '66%'
  if (passwordStrength.value === 'weak') return '33%'
  return '0%'
})

async function submit() {
  auth.clearError()
  localError.value = ''
  success.value = ''

  if (form.password !== form.confirmPassword) {
    localError.value = 'Your passwords do not match.'
    return
  }

  // Client-side password strength check
  if (form.password.length < 8) {
    localError.value = 'Password must be at least 8 characters long.'
    return
  }
  if (!/[a-zA-Z]/.test(form.password)) {
    localError.value = 'Password must contain at least one letter.'
    return
  }
  if (!/\d/.test(form.password)) {
    localError.value = 'Password must contain at least one number.'
    return
  }

  try {
    const registeredEmail = form.email.trim()
    await auth.register({
      fullName: form.fullName.trim(),
      email: registeredEmail,
      phone: form.phone.trim() || null,
      userType: form.userType,
      password: form.password,
    })
    success.value = 'Your account has been created with the USER role. You can now log in.'
    form.password = ''
    form.confirmPassword = ''
    await router.replace({ name: 'Login', query: { registered: '1', email: registeredEmail } })
  } catch {
    // Store exposes the error message.
  }
}
</script>

<template>
  <section class="register-shell">
    <div class="register-card">
      <div class="register-accent" aria-hidden="true"></div>

      <div class="register-body">
        <!-- Brand Icon -->
        <div class="register-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
            <circle cx="9" cy="7" r="4" />
            <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
            <path d="M16 3.13a4 4 0 0 1 0 7.75" />
          </svg>
        </div>

        <p class="register-eyebrow">JOIN YOUR CAMPUS COMMUNITY</p>
        <h1 class="register-title">Create your account</h1>
        <p class="register-subtitle">
          Register to report lost or found belongings, submit ownership claims, and receive status alerts.
        </p>

        <!-- Register Form -->
        <form class="register-form" @submit.prevent="submit">
          <div class="field-group">
            <label for="fullName">
              Full name <span class="required">*</span>
            </label>
            <input
              id="fullName"
              v-model.trim="form.fullName"
              type="text"
              autocomplete="name"
              required
              minlength="2"
              maxlength="100"
              placeholder="Your full name"
              :disabled="auth.loading.value"
            />
          </div>

          <div class="field-group">
            <label for="email">
              Email address <span class="required">*</span>
            </label>
            <input
              id="email"
              v-model.trim="form.email"
              type="email"
              autocomplete="email"
              required
              maxlength="254"
              placeholder="you@university.edu"
              :disabled="auth.loading.value"
            />
          </div>

          <div class="field-group">
            <label for="phone">
              Phone number <small>(recommended for item return)</small>
            </label>
            <input
              id="phone"
              v-model.trim="form.phone"
              type="tel"
              autocomplete="tel"
              maxlength="20"
              placeholder="+251 9XX XXX XXX"
              :disabled="auth.loading.value"
            />
          </div>

          <div class="field-group">
            <label for="userType">
              Campus affiliation <span class="required">*</span>
            </label>
            <select 
              id="userType"
              v-model="form.userType" 
              required
              :disabled="auth.loading.value"
            >
              <option v-for="option in userTypes" :key="option.value" :value="option.value">
                {{ option.label }}
              </option>
            </select>
          </div>

          <div class="field-group">
            <label for="password">
              Password <span class="required">*</span>
            </label>
            <div class="password-wrapper">
              <input
                id="password"
                v-model="form.password"
                :type="showPassword ? 'text' : 'password'"
                autocomplete="new-password"
                required
                minlength="8"
                maxlength="72"
                pattern="^(?=.*[a-zA-Z])(?=.*\d).+$"
                title="Password must be at least 8 characters and contain both a letter and a number"
                placeholder="At least 8 characters with a letter and number"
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
            <div v-if="form.password && passwordStrength" class="strength-meter">
              <div class="strength-track">
                <div
                  class="strength-fill"
                  :style="{ width: strengthWidth, backgroundColor: strengthColor }"
                ></div>
              </div>
              <span class="strength-label" :style="{ color: strengthColor }">
                {{ strengthText }}
              </span>
            </div>
          </div>

          <div class="field-group">
            <label for="confirmPassword">
              Confirm password <span class="required">*</span>
            </label>
            <div class="password-wrapper">
              <input
                id="confirmPassword"
                v-model="form.confirmPassword"
                :type="showConfirmPassword ? 'text' : 'password'"
                autocomplete="new-password"
                required
                minlength="8"
                maxlength="72"
                pattern="^(?=.*[a-zA-Z])(?=.*\d).+$"
                title="Password must be at least 8 characters and contain both a letter and a number"
                placeholder="Enter your password again"
                :disabled="auth.loading.value"
              />
              <button
                type="button"
                class="toggle-password"
                @click="showConfirmPassword = !showConfirmPassword"
                :aria-label="showConfirmPassword ? 'Hide password' : 'Show password'"
                tabindex="-1"
              >
                <svg v-if="!showConfirmPassword" viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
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

          <div v-if="localError || auth.error.value" class="alert alert--error" role="alert">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="9" />
              <path d="M12 8v4m0 4h.01" />
            </svg>
            <span>{{ localError || auth.error.value }}</span>
          </div>

          <div v-if="success" class="alert alert--success" role="status">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M20 6 9 17l-5-5" />
            </svg>
            <span>{{ success }}</span>
          </div>

          <button class="primary-btn" type="submit" :disabled="auth.loading.value">
            <span v-if="auth.loading.value" class="btn-spinner" aria-hidden="true"></span>
            <span>{{ auth.loading.value ? 'Creating account…' : 'Create account' }}</span>
            <svg v-if="!auth.loading.value" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M5 12h14m-6-6 6 6-6 6" />
            </svg>
          </button>
        </form>

        <div class="auth-switch">
          <span>Already have an account?</span>
          <RouterLink to="/login">Log in</RouterLink>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.register-shell {
  padding: 50px 24px 70px;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  min-height: calc(100vh - 160px);
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 50%, #f1f5f9 100%);
  animation: fadeIn 0.6s var(--ease-out);
}

.register-card {
  width: 100%;
  max-width: 520px;
  background: rgba(255, 255, 255, 0.98);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-2xl);
  overflow: hidden;
  box-shadow: var(--shadow-2xl);
  animation: scaleIn 0.5s var(--ease-out) 0.1s both;
}

.register-accent {
  height: 5px;
  background: linear-gradient(90deg, #2563eb 0%, #3b82f6 50%, #60a5fa 100%);
  position: relative;
  overflow: hidden;
}

.register-accent::after {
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

.register-body {
  padding: 42px 38px 36px;
}

.register-icon {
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

.register-icon:hover {
  transform: scale(1.05) rotate(5deg);
  box-shadow: 0 6px 24px rgba(59, 130, 246, 0.2);
}

.register-eyebrow {
  margin: 0;
  font: 600 11px 'DM Mono', monospace;
  letter-spacing: 1.5px;
  color: var(--color-primary-600);
  text-transform: uppercase;
  animation: slideUp 0.5s var(--ease-out) 0.3s both;
}

.register-title {
  margin: 12px 0 12px;
  color: var(--bdu-navy);
  font: 800 30px/1.2 Manrope, sans-serif;
  letter-spacing: -0.02em;
  animation: slideUp 0.5s var(--ease-out) 0.4s both;
}

.register-subtitle {
  margin: 0 0 28px;
  color: var(--color-neutral-600);
  font-size: 15px;
  line-height: 1.65;
  animation: slideUp 0.5s var(--ease-out) 0.5s both;
}

.register-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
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

.field-group label .required {
  color: #ef4444;
  margin-left: 2px;
}

.field-group label small {
  color: #64748b;
  font-weight: 400;
  font-size: 13px;
  margin-left: 4px;
}

.field-group input,
.field-group select {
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

.field-group input:hover:not(:disabled),
.field-group select:hover:not(:disabled) {
  border-color: rgba(148, 163, 184, 0.8);
}

.field-group input:focus,
.field-group select:focus {
  outline: none;
  border-color: #3b82f6;
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.12), var(--shadow-sm);
}

.field-group input:disabled,
.field-group select:disabled {
  background: #f8fafc;
  color: #94a3b8;
  cursor: not-allowed;
  border-color: #e2e8f0;
}

.field-group select {
  cursor: pointer;
  appearance: none;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='16' height='16' fill='none' stroke='%2364748b' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='m6 9 6 6 6-6'/%3E%3C/svg%3E");
  background-repeat: no-repeat;
  background-position: right 14px center;
  background-size: 16px;
  padding-right: 44px;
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

/* Strength Meter - Enhanced Design */
.strength-meter {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 4px;
}

.strength-track {
  flex: 1;
  height: 6px;
  border-radius: 999px;
  background: #e2e8f0;
  overflow: hidden;
  box-shadow: inset 0 1px 2px rgba(0, 0, 0, 0.05);
}

.strength-fill {
  height: 100%;
  border-radius: 999px;
  transition: all var(--transition-base);
  box-shadow: 0 0 8px currentColor;
}

.strength-label {
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
  letter-spacing: 0.3px;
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

.auth-switch {
  margin-top: 24px;
  text-align: center;
  font-size: 14px;
  color: var(--color-neutral-600);
  animation: fadeIn 0.5s var(--ease-out) 0.7s both;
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
  .register-shell {
    padding: 35px 20px;
  }

  .register-body {
    padding: 30px 26px;
  }

  .register-title {
    font-size: 26px;
  }

  .register-subtitle {
    font-size: 14px;
  }

  .register-form {
    gap: 16px;
  }
}
</style>
