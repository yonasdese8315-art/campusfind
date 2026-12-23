<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import authService from '../services/authService'

const props = defineProps({
  email: {
    type: String,
    required: true,
  },
  initialCountdown: {
    type: Number,
    default: 50,
  },
  expiresAt: {
    type: String,
    default: null,
  },
})

const emit = defineEmits(['otp-verified', 'resent', 'back'])

const otpDigits = ref(['', '', '', '', '', ''])
const timeLeft = ref(props.initialCountdown)
const resendCooldown = ref(Math.min(15, Math.max(0, props.initialCountdown)))
const isExpired = ref(false)
const verifying = ref(false)
const resending = ref(false)
const shakeError = ref(false)
const errorMessage = ref('')
const statusMessage = ref('')
const inputRefs = ref([])

let timerInterval = null
let shakeTimeout = null

const busy = computed(() => verifying.value || resending.value)
const isComplete = computed(() => otpDigits.value.every((d) => /^\d$/.test(d)))
const otpCode = computed(() => otpDigits.value.join(''))
const canResend = computed(() => !busy.value && (isExpired.value || resendCooldown.value <= 0))

const formattedTime = computed(() => {
  const total = Math.max(0, timeLeft.value)
  const minutes = Math.floor(total / 60)
  const seconds = total % 60
  return `${minutes}:${seconds.toString().padStart(2, '0')}`
})

const isUrgent = computed(() => !isExpired.value && timeLeft.value <= 30)

function resolveInitialSeconds(seconds, isoExpiresAt) {
  if (isoExpiresAt) {
    // Backend stores UTC LocalDateTime without a trailing 'Z'; treat naive ISO timestamps as UTC.
    const normalized = /[zZ]|[+-]\d{2}:\d{2}$/.test(isoExpiresAt) ? isoExpiresAt : `${isoExpiresAt}Z`
    const parsed = Date.parse(normalized)
    if (!Number.isNaN(parsed)) {
      const diff = Math.round((parsed - Date.now()) / 1000)
      if (diff > 0) return diff
    }
  }
  return Math.max(0, seconds || 0)
}

function startTimers(seconds, isoExpiresAt = null) {
  window.clearInterval(timerInterval)
  timeLeft.value = resolveInitialSeconds(seconds, isoExpiresAt)
  resendCooldown.value = Math.min(15, timeLeft.value)
  isExpired.value = timeLeft.value <= 0

  if (isExpired.value) return

  timerInterval = window.setInterval(() => {
    if (timeLeft.value > 0) {
      timeLeft.value -= 1
    }
    if (resendCooldown.value > 0) {
      resendCooldown.value -= 1
    }
    if (timeLeft.value <= 0) {
      isExpired.value = true
      resendCooldown.value = 0
      window.clearInterval(timerInterval)
    }
  }, 1000)
}

function triggerShake() {
  shakeError.value = false
  window.clearTimeout(shakeTimeout)
  nextTick(() => {
    shakeError.value = true
    shakeTimeout = window.setTimeout(() => {
      shakeError.value = false
    }, 450)
  })
}

function focusIndex(index) {
  nextTick(() => {
    inputRefs.value[index]?.focus()
    inputRefs.value[index]?.select?.()
  })
}

function clearDigits() {
  otpDigits.value = ['', '', '', '', '', '']
  focusIndex(0)
}

function handleInput(index, event) {
  const raw = (event.target.value || '').replace(/\D/g, '')
  if (!raw) {
    otpDigits.value[index] = ''
    return
  }

  // Handle fast typing or mobile autofill delivering multiple digits into one box
  if (raw.length > 1) {
    const chars = raw.slice(0, 6).split('')
    chars.forEach((char, offset) => {
      if (index + offset < 6) {
        otpDigits.value[index + offset] = char
      }
    })
    const nextIdx = Math.min(index + chars.length, 5)
    focusIndex(nextIdx)
    if (isComplete.value && !isExpired.value) {
      handleSubmit()
    }
    return
  }

  otpDigits.value[index] = raw
  errorMessage.value = ''

  if (index < 5) {
    focusIndex(index + 1)
  }

  if (isComplete.value && !isExpired.value) {
    handleSubmit()
  }
}

function handleKeydown(index, event) {
  if (event.key === 'Backspace') {
    if (otpDigits.value[index]) {
      otpDigits.value[index] = ''
    } else if (index > 0) {
      otpDigits.value[index - 1] = ''
      focusIndex(index - 1)
    }
    event.preventDefault()
  } else if (event.key === 'ArrowLeft' && index > 0) {
    focusIndex(index - 1)
    event.preventDefault()
  } else if (event.key === 'ArrowRight' && index < 5) {
    focusIndex(index + 1)
    event.preventDefault()
  } else if (event.key === 'Enter' && isComplete.value && !isExpired.value) {
    event.preventDefault()
    handleSubmit()
  }
}

function handlePaste(event) {
  event.preventDefault()
  const pasted = (event.clipboardData?.getData('text') || '').replace(/\D/g, '').slice(0, 6)
  if (!pasted) return

  pasted.split('').forEach((digit, idx) => {
    otpDigits.value[idx] = digit
  })
  for (let i = pasted.length; i < 6; i += 1) {
    otpDigits.value[i] = ''
  }

  errorMessage.value = ''
  focusIndex(Math.min(pasted.length, 5))

  if (pasted.length === 6 && !isExpired.value) {
    handleSubmit()
  }
}

async function handleSubmit() {
  if (!isComplete.value || isExpired.value || busy.value) return

  verifying.value = true
  errorMessage.value = ''
  statusMessage.value = ''

  try {
    const result = await authService.verifyOTP(props.email, otpCode.value)
    if (result.resetToken) {
      emit('otp-verified', {
        otp: otpCode.value,
        otpId: result.otpId,
        resetToken: result.resetToken,
      })
    } else {
      errorMessage.value = 'Could not verify the code. Please request a new one.'
      triggerShake()
      clearDigits()
    }
  } catch (error) {
    errorMessage.value = error.message || 'Invalid verification code. Please try again.'
    triggerShake()
    clearDigits()
  } finally {
    verifying.value = false
  }
}

async function handleResend() {
  if (!canResend.value) return

  resending.value = true
  errorMessage.value = ''
  statusMessage.value = ''

  try {
    const result = await authService.resendOTP(props.email)
    statusMessage.value = 'A new 6-digit verification code has been sent.'
    clearDigits()
    startTimers(result.expirySeconds || props.initialCountdown, result.expiresAt)
    emit('resent', result)
  } catch (error) {
    errorMessage.value = error.message || 'Could not resend the verification code. Please try again later.'
  } finally {
    resending.value = false
  }
}

watch(
  () => [props.initialCountdown, props.expiresAt],
  ([newSeconds, newExpiresAt]) => {
    startTimers(newSeconds, newExpiresAt)
  },
)

onMounted(() => {
  startTimers(props.initialCountdown, props.expiresAt)
  focusIndex(0)
})

onUnmounted(() => {
  window.clearInterval(timerInterval)
  window.clearTimeout(shakeTimeout)
})
</script>

<template>
  <div class="otp-panel">
    <div class="otp-timer-row">
      <div class="otp-timer-pill" :class="{ urgent: isUrgent, expired: isExpired }" role="timer" aria-live="off">
        <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 7v5l3 2" />
        </svg>
        <span v-if="isExpired">Code expired</span>
        <span v-else>Expires in <strong>{{ formattedTime }}</strong></span>
      </div>
    </div>

    <div v-if="statusMessage" class="otp-alert otp-alert--success" role="status">
      <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M20 6 9 17l-5-5" />
      </svg>
      <span>{{ statusMessage }}</span>
    </div>

    <div v-if="errorMessage" class="otp-alert otp-alert--error" role="alert">
      <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <circle cx="12" cy="12" r="9" />
        <path d="M12 8v4m0 4h.01" />
      </svg>
      <span>{{ errorMessage }}</span>
    </div>

    <div class="otp-digits" :class="{ shake: shakeError }" role="group" aria-label="6-digit verification code">
      <input
        v-for="(digit, index) in otpDigits"
        :key="index"
        :ref="(el) => (inputRefs[index] = el)"
        :value="digit"
        type="text"
        inputmode="numeric"
        maxlength="6"
        :autocomplete="index === 0 ? 'one-time-code' : 'off'"
        :aria-label="`Digit ${index + 1} of 6`"
        class="otp-box"
        :class="{ filled: digit !== '', invalid: Boolean(errorMessage) }"
        :disabled="isExpired || busy"
        @input="handleInput(index, $event)"
        @keydown="handleKeydown(index, $event)"
        @paste="handlePaste"
      />
    </div>

    <p class="otp-helper">
      Check your inbox (and spam/junk folder) for the code sent to <strong>{{ email }}</strong>.
    </p>

    <button
      type="button"
      class="otp-submit-btn"
      :disabled="!isComplete || isExpired || busy"
      @click="handleSubmit"
    >
      <span v-if="verifying" class="otp-spinner" aria-hidden="true"></span>
      <span>{{ verifying ? 'Verifying code…' : 'Verify code' }}</span>
    </button>

    <div class="otp-footer-actions">
      <span class="otp-resend-wrap">
        Didn't receive it?
        <button
          type="button"
          class="otp-link-btn"
          :disabled="!canResend"
          @click="handleResend"
        >
          <template v-if="resending">Sending…</template>
          <template v-else-if="isExpired || resendCooldown <= 0">Resend code</template>
          <template v-else>Resend in {{ resendCooldown }}s</template>
        </button>
      </span>

      <button type="button" class="otp-change-email-btn" :disabled="busy" @click="emit('back')">
        ← Change email
      </button>
    </div>
  </div>
</template>

<style scoped>
.otp-panel {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.otp-timer-row {
  display: flex;
  justify-content: center;
}

.otp-timer-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 14px;
  border-radius: 999px;
  background: #edf4fc;
  border: 1px solid #cce0f5;
  color: #0a468c;
  font: 500 12.5px 'DM Sans', sans-serif;
  transition: background-color 0.2s, border-color 0.2s, color 0.2s;
}

.otp-timer-pill strong {
  font-family: 'DM Mono', monospace;
  font-weight: 500;
  letter-spacing: 0.3px;
}

.otp-timer-pill.urgent {
  background: #fffbeb;
  border-color: #fde68a;
  color: #b45309;
}

.otp-timer-pill.expired {
  background: #fef2f2;
  border-color: #fecaca;
  color: #b91c1c;
}

.otp-alert {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  padding: 11px 13px;
  border-radius: 8px;
  font-size: 13px;
  line-height: 1.45;
}

.otp-alert svg {
  flex-shrink: 0;
  margin-top: 1px;
}

.otp-alert--success {
  background: #ecfdf5;
  border: 1px solid #bbf7d0;
  color: #166534;
}

.otp-alert--error {
  background: #fef2f2;
  border: 1px solid #fecaca;
  color: #991b1b;
}

.otp-digits {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
  max-width: 360px;
  width: 100%;
  margin: 4px auto 0;
}

.otp-digits.shake {
  animation: otp-shake 0.4s ease;
}

@keyframes otp-shake {
  0%, 100% { transform: translateX(0); }
  20%, 60% { transform: translateX(-6px); }
  40%, 80% { transform: translateX(6px); }
}

.otp-box {
  width: 100%;
  height: 58px;
  padding: 0;
  text-align: center;
  border: 1.5px solid #cbd5e1;
  border-radius: 10px;
  background: #f8fafc;
  color: #0f2744;
  font: 600 22px 'DM Mono', monospace;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, background-color 0.18s ease;
}

.otp-box:focus {
  outline: none;
  background: #ffffff;
  border-color: #0a468c;
  box-shadow: 0 0 0 3.5px rgba(10, 70, 140, 0.14);
}

.otp-box.filled {
  background: #ffffff;
  border-color: #1672c6;
}

.otp-box.invalid {
  border-color: #dc2626;
}

.otp-box:disabled {
  background: #f1f5f9;
  color: #94a3b8;
  border-color: #e2e8f0;
  cursor: not-allowed;
}

.otp-helper {
  margin: 0;
  text-align: center;
  color: #5a6e85;
  font-size: 12.5px;
  line-height: 1.55;
  word-break: break-word;
}

.otp-helper strong {
  color: #0f2744;
  font-weight: 600;
}

.otp-submit-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  width: 100%;
  padding: 13px 18px;
  border: 0;
  border-radius: 8px;
  background: #0a468c;
  color: #ffffff;
  font: 600 14px 'DM Sans', sans-serif;
  cursor: pointer;
  transition: background-color 0.2s ease, transform 0.15s ease, box-shadow 0.2s ease;
  box-shadow: 0 2px 6px rgba(10, 70, 140, 0.18);
}

.otp-submit-btn:hover:not(:disabled) {
  background: #062d5c;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(10, 70, 140, 0.24);
}

.otp-submit-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

.otp-spinner {
  width: 15px;
  height: 15px;
  border: 2px solid rgba(255, 255, 255, 0.35);
  border-top-color: #ffffff;
  border-radius: 50%;
  animation: otp-spin 0.7s linear infinite;
}

@keyframes otp-spin {
  to { transform: rotate(360deg); }
}

.otp-footer-actions {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding-top: 2px;
}

.otp-resend-wrap {
  font-size: 12.5px;
  color: #5a6e85;
}

.otp-link-btn {
  margin-left: 4px;
  padding: 0;
  border: 0;
  background: none;
  color: #0a468c;
  font: 600 12.5px 'DM Sans', sans-serif;
  cursor: pointer;
  text-decoration: none;
}

.otp-link-btn:hover:not(:disabled) {
  color: #1672c6;
  text-decoration: underline;
}

.otp-link-btn:disabled {
  color: #94a3b8;
  cursor: default;
  text-decoration: none;
}

.otp-change-email-btn {
  padding: 6px 10px;
  border: 0;
  border-radius: 6px;
  background: none;
  color: #5a6e85;
  font: 500 12.5px 'DM Sans', sans-serif;
  cursor: pointer;
  transition: color 0.15s ease, background-color 0.15s ease;
}

.otp-change-email-btn:hover:not(:disabled) {
  color: #0f2744;
  background: #f1f5f9;
}

@media (max-width: 480px) {
  .otp-digits {
    gap: 7px;
  }

  .otp-box {
    height: 50px;
    font-size: 20px;
    border-radius: 8px;
  }
}
</style>
