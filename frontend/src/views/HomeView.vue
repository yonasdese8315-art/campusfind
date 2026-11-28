```vue
<template>
  <div class="home-page">
    <section class="hero">
      <h1>Welcome to CampusFind</h1>

      <p>
        Helping our university community reconnect with
        lost belongings and return found items.
      </p>

      <div class="hero-buttons">
        <RouterLink to="/login" class="btn primary">
          Report Lost Item
        </RouterLink>

        <RouterLink to="/login" class="btn secondary">
          Report Found Item
        </RouterLink>
      </div>
    </section>

    <section class="features">
      <h2>How CampusFind Works</h2>

      <div class="feature-list">
        <div class="feature">
          <h3>Report Lost Items</h3>
          <p>Report belongings you have lost on campus.</p>
        </div>

        <div class="feature">
          <h3>Report Found Items</h3>
          <p>Help others recover their missing belongings.</p>
        </div>

        <div class="feature">
          <h3>Claim Your Items</h3>
          <p>Submit a claim to recover your belongings.</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { RouterLink } from 'vue-router'
</script>