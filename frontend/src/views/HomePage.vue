<template>
  <div class="home-page">
    <!-- Header -->
    <header class="header">
      <div class="container">
        <div class="header-wrapper">
          <!-- Brand -->
          <RouterLink to="/" class="brand" @click="closeMenu">
            <img :src="'/bdu-poly-logo.png'" alt="BDU Logo" class="logo" />
            <div class="brand-text">
              <div class="brand-title">Campusfind</div>
              <div class="brand-subtitle">Bahir Dar University</div>
            </div>
          </RouterLink>

          <!-- Hamburger Menu Toggle -->
          <button
            class="hamburger"
            type="button"
            :aria-expanded="menuOpen"
            aria-label="Toggle menu"
            @click="toggleMenu"
          >
            <span class="hamburger-line" :class="{ 'open': menuOpen }"></span>
            <span class="hamburger-line" :class="{ 'open': menuOpen }"></span>
            <span class="hamburger-line" :class="{ 'open': menuOpen }"></span>
          </button>
        </div>

        <!-- Action Buttons Below Header -->
        <div class="action-buttons">
          <RouterLink to="/login" class="btn btn-login" @click="closeMenu">Login</RouterLink>
          <RouterLink to="/report-item" class="btn btn-report" @click="closeMenu">Report Item</RouterLink>
        </div>

        <!-- Mobile Navigation Menu -->
        <nav class="mobile-nav" :class="{ 'mobile-nav--open': menuOpen }">
          <RouterLink to="/" class="nav-link" @click="closeMenu">Home</RouterLink>
          <RouterLink to="/about" class="nav-link" @click="closeMenu">About</RouterLink>
          <RouterLink to="/how-it-works" class="nav-link" @click="closeMenu">How It Works</RouterLink>
          <RouterLink to="/browse" class="nav-link" @click="closeMenu">Browse Items</RouterLink>
          <RouterLink to="/faq" class="nav-link" @click="closeMenu">FAQ</RouterLink>
          <RouterLink to="/contact" class="nav-link" @click="closeMenu">Contact</RouterLink>
        </nav>
      </div>
    </header>

    <!-- Hero Section -->
    <main>
      <section class="hero">
        <div class="container">
          <div class="hero-content">
            <p class="hero-label">BAHIR DAR UNIVERSITY · POLYTECHNIC CAMPUS</p>
            <h1 class="hero-title">
              Lost and Found<br />
              <span class="hero-title-highlight">Management System</span>
            </h1>
            <p class="hero-subtitle">Report. Find. Reclaim.</p>
            <p class="hero-description">
              A trusted platform to report lost items, find found items, and recover belongings across our university community.
            </p>
          </div>
        </div>
      </section>

      <!-- Features Section -->
      <section class="features">
        <div class="container">
          <h2 class="section-title">How It Works</h2>
          <div class="features-grid">
            <div class="feature-card">
              <div class="feature-icon">📋</div>
              <h3>Report Lost Item</h3>
              <p>Tell the campus community what is missing.</p>
            </div>
            <div class="feature-card">
              <div class="feature-icon">🔍</div>
              <h3>Find an Item</h3>
              <p>Search recent found-item reports.</p>
            </div>
            <div class="feature-card">
              <div class="feature-icon">✓</div>
              <h3>Claim an Item</h3>
              <p>Submit ownership details for officer review.</p>
            </div>
            <div class="feature-card">
              <div class="feature-icon">🔒</div>
              <h3>Safe and Secure</h3>
              <p>Verified claims and documented handovers.</p>
            </div>
          </div>
        </div>
      </section>

      <!-- Recent Items -->
      <section class="recent-items">
        <div class="container">
          <h2 class="section-title">Recently Reported Items</h2>
          <div class="items-grid">
            <p class="empty-state">No items to display yet. Items will appear here once reported.</p>
          </div>
        </div>
      </section>
    </main>

    <!-- Footer -->
    <footer class="footer">
      <div class="container">
        <div class="footer-content">
          <div class="footer-brand">
            <img :src="'/bdu-poly-logo.png'" alt="BDU Logo" class="footer-logo" />
            <div>
              <div class="footer-brand-title">Bahir Dar University</div>
              <div class="footer-brand-subtitle">Campusfind - Lost and Found System</div>
            </div>
          </div>
          <div class="footer-links">
            <RouterLink to="/about">About</RouterLink>
            <RouterLink to="/contact">Contact</RouterLink>
            <RouterLink to="/faq">FAQ</RouterLink>
          </div>
        </div>
        <div class="footer-bottom">
          <p>© {{ currentYear }} Bahir Dar University. All rights reserved.</p>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { RouterLink } from 'vue-router'

const menuOpen = ref(false)
const currentYear = new Date().getFullYear()

const toggleMenu = () => {
  menuOpen.value = !menuOpen.value
  if (menuOpen.value) {
    document.body.style.overflow = 'hidden'
  } else {
    document.body.style.overflow = ''
  }
}

const closeMenu = () => {
  menuOpen.value = false
  document.body.style.overflow = ''
}

const handleResize = () => {
  if (window.innerWidth > 768 && menuOpen.value) {
    closeMenu()
  }
}

const handleEscape = (e) => {
  if (e.key === 'Escape' && menuOpen.value) {
    closeMenu()
  }
}

onMounted(() => {
  window.addEventListener('resize', handleResize)
  window.addEventListener('keydown', handleEscape)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  window.removeEventListener('keydown', handleEscape)
  document.body.style.overflow = ''
})
</script>

<style scoped>
/* CSS Variables */
.home-page {
  --bdu-navy: #003366;
  --bdu-gold: #ffc107;
  --bdu-dark: #002244;
  --text-dark: #333;
  --text-muted: #666;
  --bg-light: #f5f5f5;
  --bg-white: #ffffff;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
  color: var(--text-dark);
  line-height: 1.6;
}

.container {
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 20px;
}

/* ====== HEADER ====== */
.header {
  background: var(--bg-white);
  border-bottom: 1px solid #e0e0e0;
  position: sticky;
  top: 0;
  z-index: 100;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

.header-wrapper {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 0;
}

/* Brand */
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  text-decoration: none;
  color: var(--text-dark);
}

.logo {
  width: 50px;
  height: 50px;
  object-fit: contain;
}

.brand-text {
  display: flex;
  flex-direction: column;
}

.brand-title {
  font-size: 18px;
  font-weight: 700;
  color: var(--bdu-navy);
  line-height: 1.2;
}

.brand-subtitle {
  font-size: 11px;
  color: var(--text-muted);
  line-height: 1.2;
}

/* Hamburger Menu - Hidden by default, shown on mobile */
.hamburger {
  display: none; /* Hidden on desktop/laptop */
  flex-direction: column;
  justify-content: space-around;
  width: 30px;
  height: 25px;
  background: transparent;
  border: none;
  cursor: pointer;
  padding: 0;
  z-index: 101;
}

.hamburger-line {
  width: 100%;
  height: 3px;
  background-color: var(--bdu-navy);
  border-radius: 2px;
  transition: all 0.3s ease;
  transform-origin: center;
}

/* Hamburger animation to X */
.hamburger-line.open:nth-child(1) {
  transform: translateY(8px) rotate(45deg);
}

.hamburger-line.open:nth-child(2) {
  opacity: 0;
  transform: scaleX(0);
}

.hamburger-line.open:nth-child(3) {
  transform: translateY(-8px) rotate(-45deg);
}

/* Action Buttons Below Header */
.action-buttons {
  display: flex;
  gap: 10px;
  padding: 10px 0 15px;
}

.btn {
  padding: 10px 24px;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
  transition: all 0.3s ease;
  display: inline-block;
  text-align: center;
}

.btn-login {
  background-color: var(--bdu-navy);
  color: white;
}

.btn-login:hover {
  background-color: var(--bdu-dark);
}

.btn-report {
  background-color: var(--bdu-gold);
  color: var(--bdu-dark);
}

.btn-report:hover {
  background-color: #e6a800;
}

/* Mobile Navigation - Hidden by default */
.mobile-nav {
  display: none;
}

/* ====== HERO SECTION ====== */
.hero {
  background-image: linear-gradient(rgba(0, 51, 102, 0.75), rgba(0, 51, 102, 0.75)), 
                    url('/campus/aerial-view.jpg');
  background-size: cover;
  background-position: center;
  color: white;
  padding: 80px 0;
  min-height: 500px;
  display: flex;
  align-items: center;
}

.hero-content {
  max-width: 700px;
}

.hero-label {
  color: var(--bdu-gold);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 1.5px;
  text-transform: uppercase;
  margin-bottom: 20px;
}

.hero-title {
  font-size: 56px;
  font-weight: 800;
  line-height: 1.1;
  margin-bottom: 20px;
  color: white;
}

.hero-title-highlight {
  color: var(--bdu-gold);
}

.hero-subtitle {
  font-size: 24px;
  font-weight: 600;
  margin-bottom: 15px;
}

.hero-description {
  font-size: 16px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.95);
  max-width: 600px;
}

/* ====== FEATURES SECTION ====== */
.features {
  padding: 60px 0;
  background: var(--bg-white);
}

.section-title {
  font-size: 32px;
  font-weight: 700;
  color: var(--bdu-navy);
  margin-bottom: 40px;
  text-align: center;
}

.features-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

.feature-card {
  background: white;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  padding: 30px 20px;
  text-align: center;
  transition: all 0.3s ease;
}

.feature-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transform: translateY(-5px);
}

.feature-icon {
  font-size: 48px;
  margin-bottom: 15px;
}

.feature-card h3 {
  font-size: 18px;
  font-weight: 600;
  color: var(--bdu-navy);
  margin-bottom: 10px;
}

.feature-card p {
  font-size: 14px;
  color: var(--text-muted);
  line-height: 1.5;
}

/* ====== RECENT ITEMS SECTION ====== */
.recent-items {
  padding: 60px 0;
  background: var(--bg-light);
}

.items-grid {
  margin-top: 30px;
}

.empty-state {
  text-align: center;
  color: var(--text-muted);
  font-size: 16px;
  padding: 40px 20px;
}

/* ====== FOOTER ====== */
.footer {
  background: var(--bdu-dark);
  color: white;
  padding: 40px 0 20px;
}

.footer-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding-bottom: 30px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.footer-brand {
  display: flex;
  align-items: center;
  gap: 15px;
}

.footer-logo {
  width: 50px;
  height: 50px;
  object-fit: contain;
}

.footer-brand-title {
  font-size: 16px;
  font-weight: 700;
  color: white;
}

.footer-brand-subtitle {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
}

.footer-links {
  display: flex;
  gap: 25px;
}

.footer-links a {
  color: rgba(255, 255, 255, 0.8);
  text-decoration: none;
  font-size: 14px;
  transition: color 0.3s ease;
}

.footer-links a:hover {
  color: var(--bdu-gold);
}

.footer-bottom {
  text-align: center;
}

.footer-bottom p {
  margin: 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
}

/* ====== RESPONSIVE - MOBILE & TABLET (≤768px) ====== */
@media (max-width: 768px) {
  /* Show hamburger menu on mobile */
  .hamburger {
    display: flex;
  }

  /* Show mobile navigation when menu is open */
  .mobile-nav {
    display: none;
    position: fixed;
    top: 80px;
    left: 0;
    right: 0;
    bottom: 0;
    background: white;
    flex-direction: column;
    padding: 20px;
    overflow-y: auto;
    z-index: 99;
    box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  }

  .mobile-nav--open {
    display: flex;
  }

  .nav-link {
    padding: 15px 20px;
    color: var(--text-dark);
    text-decoration: none;
    font-size: 16px;
    font-weight: 500;
    border-bottom: 1px solid #e0e0e0;
    transition: all 0.3s ease;
  }

  .nav-link:hover,
  .nav-link.router-link-active {
    color: var(--bdu-navy);
    background: var(--bg-light);
    border-left: 4px solid var(--bdu-gold);
  }

  /* Adjust hero for mobile */
  .hero {
    padding: 60px 0;
    min-height: 400px;
  }

  .hero-title {
    font-size: 36px;
  }

  .hero-subtitle {
    font-size: 20px;
  }

  .hero-description {
    font-size: 14px;
  }

  /* Features grid - 2 columns on mobile */
  .features-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 15px;
  }

  .feature-card {
    padding: 20px 15px;
  }

  .feature-icon {
    font-size: 36px;
  }

  .feature-card h3 {
    font-size: 16px;
  }

  /* Footer adjustments */
  .footer-content {
    flex-direction: column;
    gap: 20px;
    text-align: center;
  }

  .footer-links {
    flex-direction: column;
    gap: 10px;
  }
}

/* ====== TABLET (769px - 1024px) ====== */
@media (min-width: 769px) and (max-width: 1024px) {
  /* Keep full horizontal navigation on tablet */
  .hamburger {
    display: none; /* Keep hamburger hidden */
  }

  .features-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

/* ====== DESKTOP (> 1024px) ====== */
@media (min-width: 1025px) {
  /* Hamburger always hidden on desktop */
  .hamburger {
    display: none;
  }
}
</style>
