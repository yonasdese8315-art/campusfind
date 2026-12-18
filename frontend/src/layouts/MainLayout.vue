<script setup>
import { RouterView } from 'vue-router'
import Navbar from '../components/common/Navbar.vue'
import Footer from '../components/common/Footer.vue'
</script>

<template>
  <div class="app-shell">
    <Navbar />
    <main id="main-content" class="app-main">
      <RouterView />
    </main>
    <Footer />
  </div>
</template>

<style scoped>
.app-shell {
  --paper: #fff;
  --surface: #fff;
  --surface-soft: #eef3fa;
  --ink: #0f2744;
  --muted: #5a6e85;
  --text-subtle: #64788e;
  --line: #dbe4f0;
  --bdu-navy: #062d5c;
  --bdu-blue: #0a468c;
  --bdu-sky: #1672c6;
  --bdu-light: #e8f1fb;
  background: #fff;
  color: #0f2744;
}
</style>
