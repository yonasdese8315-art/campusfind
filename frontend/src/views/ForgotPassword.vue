<script setup>
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import OTPCountdown from '../components/OTPCountdown.vue'
import authService from '../services/authService'
import {
  calculateStrength,
  getStrengthColor,
  getStrengthDescription,
} from '../utils/passwordStrength'

const route = useRoute()
const router = useRouter()

const form = reactive({
  email: '',
  newPassword: '',
  confirmPassword: '',
})

const loading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')
const developmentResetLink = ref('')
const resetToken = ref(typeof route.query.token === 'string' ? route.query.token : '')
const resetMethod = ref('otp') // 'otp' | 'email'
const otpMode = ref(false)
const otpExpiresAt = ref(null)
const otpExpirySeconds = ref(50)
const linkSent = ref(false)
const passwordResetDone = ref(false)
const showNewPassword = ref(false)
const showConfirmPassword = ref(false)
const redirectSeconds = ref(3)

let redirectInterval = null

const isResetMode = computed(() => Boolean(resetToken.value) && !passwordResetDone.value)

// Current step number for the visual stepper
const currentStep = computed(() => {
  if (passwordResetDone.value) return 4
  if (isResetMode.value) return 3
  if (otpMode.value) return 2
  return 1
})

const expiryMinutesLabel = computed(() => {
  const secs = otpExpirySeconds.value || 50
  if (secs >= 60 && secs % 60 === 0) {
    const mins = secs / 60
    return `${mins} ${mins === 1 ? 'minute' : 'minutes'}`
  }
  return `${secs} seconds`
})

const pageTitle = computed(() => {
  if (passwordResetDone.value) return 'Password updated'
  if (isResetMode.value) return 'Create a new password'
  if (otpMode.value) return 'Verify your email'
  if (linkSent.value) return 'Check your inbox'
  return 'Forgot your password?'
})

const pageSubtitle = computed(() => {
  if (passwordResetDone.value) {
    return 'Your CampusFind password has been reset securely. You can now sign in with your new password.'
  }
  if (isResetMode.value) {
    return 'Choose a strong password that you have not used before on CampusFind.'
  }
  if (otpMode.value) {
    return `We sent a 6-digit verification code to your email. It expires in ${expiryMinutesLabel.value}.`
  }
  if (linkSent.value) {
    return 'If an active CampusFind account matches that email, a one-time reset link is on its way.'
  }
  return 'Enter your account email and choose how you would like to verify your identity.'
})

// Password validation & strength helpers
const hasMinLength = computed(() => form.newPassword.length >= 8)
const hasLetter = computed(() => /[a-zA-Z]/.test(form.newPassword))
const hasNumber = computed(() => /\d/.test(form.newPassword))
const passwordsMatch = computed(
  () => form.confirmPassword.length > 0 && form.newPassword === form.confirmPassword,
)

const passwordStrength = computed(() =>
  form.newPassword ? calculateStrength(form.newPassword) : null,
)
const strengthLabel = computed(() =>
  passwordStrength.value ? getStrengthDescription(passwordStrength.value) : '',
)
const strengthColor = computed(() =>
  passwordStrength.value ? getStrengthColor(passwordStrength.value) : '#94a3b8',
)
const strengthWidth = computed(() => {
  if (passwordStrength.value === 'strong') return '100%'
  if (passwordStrength.value === 'medium') return '66%'
  if (passwordStrength.value === 'weak') return '33%'
  return '0%'
})

const canSubmitNewPassword = computed(
  () =>
    hasMinLength.value &&
    hasLetter.value &&
    hasNumber.value &&
    form.newPassword === form.confirmPassword &&
    !loading.value,
)

function selectMethod(method) {
  resetMethod.value = method
  errorMessage.value = ''
  successMessage.value = ''
  developmentResetLink.value = ''
  linkSent.value = false
}

async function requestReset() {
  const email = form.email.trim()
  if (!email) {
    errorMessage.value = 'Please enter your email address.'
    return
  }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errorMessage.value = 'Please enter a valid email address.'
    return
  }

  loading.value = true
  errorMessage.value = ''
  successMessage.value = ''
  developmentResetLink.value = ''
  linkSent.value = false

  try {
    if (resetMethod.value === 'otp') {
      const result = await authService.requestOTP(email)
      otpExpiresAt.value = result.expiresAt
      otpExpirySeconds.value = result.expirySeconds || 50
      otpMode.value = true
    } else {
      const result = await authService.requestPasswordReset(email)
      successMessage.value = result.message
      developmentResetLink.value = result.devResetLink || ''
      linkSent.value = true
    }
  } catch (error) {
    errorMessage.value =
      error.message || 'Could not process your password reset request. Please try again.'
  } finally {
    loading.value = false
  }
}

function handleOTPVerified(data) {
  resetToken.value = data.resetToken
  otpMode.value = false
  errorMessage.value = ''
  successMessage.value = 'Identity verified. Set your new password below.'
}

function handleOTPResent(result) {
  otpExpiresAt.value = result.expiresAt
  otpExpirySeconds.value = result.expirySeconds || otpExpirySeconds.value
}

function handleBackToEmail() {
  otpMode.value = false
  linkSent.value = false
  resetToken.value = ''
  developmentResetLink.value = ''
  errorMessage.value = ''
  successMessage.value = ''
  form.newPassword = ''
  form.confirmPassword = ''
}

async function resetPassword() {
  errorMessage.value = ''
  successMessage.value = ''

  if (!hasMinLength.value) {
    errorMessage.value = 'Password must be at least 8 characters long.'
    return
  }
  if (!hasLetter.value) {
    errorMessage.value = 'Password must contain at least one letter.'
    return
  }
  if (!hasNumber.value) {
    errorMessage.value = 'Password must contain at least one number.'
    return
  }
  if (form.newPassword !== form.confirmPassword) {
    errorMessage.value = 'Passwords do not match.'
    return
  }

  loading.value = true
  try {
    await authService.resetPassword(resetToken.value, form.newPassword)
    form.newPassword = ''
    form.confirmPassword = ''
    passwordResetDone.value = true
    redirectSeconds.value = 3

    redirectInterval = window.setInterval(() => {
      redirectSeconds.value -= 1
      if (redirectSeconds.value <= 0) {
        window.clearInterval(redirectInterval)
        router.replace('/login?passwordReset=1')
      }
    }, 1000)
  } catch (error) {
    errorMessage.value =
      error.message || 'This reset link or verification session has expired. Please request a new one.'
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(() => {
  window.clearInterval(redirectInterval)
})
</script>

<template>
  <section class="recovery-shell">
    <div class="recovery-card">
      <div class="recovery-accent" aria-hidden="true"></div>

      <div class="recovery-body">
        <!-- Brand / Context Header -->
        <div class="recovery-icon" :class="{ 'recovery-icon--success': passwordResetDone }" aria-hidden="true">
          <svg v-if="passwordResetDone" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14" />
            <path d="M22 4 12 14.01l-3-3" />
          </svg>
          <svg v-else-if="isResetMode" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <rect x="3" y="11" width="18" height="10" rx="2" />
            <path d="M7 11V7a5 5 0 0 1 10 0v4" />
          </svg>
          <svg v-else-if="otpMode || linkSent" viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <rect x="2" y="4" width="20" height="16" rx="2" />
            <path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7" />
          </svg>
          <svg v-else viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />
            <path d="M9.5 12a2.5 2.5 0 1 1 5 0c0 1.5-2.5 1.8-2.5 3.5" />
            <path d="M12 18h.01" />
          </svg>
        </div>

        <p class="recovery-eyebrow">ACCOUNT RECOVERY</p>
        <h1 class="recovery-title">{{ pageTitle }}</h1>
        <p class="recovery-subtitle">{{ pageSubtitle }}</p>

        <!-- Stepper -->
        <ol v-if="!passwordResetDone && !linkSent" class="recovery-stepper" aria-label="Password reset steps">
          <li class="step" :class="{ active: currentStep === 1, done: currentStep > 1 }">
            <span class="step-dot">
              <svg v-if="currentStep > 1" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M20 6 9 17l-5-5" />
              </svg>
              <template v-else>1</template>
            </span>
            <span class="step-label">Email</span>
          </li>
          <li class="step-line" :class="{ filled: currentStep > 1 }" aria-hidden="true"></li>
          <li class="step" :class="{ active: currentStep === 2, done: currentStep > 2 }">
            <span class="step-dot">
              <svg v-if="currentStep > 2" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M20 6 9 17l-5-5" />
              </svg>
              <template v-else>2</template>
            </span>
            <span class="step-label">Verify</span>
          </li>
          <li class="step-line" :class="{ filled: currentStep > 2 }" aria-hidden="true"></li>
          <li class="step" :class="{ active: currentStep === 3 }">
            <span class="step-dot">3</span>
            <span class="step-label">Password</span>
          </li>
        </ol>

        <!-- STEP 4: Password Updated Success State -->
        <div v-if="passwordResetDone" class="recovery-done">
          <RouterLink class="primary-btn" to="/login?passwordReset=1">
            Go to Log in
          </RouterLink>
          <p class="redirect-note">
            Redirecting automatically in {{ Math.max(0, redirectSeconds) }}s…
          </p>
        </div>

        <!-- LINK SENT CONFIRMATION STATE -->
        <div v-else-if="linkSent && !isResetMode" class="link-sent-panel">
          <div v-if="successMessage" class="alert alert--success" role="status">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M20 6 9 17l-5-5" />
            </svg>
            <span>{{ successMessage }}</span>
          </div>

          <div v-if="developmentResetLink" class="dev-link-box" role="status">
            <span class="dev-pill">Local Dev Mode</span>
            <p>A one-time reset link is ready for local testing:</p>
            <a :href="developmentResetLink">Open reset password form →</a>
          </div>

          <p class="link-sent-tip">
            Didn't see the email? Check your spam or junk folder, or wait a minute before trying again.
          </p>

          <button type="button" class="secondary-btn" @click="handleBackToEmail">
            Try another email or method
          </button>
        </div>

        <!-- STEP 2: OTP VERIFICATION -->
        <OTPCountdown
          v-else-if="otpMode && !isResetMode"
          :email="form.email.trim()"
          :expires-at="otpExpiresAt"
          :initial-countdown="otpExpirySeconds"
          @otp-verified="handleOTPVerified"
          @resent="handleOTPResent"
          @back="handleBackToEmail"
        />

        <!-- STEP 3: NEW PASSWORD FORM -->
        <form v-else-if="isResetMode" class="recovery-form" novalidate @submit.prevent="resetPassword">
          <div v-if="successMessage" class="alert alert--success" role="status">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M20 6 9 17l-5-5" />
            </svg>
            <span>{{ successMessage }}</span>
          </div>

          <div class="field-group">
            <label for="new-password">New password</label>
            <div class="input-with-toggle">
              <input
                id="new-password"
                v-model="form.newPassword"
                :type="showNewPassword ? 'text' : 'password'"
                autocomplete="new-password"
                maxlength="72"
                placeholder="Enter a strong password"
                :disabled="loading"
              />
              <button
                type="button"
                class="toggle-btn"
                :aria-label="showNewPassword ? 'Hide password' : 'Show password'"
                @click="showNewPassword = !showNewPassword"
              >
                <svg v-if="showNewPassword" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" />
                  <path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19" />
                  <path d="M1 1l22 22" />
                </svg>
                <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                  <circle cx="12" cy="12" r="3" />
                </svg>
              </button>
            </div>

            <div v-if="form.newPassword" class="strength-meter">
              <div class="strength-track">
                <div
                  class="strength-fill"
                  :style="{ width: strengthWidth, backgroundColor: strengthColor }"
                ></div>
              </div>
              <span class="strength-label" :style="{ color: strengthColor }">
                {{ strengthLabel }}
              </span>
            </div>
          </div>

          <div class="field-group">
            <label for="confirm-password">Confirm new password</label>
            <div class="input-with-toggle">
              <input
                id="confirm-password"
                v-model="form.confirmPassword"
                :type="showConfirmPassword ? 'text' : 'password'"
                autocomplete="new-password"
                maxlength="72"
                placeholder="Re-enter your new password"
                :disabled="loading"
              />
              <button
                type="button"
                class="toggle-btn"
                :aria-label="showConfirmPassword ? 'Hide confirm password' : 'Show confirm password'"
                @click="showConfirmPassword = !showConfirmPassword"
              >
                <svg v-if="showConfirmPassword" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" />
                  <path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19" />
                  <path d="M1 1l22 22" />
                </svg>
                <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                  <circle cx="12" cy="12" r="3" />
                </svg>
              </button>
            </div>
          </div>

          <ul class="requirements-list" aria-label="Password requirements">
            <li :class="{ met: hasMinLength }">
              <span class="req-dot" aria-hidden="true"></span>
              At least 8 characters
            </li>
            <li :class="{ met: hasLetter }">
              <span class="req-dot" aria-hidden="true"></span>
              Contains a letter (A–Z)
            </li>
            <li :class="{ met: hasNumber }">
              <span class="req-dot" aria-hidden="true"></span>
              Contains a number (0–9)
            </li>
            <li :class="{ met: passwordsMatch }">
              <span class="req-dot" aria-hidden="true"></span>
              Passwords match
            </li>
          </ul>

          <div v-if="errorMessage" class="alert alert--error" role="alert">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="9" />
              <path d="M12 8v4m0 4h.01" />
            </svg>
            <span>{{ errorMessage }}</span>
          </div>

          <button class="primary-btn" type="submit" :disabled="!canSubmitNewPassword">
            <span v-if="loading" class="btn-spinner" aria-hidden="true"></span>
            <span>{{ loading ? 'Updating password…' : 'Update password' }}</span>
          </button>

          <button
            v-if="errorMessage"
            type="button"
            class="secondary-btn"
            @click="handleBackToEmail"
          >
            Request a new code or link
          </button>
        </form>

        <!-- STEP 1: REQUEST RESET FORM -->
        <form v-else class="recovery-form" novalidate @submit.prevent="requestReset">
          <div class="method-toggle" role="radiogroup" aria-label="Recovery method">
            <button
              type="button"
              role="radio"
              :aria-checked="resetMethod === 'otp'"
              class="method-option"
              :class="{ selected: resetMethod === 'otp' }"
              :disabled="loading"
              @click="selectMethod('otp')"
            >
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <rect x="3" y="5" width="18" height="14" rx="2" />
                <path d="M7 12h2m2 0h2m2 0h2" />
              </svg>
              <span>
                <strong>6-digit OTP code</strong>
                <small>Fast email verification</small>
              </span>
            </button>

            <button
              type="button"
              role="radio"
              :aria-checked="resetMethod === 'email'"
              class="method-option"
              :class="{ selected: resetMethod === 'email' }"
              :disabled="loading"
              @click="selectMethod('email')"
            >
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71" />
                <path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71" />
              </svg>
              <span>
                <strong>Reset link</strong>
                <small>One-time link via email</small>
              </span>
            </button>
          </div>

          <div class="field-group">
            <label for="reset-email">Email address</label>
            <input
              id="reset-email"
              v-model.trim="form.email"
              type="email"
              autocomplete="email"
              maxlength="254"
              placeholder="you@university.edu"
              :disabled="loading"
            />
          </div>

          <div v-if="errorMessage" class="alert alert--error" role="alert">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <circle cx="12" cy="12" r="9" />
              <path d="M12 8v4m0 4h.01" />
            </svg>
            <span>{{ errorMessage }}</span>
          </div>

          <button class="primary-btn" type="submit" :disabled="loading">
            <span v-if="loading" class="btn-spinner" aria-hidden="true"></span>
            <span v-else-if="resetMethod === 'otp'">Send verification code</span>
            <span v-else>Send reset link</span>
            <svg v-if="!loading" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M5 12h14m-6-6 6 6-6 6" />
            </svg>
          </button>
        </form>

        <div class="recovery-footer">
          <RouterLink to="/login" class="back-login-link">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M19 12H5m6 6-6-6 6-6" />
            </svg>
            Back to log in
          </RouterLink>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.recovery-shell {
  padding: 72px 24px 90px;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  min-height: calc(100vh - 200px);
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 50%, #f1f5f9 100%);
  animation: fadeIn 0.6s var(--ease-out);
}

.recovery-card {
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

.recovery-accent {
  height: 5px;
  background: linear-gradient(90deg, #2563eb 0%, #3b82f6 50%, #60a5fa 100%);
  position: relative;
  overflow: hidden;
}

.recovery-accent::after {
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

.recovery-body {
  padding: 48px 42px 40px;
}

.recovery-icon {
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

.recovery-icon--success {
  background: rgba(34, 197, 94, 0.1);
  color: #16a34a;
  border-color: rgba(34, 197, 94, 0.2);
  box-shadow: 0 4px 16px rgba(34, 197, 94, 0.15);
}

.recovery-icon:hover {
  transform: scale(1.05) rotate(5deg);
  box-shadow: 0 6px 24px rgba(59, 130, 246, 0.2);
}

.recovery-eyebrow {
  margin: 0;
  font: 600 11px 'DM Mono', monospace;
  letter-spacing: 1.5px;
  color: var(--color-primary-600);
  text-transform: uppercase;
  animation: slideUp 0.5s var(--ease-out) 0.3s both;
}

.recovery-title {
  margin: 12px 0 12px;
  color: var(--bdu-navy);
  font: 800 30px/1.2 Manrope, sans-serif;
  letter-spacing: -0.02em;
  animation: slideUp 0.5s var(--ease-out) 0.4s both;
}

.recovery-subtitle {
  margin: 0 0 32px;
  color: var(--color-neutral-600);
  font-size: 15px;
  line-height: 1.65;
  animation: slideUp 0.5s var(--ease-out) 0.5s both;
}

/* Progress Stepper - Modern Design */
.recovery-stepper {
  list-style: none;
  margin: 0 0 36px;
  padding: 0;
  display: flex;
  align-items: center;
  animation: slideUp 0.5s var(--ease-out) 0.6s both;
}

.step {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.step-dot {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font: 700 13px 'DM Mono', monospace;
  background: rgba(226, 232, 240, 0.5);
  color: #94a3b8;
  border: 2px solid #cbd5e1;
  transition: all var(--transition-base);
}

.step-label {
  font-size: 13px;
  font-weight: 700;
  color: #94a3b8;
  transition: all var(--transition-base);
}

.step.active .step-dot {
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%);
  color: #ffffff;
  border-color: #3b82f6;
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.15);
  transform: scale(1.1);
}

.step.active .step-label {
  color: var(--bdu-navy);
}

.step.done .step-dot {
  background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%);
  color: #ffffff;
  border-color: #22c55e;
  box-shadow: 0 0 0 4px rgba(34, 197, 94, 0.12);
}

.step.done .step-label {
  color: #166534;
}

.step-line {
  flex: 1;
  height: 3px;
  margin: 0 12px;
  background: linear-gradient(90deg, #e2e8f0, #cbd5e1);
  border-radius: 999px;
  transition: all var(--transition-base);
  position: relative;
  overflow: hidden;
}

.step-line.filled {
  background: linear-gradient(90deg, #22c55e, #16a34a);
}

.step-line.filled::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.4), transparent);
  animation: shimmer 1.5s linear infinite;
}

/* Method Selector - Premium Cards */
.method-toggle {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  margin-bottom: 28px;
}

.method-option {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 18px 16px;
  border: 2px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-xl);
  background: rgba(248, 250, 252, 0.5);
  color: #64748b;
  text-align: left;
  cursor: pointer;
  transition: all var(--transition-base);
  box-shadow: var(--shadow-sm);
  position: relative;
  overflow: hidden;
}

.method-option::before {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at top right, rgba(59, 130, 246, 0.05), transparent 60%);
  opacity: 0;
  transition: opacity var(--transition-base);
}

.method-option svg {
  flex-shrink: 0;
  margin-top: 3px;
  color: #94a3b8;
  transition: all var(--transition-base);
}

.method-option span {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
}

.method-option strong {
  font-size: 14px;
  font-weight: 800;
  color: var(--bdu-navy);
  line-height: 1.3;
  transition: all var(--transition-base);
}

.method-option small {
  font-size: 12px;
  color: #64748b;
  line-height: 1.4;
}

.method-option:hover:not(:disabled) {
  border-color: rgba(59, 130, 246, 0.4);
  background: rgba(239, 246, 255, 0.8);
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.method-option:hover:not(:disabled)::before {
  opacity: 1;
}

.method-option.selected {
  border-color: #3b82f6;
  background: linear-gradient(135deg, rgba(239, 246, 255, 0.95), rgba(224, 242, 254, 0.95));
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.12), var(--shadow-md);
  transform: translateY(-2px);
}

.method-option.selected::before {
  opacity: 1;
}

.method-option.selected svg {
  color: #3b82f6;
  transform: scale(1.1);
}

.method-option:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
}

/* Form Elements - Modern Design */
.recovery-form {
  display: flex;
  flex-direction: column;
  gap: 20px;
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

.input-with-toggle {
  position: relative;
  display: flex;
  align-items: center;
}

.input-with-toggle input {
  padding-right: 52px;
}

.toggle-btn {
  position: absolute;
  right: 10px;
  width: 36px;
  height: 36px;
  padding: 0;
  border: 0;
  border-radius: var(--radius-md);
  background: transparent;
  color: #94a3b8;
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: all var(--transition-fast);
}

.toggle-btn:hover {
  color: var(--color-primary-600);
  background: rgba(59, 130, 246, 0.08);
  transform: scale(1.05);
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

/* Requirements Checklist - Modern Grid */
.requirements-list {
  list-style: none;
  margin: 0;
  padding: 18px 20px;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 16px;
  background: rgba(248, 250, 252, 0.8);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-xs);
}

.requirements-list li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #64748b;
  font-weight: 500;
  transition: all var(--transition-fast);
}

.req-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #cbd5e1;
  flex-shrink: 0;
  transition: all var(--transition-fast);
  box-shadow: 0 0 0 2px rgba(203, 213, 225, 0.2);
}

.requirements-list li.met {
  color: #166534;
  font-weight: 600;
}

.requirements-list li.met .req-dot {
  background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%);
  box-shadow: 0 0 0 2px rgba(34, 197, 94, 0.2), 0 0 8px rgba(34, 197, 94, 0.3);
  animation: pulse-dot 0.4s ease;
}

@keyframes pulse-dot {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.2); }
}

/* Alerts - Modern Design */
.alert {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 16px;
  border-radius: var(--radius-lg);
  font-size: 14px;
  line-height: 1.5;
  box-shadow: var(--shadow-sm);
  animation: slideDown 0.3s var(--ease-out);
}

@keyframes slide-down {
  from {
    opacity: 0;
    transform: translateY(-10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.alert svg {
  flex-shrink: 0;
  margin-top: 2px;
}

.alert--error {
  background: linear-gradient(135deg, #fef2f2 0%, #fee2e2 100%);
  border: 1px solid #fecaca;
  color: #991b1b;
}

.alert--success {
  background: linear-gradient(135deg, #ecfdf5 0%, #d1fae5 100%);
  border: 1px solid #bbf7d0;
  color: #166534;
}

/* Buttons - Premium Design */
.primary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  width: 100%;
  padding: 16px 24px;
  border: 0;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%);
  color: #ffffff;
  text-decoration: none;
  font: 700 15px 'DM Sans', sans-serif;
  cursor: pointer;
  transition: all var(--transition-base);
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.25), inset 0 1px 0 rgba(255, 255, 255, 0.2);
  position: relative;
  overflow: hidden;
}

.primary-btn::before {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at center, rgba(255, 255, 255, 0.2), transparent 70%);
  opacity: 0;
  transition: opacity var(--transition-base);
}

.primary-btn:hover:not(:disabled) {
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(59, 130, 246, 0.35), inset 0 1px 0 rgba(255, 255, 255, 0.2);
}

.primary-btn:hover:not(:disabled)::before {
  opacity: 1;
}

.primary-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  transform: none;
  box-shadow: 0 2px 6px rgba(59, 130, 246, 0.15);
}

.secondary-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  padding: 14px 20px;
  border: 2px solid rgba(203, 213, 225, 0.8);
  border-radius: var(--radius-lg);
  background: #ffffff;
  color: var(--bdu-navy);
  font: 600 14px 'DM Sans', sans-serif;
  cursor: pointer;
  transition: all var(--transition-base);
  box-shadow: var(--shadow-xs);
}

.secondary-btn:hover {
  background: #f8fafc;
  border-color: #94a3b8;
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
}

.btn-spinner {
  width: 18px;
  height: 18px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: #ffffff;
  border-radius: 50%;
  animation: recovery-spin 0.7s linear infinite;
}

@keyframes recovery-spin {
  to { transform: rotate(360deg); }
}

/* Link Sent & Done States - Enhanced */
.link-sent-panel,
.recovery-done {
  display: flex;
  flex-direction: column;
  gap: 18px;
  animation: fadeIn 0.5s var(--ease-out);
}

.link-sent-tip {
  margin: 0;
  font-size: 14px;
  line-height: 1.6;
  color: var(--color-neutral-600);
  text-align: center;
  padding: 16px;
  background: rgba(248, 250, 252, 0.8);
  border-radius: var(--radius-lg);
  border: 1px solid rgba(226, 232, 240, 0.8);
}

.dev-link-box {
  padding: 18px;
  border-radius: var(--radius-lg);
  border: 1px solid #bfdbfe;
  background: linear-gradient(135deg, #eff6ff 0%, #dbeafe 100%);
  font-size: 13.5px;
  color: #1e3a8a;
  box-shadow: var(--shadow-sm);
}

.dev-link-box p {
  margin: 10px 0 8px;
  font-weight: 500;
}

.dev-link-box a {
  color: #2563eb;
  font-weight: 700;
  text-decoration: none;
  border-bottom: 2px solid #3b82f6;
  transition: all var(--transition-fast);
}

.dev-link-box a:hover {
  color: #1e40af;
  border-bottom-color: #1e40af;
}

.dev-pill {
  display: inline-block;
  padding: 4px 12px;
  border-radius: var(--radius-full);
  background: linear-gradient(135deg, #ffd047 0%, #f5bc1c 100%);
  color: var(--bdu-navy);
  font: 700 10px 'DM Mono', monospace;
  text-transform: uppercase;
  letter-spacing: 0.8px;
  box-shadow: 0 2px 6px rgba(245, 188, 28, 0.25);
}

.redirect-note {
  margin: 0;
  text-align: center;
  font-size: 13.5px;
  color: var(--color-neutral-600);
  padding: 12px;
  background: rgba(248, 250, 252, 0.6);
  border-radius: var(--radius-md);
  font-weight: 500;
}

/* Footer - Modern Link */
.recovery-footer {
  margin-top: 32px;
  padding-top: 24px;
  border-top: 1px solid rgba(226, 232, 240, 0.8);
  display: flex;
  justify-content: center;
}

.back-login-link {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--color-primary-600);
  font-size: 14px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--transition-fast);
  padding: 8px 12px;
  border-radius: var(--radius-md);
}

.back-login-link:hover {
  color: var(--color-primary-700);
  background: rgba(59, 130, 246, 0.08);
  transform: translateX(-3px);
}

@keyframes fade-in {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes scale-in {
  from {
    opacity: 0;
    transform: scale(0.95);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

@keyframes slide-up {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 520px) {
  .recovery-shell {
    padding: 40px 16px 60px;
  }

  .recovery-body {
    padding: 36px 28px 32px;
  }

  .recovery-title {
    font-size: 26px;
  }

  .recovery-icon {
    width: 56px;
    height: 56px;
  }

  .method-toggle {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .requirements-list {
    grid-template-columns: 1fr;
    gap: 10px;
  }

  .step-label {
    display: none;
  }

  .step-line {
    margin: 0 8px;
  }

  .step-dot {
    width: 28px;
    height: 28px;
    font-size: 12px;
  }
}
</style>
