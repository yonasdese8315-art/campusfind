<script setup>
import { reactive } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
const form = reactive({ email: '', password: '' })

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
    <p class="auth-eyebrow">WELCOME BACK</p>
    <h1>Log in to CampusFind</h1>
    <p class="auth-intro">Sign in to manage your reports, claims, and notifications.</p>

    <p v-if="route.query.registered === '1'" class="form-success" role="status">
      Account created! Please log in with your email and password.
    </p>

    <form @submit.prevent="submit">
      <label>
        Email address
        <input
          v-model.trim="form.email"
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
.auth-page {
  max-width: 470px;
  margin: 70px auto;
  padding: 36px;
  background: #fff;
  border: 1px solid #e7e7df;
  border-radius: 8px;
}
.auth-eyebrow {
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
  color: #829064;
}
.auth-page h1 {
  margin: 10px 0;
  color: #20332d;
  font: 700 29px Manrope, sans-serif;
}
.auth-intro {
  color: #77817b;
  font-size: 13px;
}
.auth-page form {
  margin-top: 24px;
}
.auth-page label {
  display: grid;
  gap: 7px;
  margin: 17px 0;
  color: #34453b;
  font-size: 12px;
  font-weight: 700;
}
.auth-page input {
  width: 100%;
  padding: 12px;
  border: 1px solid #e0e3da;
  border-radius: 5px;
  font: 400 13px 'DM Sans', sans-serif;
}
.auth-page .button {
  width: 100%;
  margin-top: 8px;
}
.auth-page .button:disabled {
  opacity: 0.6;
  cursor: wait;
}
.form-error {
  color: #a44337;
  font-size: 12px;
}
.form-success {
  margin-top: 14px;
  padding: 10px 12px;
  border-radius: 6px;
  background: #e7f3e9;
  color: #315f4d;
  font-size: 12px;
}
.auth-switch {
  margin-top: 20px;
  color: #77817b;
  font-size: 12px;
}
.auth-switch a {
  color: #315f4d;
  font-weight: 700;
}
@media (max-width: 540px) {
  .auth-page {
    margin: 40px 20px;
    padding: 25px;
  }
}
</style>
