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
