<template>
  <div class="auth-page">
    <h2>Login to CampusFind</h2>

    <form>
      <div class="form-group">
        <label>Email Address</label>
        <input type="email" placeholder="Enter your email" required />
      </div>

      <div class="form-group">
        <label>Password</label>
        <input type="password" placeholder="Enter your password" required />
      </div>

      <button type="submit">Login</button>
    </form>

    <p>
      Don't have an account?
      <RouterLink to="/register">Register here</RouterLink>
    </p>
  </div>
</template>

<script setup>
import { RouterLink } from 'vue-router'
</script>