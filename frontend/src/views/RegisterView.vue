<script setup>
import { reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const localError = ref('')
const success = ref('')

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

async function submit() {
  auth.clearError()
  localError.value = ''
  success.value = ''

  if (form.password !== form.confirmPassword) {
    localError.value = 'Your passwords do not match.'
    return
  }

  try {
    await auth.register({
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      phone: form.phone.trim() || null,
      userType: form.userType,
      password: form.password,
    })
    try {
      sessionStorage.setItem('campusfind.registered-email', form.email.trim())
    } catch {
      // The login form still works if browser storage is unavailable.
    }
    success.value = 'Your account has been created with the USER role. You can now log in.'
    await router.push({ name: 'Login', query: { registered: '1' } })
  } catch {
    // Store exposes the error message.
  }
}
</script>

<template>
  <section class="auth-page">
    <p class="auth-eyebrow">JOIN YOUR CAMPUS COMMUNITY</p>
    <h1>Create your account</h1>
    <p class="auth-intro">
      Register to report lost or found belongings, submit ownership claims, and receive status alerts.
    </p>

    <form @submit.prevent="submit">
      <label>
        Full name <span>*</span>
        <input
          v-model.trim="form.fullName"
          type="text"
          autocomplete="name"
          required
          minlength="2"
          maxlength="100"
          placeholder="Your full name"
        />
      </label>

      <label>
        Email address <span>*</span>
        <input
          v-model.trim="form.email"
          name="email"
          type="email"
          autocomplete="email"
          required
          maxlength="254"
          placeholder="you@university.edu"
        />
      </label>

      <label>
        Phone number <small>(recommended for item return)</small>
        <input
          v-model.trim="form.phone"
          type="tel"
          autocomplete="tel"
          maxlength="20"
          placeholder="+251 9XX XXX XXX"
        />
      </label>

      <label>
        Campus affiliation (User type) <span>*</span>
        <select v-model="form.userType" required>
          <option v-for="option in userTypes" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </select>
      </label>

      <label>
        Password <span>*</span>
        <input
          v-model="form.password"
          name="password"
          type="password"
          autocomplete="new-password"
          required
          minlength="8"
          maxlength="72"
          placeholder="At least 8 characters"
        />
      </label>

      <label>
        Confirm password <span>*</span>
        <input
          v-model="form.confirmPassword"
          type="password"
          autocomplete="new-password"
          required
          minlength="8"
          maxlength="72"
          placeholder="Enter your password again"
        />
      </label>

      <p v-if="localError || auth.error.value" class="form-error" role="alert">
        {{ localError || auth.error.value }}
      </p>
      <p v-if="success" class="form-success" role="status">{{ success }}</p>

      <button class="button" type="submit" :disabled="auth.loading.value">
        {{ auth.loading.value ? 'Creating account…' : 'Create account' }} <span>↗</span>
      </button>
    </form>

    <p class="auth-switch">
      Already have an account? <RouterLink to="/login">Log in</RouterLink>
    </p>
  </section>
</template>

<style scoped>
.auth-page {
  max-width: 490px;
  margin: 50px auto;
  padding: 34px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-top: 4px solid var(--bdu-blue);
  border-radius: 14px;
  box-shadow: var(--shadow-md);
}
.auth-eyebrow {
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
  color: var(--bdu-sky);
}
.auth-page h1 {
  margin: 8px 0;
  color: var(--ink);
  font: 800 26px Manrope, sans-serif;
}
.auth-intro {
  color: var(--muted);
  font-size: 13px;
  line-height: 1.6;
}
.auth-page form {
  margin-top: 22px;
}
.auth-page label {
  display: grid;
  gap: 7px;
  margin: 15px 0;
  color: var(--ink);
  font-size: 12px;
  font-weight: 700;
}
.auth-page label span {
  color: #b42318;
}
.auth-page label small {
  color: var(--muted);
  font-weight: 400;
}
.auth-page input,
.auth-page select {
  width: 100%;
  padding: 11px 12px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--ink);
  font: 400 13px 'DM Sans', sans-serif;
}
.auth-page input:focus,
.auth-page select:focus {
  outline: 2px solid rgba(10, 70, 140, 0.2);
  border-color: var(--bdu-blue);
}
.auth-page .button {
  width: 100%;
  margin-top: 10px;
}
.auth-page .button:disabled {
  opacity: 0.6;
  cursor: wait;
}
.form-error {
  color: #b42318;
  font-size: 12px;
}
.form-success {
  color: var(--bdu-blue);
  font-size: 12px;
}
.auth-switch {
  margin-top: 20px;
  color: var(--muted);
  font-size: 12px;
}
.auth-switch a {
  color: var(--bdu-blue);
  font-weight: 700;
}
@media (max-width: 540px) {
  .auth-page {
    margin: 35px 20px;
    padding: 24px;
  }
}
</style>
