<script setup>
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const isAuth = computed(() => auth.isAuthenticated.value)

const steps = [
  { n: '01', title: 'Report it', text: 'Describe the item with category, location, and photos in minutes.' },
  { n: '02', title: 'Get matched', text: 'Browse reports or let the system surface potential item matches.' },
  { n: '03', title: 'Reclaim it', text: 'Submit ownership proof for officer review and collect your item.' },
]

const categories = [
  { icon: '📱', title: 'Electronics',      detail: 'Phones, laptops, chargers, earphones' },
  { icon: '🪪', title: 'Documents & IDs',  detail: 'Student cards, certificates, passbooks' },
  { icon: '🎒', title: 'Bags & Clothing',  detail: 'Backpacks, wallets, jackets, keys' },
  { icon: '📦', title: 'Other items',      detail: 'Bottles, stationery, sports gear & more' },
]
</script>

<template>
  <div class="home">

    <!-- ── HERO ─────────────────────────────────────── -->
    <section class="hero-wrap">
      <div class="hero">
        <div class="hero-copy">
          <div class="eyebrow"><span class="eyebrow-dot"></span> A little help goes a long way</div>
          <h1>Lost something?<br /><span>Let's bring it</span><br />back together.</h1>
          <p class="hero-intro">
            The centralized campus platform to report lost or found belongings,
            submit verified ownership claims, and coordinate safe handovers.
          </p>

          <div class="hero-actions">
            <RouterLink class="button" :to="isAuth ? '/report-item?type=LOST' : '/register'">
              {{ isAuth ? 'Report lost item' : 'Get started' }} <span>↗</span>
            </RouterLink>
            <RouterLink class="button button--light" to="/found-items">
              Browse found items <span>→</span>
            </RouterLink>
          </div>

          <!-- Logged-in shortcut bar -->
          <div v-if="isAuth" class="hero-shortcuts">
            <RouterLink to="/dashboard">My dashboard</RouterLink>
            <span class="sc-div">·</span>
            <RouterLink to="/my-claims">My claims</RouterLink>
            <span class="sc-div">·</span>
            <RouterLink to="/report-item">Report item</RouterLink>
          </div>

          <div v-else class="community-note">
            <div class="avatar-stack">
              <span>A</span><span>M</span><span>J</span>
            </div>
            <span>Find it. Report it. Reclaim it.</span>
          </div>
        </div>

        <div class="hero-art" aria-hidden="true">
          <div class="art-sun"></div>
          <div class="art-orbit orbit-one"></div>
          <div class="art-orbit orbit-two"></div>
          <div class="art-label label-top"><span class="label-dot"></span> FOUND ON CAMPUS <b>↗</b></div>
          <div class="backpack">
            <div class="bag-handle"></div>
            <div class="bag-pocket"><span></span></div>
            <div class="bag-seam"></div>
          </div>
          <div class="floating-card">
            <span class="mini-icon">✦</span>
            <div><b>It's a match!</b><small>Your item might be here</small></div>
            <span class="card-arrow">↗</span>
          </div>
          <div class="art-sticker">LOST<br />&amp; FOUND<br /><span>✳</span></div>
          <div class="art-label label-bottom">CAMPUS IS BETTER WHEN WE LOOK OUT FOR EACH OTHER</div>
        </div>

        <div class="hero-index">01 <span>/</span> 03</div>
      </div>

      <div class="trust-strip">
        <span>MADE FOR YOUR CAMPUS</span>
        <span class="trust-line"></span>
        <span>VERIFIED HANDOVER WORKFLOW</span>
        <span class="trust-line"></span>
        <span>THE GOOD FINDS ITS WAY BACK</span>
      </div>
    </section>

    <!-- ── CATEGORIES ─────────────────────────────── -->
    <section class="section browse-section">
      <div class="section-heading">
        <div>
          <div class="eyebrow eyebrow--dark">START YOUR SEARCH</div>
          <h2>What are you looking for?</h2>
        </div>
        <RouterLink class="text-link" to="/found-items">Browse all found items <span>↗</span></RouterLink>
      </div>
      <div class="category-grid">
        <RouterLink v-for="c in categories" :key="c.title" class="category-card" to="/found-items">
          <span class="category-icon">{{ c.icon }}</span>
          <span class="category-title">{{ c.title }}</span>
          <span class="category-detail">{{ c.detail }}</span>
          <span class="category-arrow">↗</span>
        </RouterLink>
      </div>
    </section>

    <!-- ── HOW IT WORKS ───────────────────────────── -->
    <section class="how-section">
      <div class="section how-inner">
        <div class="how-intro">
          <div class="eyebrow">SIMPLE AS ONE, TWO, THREE</div>
          <h2>Small steps.<br /><span>Big relief.</span></h2>
          <p>Traceable reporting, officer verification, and documented handovers for students, staff, and guests.</p>
          <RouterLink class="text-link" :to="isAuth ? '/report-item' : '/register'">
            {{ isAuth ? 'Make a report' : 'Get started' }} <span>↗</span>
          </RouterLink>
        </div>
        <div class="steps-list">
          <article v-for="s in steps" :key="s.n" class="step-card">
            <span class="step-number">{{ s.n }}</span>
            <div><h3>{{ s.title }}</h3><p>{{ s.text }}</p></div>
            <span class="step-symbol">↗</span>
          </article>
        </div>
      </div>
    </section>

    <!-- ── CTA ───────────────────────────────────── -->
    <section class="cta-section">
      <div class="cta-card">
        <div class="cta-spark">✳</div>
        <div>
          <div class="eyebrow">IT TAKES A CAMPUS</div>
          <h2>Someone out there<br />can help.</h2>
          <p>Make a report and give your item the best chance of coming home.</p>
        </div>
        <div class="cta-actions">
          <RouterLink class="button button--cream" :to="isAuth ? '/report-item' : '/register'">
            {{ isAuth ? 'Make a report' : 'Join CampusFind' }} <span>↗</span>
          </RouterLink>
          <RouterLink v-if="!isAuth" class="cta-login-link" to="/login">
            Already have an account? Log in
          </RouterLink>
        </div>
        <span class="cta-deco">C</span>
      </div>
    </section>

  </div>
</template>

<style scoped>
/* Shortcut bar shown when logged in */
.hero-shortcuts {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 24px;
  padding: 12px 16px;
  background: #fff;
  border: 1px solid #e7e6dd;
  border-radius: 8px;
  width: fit-content;
}
.hero-shortcuts a {
  font-size: 12px;
  font-weight: 700;
  color: #315f4d;
  text-decoration: none;
}
.hero-shortcuts a:hover { text-decoration: underline; }
.sc-div { color: #c5cac0; font-size: 14px; }

/* CTA actions stacking */
.cta-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 12px;
  z-index: 1;
}
.cta-login-link {
  font-size: 12px;
  color: #d5e477;
  text-decoration: none;
  font-weight: 600;
}
.cta-login-link:hover { text-decoration: underline; }

@media (max-width: 600px) {
  .hero-shortcuts { flex-wrap: wrap; }
}
</style>
