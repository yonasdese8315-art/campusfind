<script setup>
import { reactive } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
let registeredEmail = ''
try {
  registeredEmail = sessionStorage.getItem('campusfind.registered-email') || ''
  sessionStorage.removeItem('campusfind.registered-email')
} catch {
  // Browser storage may be unavailable; users can still enter their email.
}
const form = reactive({ email: registeredEmail, password: '' })

async function submit() {
  auth.clearError()
  try {
    await auth.login({ email: form.email.trim(), password: form.password })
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
  <section class="auth-page">
    <div class="auth-header">
      <img src="/images/bdu-seal.jpg" alt="Bahir Dar University Seal" class="auth-seal" />
      <div>
        <p class="auth-eyebrow">BDU LOST &amp; FOUND</p>
        <h1>Log in to your account</h1>
      </div>
    </div>
    <p class="auth-intro">Sign in to manage your reports, claims, and notifications.</p>

    <p v-if="route.query.registered === '1'" class="form-success" role="status">
      Account created! Please log in with your email and password.
    </p>

    <form @submit.prevent="submit">
      <label>
        Email address
        <input
          v-model.trim="form.email"
          name="email"
          type="email"
          autocomplete="email"
          required
          placeholder="you@university.edu"
        />
      </label>
      <label>
        Password
        <input
          v-model="form.password"
          name="password"
          type="password"
          autocomplete="current-password"
          required
          placeholder="Your password"
        />
      </label>
      <p v-if="auth.error.value" class="form-error" role="alert">{{ auth.error.value }}</p>
      <button class="button" type="submit" :disabled="auth.loading.value">
        {{ auth.loading.value ? 'Logging in…' : 'Log in' }} <span>↗</span>
      </button>
    </form>

    <p class="auth-switch">
      New to CampusFind? <RouterLink to="/register">Create an account</RouterLink>
    </p>
  </section>
</template>

<style scoped>
:global(:root.dark-mode),
:global(body) {
  background-color: #fff !important;
}

.auth-page {
  max-width: 470px;
  margin: 56px auto;
  padding: 34px;
  background: #fff;
  color: #0f2744;
  border: 1px solid #dbe4f0;
  border-top: 4px solid #0a468c;
  border-radius: 14px;
  box-shadow: var(--shadow-md);
}
.auth-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 10px;
}
.auth-seal {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid var(--line);
  flex-shrink: 0;
}
.auth-eyebrow {
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
  color: var(--bdu-sky);
  margin: 0 0 4px;
}
.auth-page h1 {
  margin: 0;
  color: #0f2744;
  font: 800 24px Manrope, sans-serif;
}
.auth-intro {
  color: #5a6e85;
  font-size: 13px;
}
.auth-page form {
  margin-top: 22px;
}
.auth-page label {
  display: grid;
  gap: 7px;
  margin: 16px 0;
  color: #0f2744;
  font-size: 12px;
  font-weight: 700;
}
.auth-page input {
  width: 100%;
  padding: 12px;
  border: 1px solid #cbd8e6;
  border-radius: 8px;
  background: #fff;
  color: #0f2744;
  font: 400 13px 'DM Sans', sans-serif;
}
.auth-page .button {
  width: 100%;
  margin-top: 8px;
  background: #0a468c;
}
.auth-page .button:hover {
  background: #062d5c;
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
  margin-top: 14px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #e8f1fb;
  color: var(--bdu-navy);
  font-size: 12px;
}
.auth-switch {
  margin-top: 20px;
  color: #5a6e85;
  font-size: 12px;
}
.auth-switch a {
  color: #0a468c;
  font-weight: 700;
}
@media (max-width: 540px) {
  .auth-page {
    margin: 40px 20px;
    padding: 25px;
  }
}
</style>
