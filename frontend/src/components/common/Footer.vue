<script setup>
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const currentYear = new Date().getFullYear()
</script>

<template>
  <footer class="site-footer">
    <div class="site-footer__inner">
      <div class="site-footer__top">
        <RouterLink
            class="site-footer__brand"
            to="/"
            aria-label="CampusFind home"
        >
          <span class="site-footer__logo" aria-hidden="true">CF</span>
          <span class="site-footer__brand-lockup">
            <span class="site-footer__brand-name">CampusFind</span>
            <small>BDU POLYTECHNIC</small>
          </span>
        </RouterLink>

        <div class="site-footer__identity">
          <p class="site-footer__tagline">A campus community that looks out for what matters.</p>
          <strong>Bahir Dar University · Polytechnic Campus</strong>
        </div>

        <div class="site-footer__workflow" aria-label="CampusFind process">
          <span>REPORT</span><i></i><span>VERIFY</span><i></i><span>RETURN</span>
        </div>
      </div>

      <nav class="site-footer__navigation" aria-label="Footer navigation">
        <section class="site-footer__nav-group">
          <h2>Explore</h2>
          <RouterLink to="/">Home</RouterLink>
          <RouterLink to="/#about">About</RouterLink>
          <RouterLink to="/#how-it-works">How it works</RouterLink>
          <RouterLink to="/found-items">Found items</RouterLink>
          <RouterLink to="/lost-items">Lost items</RouterLink>
          <RouterLink to="/#faq">FAQs</RouterLink>
          <RouterLink :to="{ name: 'Contact' }">Contact</RouterLink>
        </section>

        <section class="site-footer__nav-group">
          <h2>CampusFind</h2>
          <template v-if="auth.isAuthenticated.value">
            <RouterLink to="/dashboard">Dashboard</RouterLink>
            <RouterLink to="/report-item?type=LOST">Report lost item</RouterLink>
            <RouterLink to="/report-item?type=FOUND">Report found item</RouterLink>
            <RouterLink to="/my-reports">My reports</RouterLink>
            <RouterLink to="/my-claims">My claims</RouterLink>
            <RouterLink to="/messages">Messages</RouterLink>
            <RouterLink to="/notifications">Notifications</RouterLink>
            <RouterLink to="/profile">Profile &amp; security</RouterLink>
          </template>
          <template v-else>
            <RouterLink to="/login">Log in</RouterLink>
            <RouterLink to="/register">Create an account</RouterLink>
          </template>
        </section>

        <section v-if="auth.isWorkspaceUser.value" class="site-footer__nav-group">
          <h2>Officer workspace</h2>
          <RouterLink to="/admin">Overview</RouterLink>
          <RouterLink to="/admin/items">Item reports</RouterLink>
          <RouterLink to="/admin/claims">Claims review</RouterLink>
          <RouterLink to="/admin/handovers">Handovers</RouterLink>
          <template v-if="auth.isAdmin.value">
            <RouterLink to="/admin/users">Users &amp; roles</RouterLink>
            <RouterLink to="/admin/catalog">Categories &amp; locations</RouterLink>
            <RouterLink to="/admin/audit-logs">Audit logs</RouterLink>
          </template>
        </section>
      </nav>

      <div class="site-footer__contact-details" aria-label="CampusFind contact details">
        <a href="tel:+251976521278">Call: 0976521278</a>
        <a href="https://wa.me/251976521278" target="_blank" rel="noopener noreferrer">
          WhatsApp: 0976521278
        </a>
        <a href="https://t.me/jo8315" target="_blank" rel="noopener noreferrer">Telegram: @jo8315</a>
        <a href="mailto:adisu@gmail.com">Gmail: adisu@gmail.com</a>
      </div>

      <div class="site-footer__bottom">
        <p>© {{ currentYear }} CampusFind</p>
        <p>Made for BDU Polytechnic Campus</p>
        <RouterLink :to="{ name: 'Contact' }" class="site-footer__contact">Contact page</RouterLink>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.site-footer {
  position: relative;
  margin-top: auto;
  border-top: 3px solid var(--bdu-gold);
  background: var(--bdu-navy);
  color: #e6effa;
}

.site-footer__inner {
  width: calc(100% - 64px);
  max-width: 1180px;
  margin: auto;
}

.site-footer__top {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  align-items: center;
  gap: 1.5rem;
  padding: 1.7rem 0;
}

.site-footer__brand {
  display: flex;
  align-items: center;
  gap: 11px;
  color: #fff;
  text-decoration: none;
}

.site-footer__logo {
  display: grid;
  width: 40px;
  height: 40px;
  place-items: center;
  border: 1px solid rgba(255,255,255,.22);
  border-radius: 12px;
  background: linear-gradient(135deg, var(--bdu-blue), #0a568f);
  color: var(--bdu-gold);
  font: 800 11px Manrope,sans-serif;
  letter-spacing: -.04em;
  box-shadow: 0 5px 13px rgba(0,61,122,.18);
}

.site-footer__brand-lockup { display: grid; gap: 3px; }
.site-footer__brand-name {
  font: 800 15px Manrope,sans-serif;
  letter-spacing: -.03em;
}
.site-footer__brand-lockup small { color: #b7cbe2; font: 700 8px 'DM Mono',monospace; letter-spacing: .11em; }

.site-footer__identity { text-align: center; }
.site-footer__tagline {
  margin: 0 0 6px;
  color: #c0d2e6;
  font-size: 10px;
  text-align: center;
  line-height: 1.5;
}

.site-footer__identity strong {
  color: var(--bdu-gold);
  font: 800 9px 'DM Mono',monospace;
  letter-spacing: .05em;
  text-transform: uppercase;
}

.site-footer__workflow {
  display: flex;
  align-items: center;
  gap: 8px;
  justify-self: end;
  color: #c0d2e6;
  font: 700 8px 'DM Mono',monospace;
  letter-spacing: .09em;
}
.site-footer__workflow i {
  width: 16px;
  height: 1px;
  background: linear-gradient(90deg, var(--bdu-blue), var(--bdu-gold));
}

.site-footer__contact-details {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 12px 28px;
  padding: 0 0 18px;
  color: #c0d2e6;
  font-size: 11px;
}

.site-footer__navigation {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 28px;
  padding: 20px 0 24px;
  border-top: 1px solid rgba(255, 255, 255, .14);
}

.site-footer__nav-group {
  display: grid;
  align-content: start;
  justify-items: start;
  gap: 9px;
}

.site-footer__nav-group h2 {
  margin: 0 0 3px;
  color: var(--bdu-gold);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: .1em;
  text-transform: uppercase;
}

.site-footer__nav-group a {
  color: #d0deed;
  font-size: 11px;
  text-decoration: none;
}

.site-footer__nav-group a:hover {
  color: var(--bdu-gold);
}

.site-footer__contact-details a {
  color: #fff;
  font-weight: 700;
  text-decoration: none;
}

.site-footer__contact-details a:hover {
  color: var(--bdu-gold);
}

.site-footer__bottom {
  display: flex;
  justify-content: space-between;
  padding: 13px 0;
  border-top: 1px solid rgba(255, 255, 255, .18);
  color: #b7cbe2;
  font-size: 9px;
  letter-spacing: .02em;
}

.site-footer__bottom p {
  margin: 0;
}

.site-footer__contact {
  color: #e6effa;
  font-size: 9px;
  font-weight: 700;
  text-decoration: none;
}

.site-footer__contact:hover {
  color: var(--bdu-gold);
}

@media (max-width: 600px) {
  .site-footer__inner {
    width: calc(100% - 40px);
  }

  .site-footer__top {
    grid-template-columns: 1fr;
    justify-items: center;
    gap: 14px;
    padding: 25px 0;
  }

  .site-footer__workflow { justify-self: center; }

  .site-footer__bottom {
    flex-direction: column;
    align-items: center;
    gap: 7px;
    text-align: center;
  }

  .site-footer__navigation {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 24px 16px;
  }
}

@media (max-width: 380px) {
  .site-footer__navigation {
    grid-template-columns: 1fr;
  }
}
</style>
