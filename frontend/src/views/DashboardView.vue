<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import notificationService from '../services/notificationService'
import itemService from '../services/itemService'
import claimService from '../services/claimService'

const auth = useAuthStore()
const unread = ref(0)
const myItemsCount = ref('—')
const myClaimsCount = ref('—')
const loading = ref(true)

const categories = [
  { id: 1, name: 'Electronics',  icon: 'electronics', color: '#e8f0fb', iconBg: '#d0e2f7', desc: 'Phones, laptops, chargers' },
  { id: 2, name: 'Documents',    icon: 'documents', color: '#fdf3e7', iconBg: '#fce0b8', desc: 'IDs, books, certificates' },
  { id: 3, name: 'Bags',         icon: 'bags', color: '#e8f1fb', iconBg: '#d6e2c8', desc: 'Backpacks, wallets, purses' },
  { id: 4, name: 'Keys',         icon: 'keys', color: '#fef9e7', iconBg: '#fdefc3', desc: 'Keys and key rings' },
  { id: 5, name: 'Clothing',     icon: 'clothing', color: '#f3ecf8', iconBg: '#e4d2f0', desc: 'Clothes, shoes, accessories' },
  { id: 6, name: 'Other',        icon: 'other', color: '#f0f0f0', iconBg: '#e0e0e0', desc: 'Anything else on campus' },
]

// SVG icon components
const iconComponents = {
  electronics: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <rect x="5" y="4" width="14" height="16" rx="2" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M9 18h6" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
    <circle cx="12" cy="7" r="0.5" fill="currentColor"/>
  </svg>`,
  documents: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8l-6-6z" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M14 2v6h6M16 13H8M16 17H8M10 9H8" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`,
  bags: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M12 2L2 7l10 5 10-5-10-5z" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M2 17l10 5 10-5M2 12l10 5 10-5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`,
  keys: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <circle cx="8" cy="8" r="4" stroke="currentColor" stroke-width="1.5"/>
    <path d="M12 8h8m0 0l-2-2m2 2l-2 2m-4 0l-2 2" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`,
  clothing: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M16 3h3a2 2 0 012 2v5l-2 1v10a1 1 0 01-1 1H6a1 1 0 01-1-1V11l-2-1V5a2 2 0 012-2h3" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M9 3a3 3 0 006 0" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
  </svg>`,
  other: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M21 16V8a2 2 0 00-1-1.73l-7-4a2 2 0 00-2 0l-7 4A2 2 0 003 8v8a2 2 0 001 1.73l7 4a2 2 0 002 0l7-4A2 2 0 0021 16z" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <polyline points="3.27 6.96 12 12.01 20.73 6.96" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <line x1="12" y1="22.08" x2="12" y2="12" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`,
  notification: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M18 8A6 6 0 006 8c0 7-3 9-3 9h18s-3-2-3-9M13.73 21a2 2 0 01-3.46 0" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`,
  profile: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M20 21v-2a4 4 0 00-4-4H8a4 4 0 00-4 4v2" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <circle cx="12" cy="7" r="4" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`,
  workspace: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <rect x="3" y="3" width="7" height="7" rx="1" stroke="currentColor" stroke-width="1.5"/>
    <rect x="14" y="3" width="7" height="7" rx="1" stroke="currentColor" stroke-width="1.5"/>
    <rect x="14" y="14" width="7" height="7" rx="1" stroke="currentColor" stroke-width="1.5"/>
    <rect x="3" y="14" width="7" height="7" rx="1" stroke="currentColor" stroke-width="1.5"/>
  </svg>`,
  search: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <circle cx="11" cy="11" r="8" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M21 21l-4.35-4.35" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`,
  found: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M22 11.08V12a10 10 0 11-5.93-9.14" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <polyline points="22 4 12 14.01 9 11.01" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`,
  claims: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
    <path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8l-6-6z" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
    <polyline points="9 9 12 12 16 8" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/>
  </svg>`
}

function getCategoryIcon(iconName) {
  return iconComponents[iconName] || iconComponents.other
}

const firstName = computed(() => {
  const full = auth.user.value?.fullName || auth.user.value?.name || ''
  return full.split(/\s+/)[0] || 'there'
})
const fullName = computed(() => auth.user.value?.fullName || auth.user.value?.name || '')
const userType = computed(() => auth.user.value?.userType || '')
const roles = computed(() => auth.roles.value.length ? auth.roles.value : ['USER'])
const initials = computed(() => {
  const parts = fullName.value.trim().split(/\s+/).filter(Boolean)
  if (parts.length >= 2) return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
  return fullName.value.slice(0, 2).toUpperCase() || 'U'
})
const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 12) return 'Good morning'
  if (h < 17) return 'Good afternoon'
  return 'Good evening'
})

function safeCount(r) {
  if (Array.isArray(r)) return r.length
  if (Array.isArray(r?.content)) return r.content.length
  return 0
}

onMounted(async () => {
  const [notifs, items, claims] = await Promise.allSettled([
    notificationService.list(),
    itemService.listMine(),
    claimService.listMine(),
  ])
  if (notifs.status === 'fulfilled') {
    const list = Array.isArray(notifs.value) ? notifs.value
      : notifs.value?.content || notifs.value?.notifications || []
    unread.value = list.filter(n => !n.isRead && !n.read).length
  }
  if (items.status === 'fulfilled') myItemsCount.value = safeCount(items.value)
  if (claims.status === 'fulfilled') myClaimsCount.value = safeCount(claims.value)
  loading.value = false
})
</script>

<template>
  <div class="dash">

    <!-- ── TOP BANNER ──────────────────────────────── -->
    <div class="dash-banner">
      <div class="dash-banner__left">
        <p class="eyebrow-label">{{ greeting }},</p>
        <h1>{{ firstName }}</h1>
        <p class="dash-tagline">Your personal lost &amp; found workspace on campus.</p>
        <div class="dash-chips">
          <span v-if="userType" class="chip chip--type">{{ userType }}</span>
          <span v-for="r in roles" :key="r" class="chip chip--role">{{ r }}</span>
        </div>
      </div>
      <div class="dash-banner__right">
        <div class="big-avatar">{{ initials }}</div>
      </div>
    </div>

    <!-- ── STATS ROW ───────────────────────────────── -->
    <div class="stats-row">
      <div class="stat-box">
        <div class="stat-box__num">{{ loading ? '…' : myItemsCount }}</div>
        <div class="stat-box__label">My reports</div>
      </div>
      <div class="stat-box">
        <div class="stat-box__num">{{ loading ? '…' : myClaimsCount }}</div>
        <div class="stat-box__label">My claims</div>
      </div>
      <div class="stat-box stat-box--alert">
        <div class="stat-box__num">{{ unread }}</div>
        <div class="stat-box__label">Unread alerts</div>
      </div>
    </div>

    <!-- ── MAIN CONTENT GRID ───────────────────────── -->
    <div class="dash-body">

      <!-- Left column -->
      <div class="dash-col dash-col--main">

        <!-- Quick actions -->
        <section class="dash-section">
          <div class="section-label">Quick actions</div>
          <div class="action-grid">
            <RouterLink class="action-card action-card--lost" to="/report-item?type=LOST">
              <div class="action-card__top">
                <span class="action-card__ico">＋</span>
                <span class="action-card__arr">↗</span>
              </div>
              <strong>Report lost item</strong>
              <p>Describe what's missing, add category &amp; location.</p>
            </RouterLink>
            <RouterLink class="action-card action-card--found" to="/report-item?type=FOUND">
              <div class="action-card__top">
                <span class="action-card__ico">✳</span>
                <span class="action-card__arr">↗</span>
              </div>
              <strong>Report found item</strong>
              <p>Log something you found so the owner can claim it.</p>
            </RouterLink>
          </div>
        </section>

        <!-- Browse -->
        <section class="dash-section">
          <div class="section-label">Browse campus</div>
          <div class="browse-grid">
            <RouterLink class="browse-card" to="/lost-items">
              <span class="browse-card__ico" v-html="getCategoryIcon('search')"></span>
              <div>
                <strong>Lost items</strong>
                <p>Search all active lost-item reports.</p>
              </div>
              <span class="browse-card__arr">↗</span>
            </RouterLink>
            <RouterLink class="browse-card" to="/found-items">
              <span class="browse-card__ico" v-html="getCategoryIcon('found')"></span>
              <div>
                <strong>Found items</strong>
                <p>Browse found items &amp; submit a claim.</p>
              </div>
              <span class="browse-card__arr">↗</span>
            </RouterLink>
            <RouterLink class="browse-card" to="/my-claims">
              <span class="browse-card__ico" v-html="getCategoryIcon('claims')"></span>
              <div>
                <strong>My claims</strong>
                <p>Track pending, approved &amp; rejected claims.</p>
              </div>
              <span class="browse-card__arr">↗</span>
            </RouterLink>
          </div>
        </section>

        <!-- Categories -->
        <section class="dash-section">
          <div class="section-label-row">
            <span class="section-label">Browse by category</span>
            <RouterLink class="see-all" to="/found-items">See all found ↗</RouterLink>
          </div>
          <div class="cat-grid">
            <RouterLink
              v-for="cat in categories"
              :key="cat.id"
              class="cat-card"
              :to="`/found-items?category=${cat.id}`"
              :style="{ '--cat-bg': cat.color, '--cat-ico-bg': cat.iconBg }"
            >
              <span class="cat-card__ico" v-html="getCategoryIcon(cat.icon)"></span>
              <strong>{{ cat.name }}</strong>
              <p>{{ cat.desc }}</p>
              <div class="cat-card__links">
                <RouterLink :to="`/found-items?category=${cat.id}`" @click.stop>Found</RouterLink>
                <RouterLink :to="`/lost-items?category=${cat.id}`" @click.stop>Lost</RouterLink>
              </div>
            </RouterLink>
          </div>
        </section>
      </div>

      <!-- Right column -->
      <div class="dash-col dash-col--side">

        <!-- Notifications -->
        <RouterLink class="side-card side-card--notif" to="/notifications">
          <div class="side-card__head">
            <span class="side-card__ico" v-html="getCategoryIcon('notification')"></span>
            <em v-if="unread > 0" class="notif-badge">{{ unread }} new</em>
          </div>
          <strong>Notifications</strong>
          <p>Claim updates, matches &amp; system alerts.</p>
          <span class="side-card__arr">↗</span>
        </RouterLink>

        <!-- Profile -->
        <RouterLink class="side-card" to="/profile">
          <div class="side-card__head">
            <span class="side-card__ico" v-html="getCategoryIcon('profile')"></span>
          </div>
          <strong>Profile &amp; security</strong>
          <p>Update contact info, affiliation &amp; password.</p>
          <span class="side-card__arr">↗</span>
        </RouterLink>

        <!-- Officer / Admin workspace -->
        <RouterLink v-if="auth.isOfficer.value" class="side-card side-card--workspace" to="/admin">
          <div class="side-card__head">
            <span class="side-card__ico" v-html="getCategoryIcon('workspace')"></span>
            <span class="workspace-tag">{{ auth.isAdmin.value ? 'ADMIN' : 'OFFICER' }}</span>
          </div>
          <strong>{{ auth.isAdmin.value ? 'Admin workspace' : 'Officer workspace' }}</strong>
          <p>Verify claims, handovers &amp; campus records.</p>
          <span class="side-card__arr">↗</span>
        </RouterLink>

      </div>
    </div>
  </div>
</template>

<style scoped>
.dash {
  max-width: 1080px;
  margin: 0 auto;
  padding: 56px 32px 100px;
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 100%);
  min-height: 100vh;
}

/* ── Banner - Modern Glassmorphism ── */
.dash-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 28px;
  background: linear-gradient(135deg, #0a468c 0%, #2563eb 50%, #3b82f6 100%);
  border-radius: var(--radius-2xl);
  padding: 48px 48px;
  margin-bottom: 32px;
  color: #fff;
  position: relative;
  overflow: hidden;
  box-shadow: var(--shadow-2xl);
  animation: fadeIn 0.6s var(--ease-out);
}

.dash-banner::before {
  content: 'C';
  position: absolute;
  right: 100px;
  bottom: -70px;
  font: 300 300px Manrope, sans-serif;
  color: rgba(255, 255, 255, 0.04);
  pointer-events: none;
  animation: float 6s ease-in-out infinite;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}

.eyebrow-label {
  font: 600 12px 'DM Mono', monospace;
  letter-spacing: 1.5px;
  color: rgba(255, 255, 255, 0.8);
  margin: 0 0 8px;
  text-transform: uppercase;
  animation: slideUp 0.6s var(--ease-out) 0.1s both;
}

.dash-banner h1 {
  font: 800 clamp(32px, 4.5vw, 48px) Manrope, sans-serif;
  letter-spacing: -0.03em;
  margin: 0 0 10px;
  color: #fff;
  text-shadow: 0 2px 20px rgba(0, 0, 0, 0.2);
  animation: slideUp 0.6s var(--ease-out) 0.2s both;
}

.dash-tagline {
  font-size: 15px;
  color: rgba(255, 255, 255, 0.85);
  margin: 0 0 18px;
  line-height: 1.6;
  animation: slideUp 0.6s var(--ease-out) 0.3s both;
}

.dash-chips {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  animation: slideUp 0.6s var(--ease-out) 0.4s both;
}

.chip {
  padding: 6px 14px;
  border-radius: var(--radius-full);
  font: 700 11px 'DM Mono', monospace;
  letter-spacing: 0.5px;
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  transition: all var(--transition-fast);
}

.chip--type {
  background: rgba(255, 255, 255, 0.2);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.chip--role {
  background: linear-gradient(135deg, #ffd047 0%, #f5bc1c 100%);
  color: #0a468c;
  box-shadow: 0 2px 8px rgba(245, 188, 28, 0.3);
}

.chip:hover {
  transform: translateY(-2px);
}

.big-avatar {
  width: 84px;
  height: 84px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.15);
  border: 3px solid rgba(255, 255, 255, 0.3);
  color: #fff;
  font: 800 26px Manrope, sans-serif;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
  animation: scaleIn 0.6s var(--ease-out) 0.3s both;
  transition: all var(--transition-base);
}

.dash-banner:hover .big-avatar {
  transform: scale(1.05);
  box-shadow: 0 6px 24px rgba(0, 0, 0, 0.2);
}

/* ── Stats - Gradient Cards ── */
.stats-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
  margin-bottom: 36px;
}

.stat-box {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-xl);
  padding: 24px 28px;
  text-align: center;
  transition: all var(--transition-base);
  box-shadow: var(--shadow-md);
  animation: scaleIn 0.4s var(--ease-out) both;
  position: relative;
  overflow: hidden;
}

.stat-box:nth-child(1) { animation-delay: 0.1s; }
.stat-box:nth-child(2) { animation-delay: 0.2s; }
.stat-box:nth-child(3) { animation-delay: 0.3s; }

.stat-box::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, #3b82f6, #2563eb);
  transition: height var(--transition-base);
}

.stat-box:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-xl);
  border-color: rgba(59, 130, 246, 0.3);
}

.stat-box:hover::before {
  height: 100%;
  opacity: 0.05;
}

.stat-box--alert {
  border-top: 4px solid #3b82f6;
}

.stat-box--alert::before {
  background: linear-gradient(90deg, #3b82f6, #60a5fa);
}

.stat-box__num {
  font: 800 36px Manrope, sans-serif;
  color: #0a468c;
  letter-spacing: -0.02em;
  margin-bottom: 4px;
  transition: all var(--transition-base);
}

.stat-box:hover .stat-box__num {
  color: #2563eb;
  transform: scale(1.1);
}

.stat-box__label {
  font-size: 13px;
  color: var(--color-primary-600);
  font-weight: 600;
  letter-spacing: 0.3px;
  text-transform: uppercase;
}

/* ── Body grid ── */
.dash-body {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 28px;
  align-items: start;
}

.dash-col {
  display: flex;
  flex-direction: column;
  gap: 32px;
}

/* ── Sections ── */
.dash-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
  animation: fadeIn 0.6s var(--ease-out) 0.5s both;
}

.section-label {
  font: 700 11px 'DM Mono', monospace;
  color: var(--color-primary-600);
  letter-spacing: 1.5px;
  text-transform: uppercase;
}

/* ── Action cards - Premium Gradients ── */
.action-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
}

.action-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 28px 24px;
  border-radius: var(--radius-xl);
  text-decoration: none;
  transition: all var(--transition-base);
  position: relative;
  overflow: hidden;
  box-shadow: var(--shadow-lg);
}

.action-card::before {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(circle at top right, rgba(255, 255, 255, 0.2), transparent 60%);
  pointer-events: none;
}

.action-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-2xl);
}

.action-card--lost {
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
  color: #fff;
}

.action-card--found {
  background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%);
  color: #fff;
}

.action-card__top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.action-card__ico {
  font-size: 24px;
  width: 48px;
  height: 48px;
  background: rgba(255, 255, 255, 0.2);
  border-radius: var(--radius-lg);
  display: grid;
  place-items: center;
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  transition: all var(--transition-base);
}

.action-card:hover .action-card__ico {
  transform: rotate(10deg) scale(1.1);
  background: rgba(255, 255, 255, 0.3);
}

.action-card__arr {
  font-size: 20px;
  opacity: 0.7;
  transition: all var(--transition-fast);
}

.action-card:hover .action-card__arr {
  opacity: 1;
  transform: translate(3px, -3px);
}

.action-card strong {
  font: 800 17px Manrope, sans-serif;
  color: inherit;
  letter-spacing: -0.01em;
}

.action-card p {
  font-size: 13.5px;
  opacity: 0.9;
  margin: 0;
  line-height: 1.6;
  color: inherit;
}

/* ── Browse cards - Clean Modern Design ── */
.browse-grid {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.browse-card {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 20px 24px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-xl);
  text-decoration: none;
  transition: all var(--transition-base);
  position: relative;
  box-shadow: var(--shadow-sm);
}

.browse-card:hover {
  transform: translateX(6px);
  border-color: rgba(59, 130, 246, 0.4);
  box-shadow: var(--shadow-md);
}

.browse-card__ico {
  color: var(--color-primary-500);
  width: 48px;
  height: 48px;
  background: rgba(59, 130, 246, 0.1);
  border-radius: var(--radius-lg);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all var(--transition-base);
}

.browse-card:hover .browse-card__ico {
  background: rgba(59, 130, 246, 0.15);
  transform: scale(1.1) rotate(5deg);
}

.browse-card__ico svg {
  width: 22px;
  height: 22px;
}

.browse-card div {
  flex: 1;
}

.browse-card strong {
  display: block;
  font: 800 15px Manrope, sans-serif;
  color: var(--bdu-navy);
  margin-bottom: 4px;
  letter-spacing: -0.01em;
}

.browse-card p {
  font-size: 13px;
  color: var(--color-neutral-600);
  margin: 0;
  line-height: 1.5;
}

.browse-card__arr {
  color: var(--color-primary-300);
  font-size: 16px;
  transition: all var(--transition-fast);
}

.browse-card:hover .browse-card__arr {
  color: var(--color-primary-500);
  transform: translate(3px, -3px);
}

/* ── Side cards - Premium Glassmorphism ── */
.side-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 28px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-2xl);
  text-decoration: none;
  position: relative;
  transition: all var(--transition-base);
  box-shadow: var(--shadow-md);
}

.side-card:hover {
  transform: translateY(-6px);
  border-color: rgba(59, 130, 246, 0.3);
  box-shadow: var(--shadow-xl);
}

.side-card--notif {
  border-top: 4px solid #3b82f6;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.98), rgba(239, 246, 255, 0.95));
}

.side-card--workspace {
  background: linear-gradient(135deg, rgba(239, 246, 255, 0.95), rgba(224, 242, 254, 0.95));
  border-color: rgba(59, 130, 246, 0.3);
}

.side-card--workspace:hover {
  background: linear-gradient(135deg, rgba(224, 242, 254, 0.98), rgba(219, 234, 254, 0.98));
}

.side-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.side-card__ico {
  color: var(--color-primary-500);
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  background: rgba(59, 130, 246, 0.1);
  border-radius: var(--radius-lg);
  transition: all var(--transition-base);
}

.side-card:hover .side-card__ico {
  background: rgba(59, 130, 246, 0.15);
  transform: scale(1.1) rotate(5deg);
}

.side-card__ico svg {
  width: 22px;
  height: 22px;
}

.side-card strong {
  font: 800 16px Manrope, sans-serif;
  color: var(--bdu-navy);
  letter-spacing: -0.01em;
}

.side-card p {
  font-size: 13.5px;
  color: var(--color-neutral-600);
  margin: 0;
  line-height: 1.6;
}

.side-card__arr {
  position: absolute;
  bottom: 24px;
  right: 24px;
  color: var(--color-primary-300);
  font-size: 16px;
  transition: all var(--transition-fast);
}

.side-card:hover .side-card__arr {
  color: var(--color-primary-500);
  transform: translate(3px, -3px);
}

.notif-badge {
  font-style: normal;
  font-size: 11px;
  font-weight: 700;
  padding: 5px 12px;
  border-radius: var(--radius-full);
  background: linear-gradient(135deg, #ef4444 0%, #dc2626 100%);
  color: #fff;
  box-shadow: 0 2px 8px rgba(239, 68, 68, 0.3);
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.05); }
}

.workspace-tag {
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 0.5px;
  padding: 5px 12px;
  border-radius: var(--radius-full);
  background: rgba(59, 130, 246, 0.15);
  color: var(--color-primary-700);
  border: 1px solid rgba(59, 130, 246, 0.2);
}

/* ── Categories - Modern Grid ── */
.section-label-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0;
}

.section-label-row .section-label {
  margin-bottom: 0;
}

.see-all {
  font: 700 12px 'DM Mono', monospace;
  color: var(--color-primary-500);
  text-decoration: none;
  letter-spacing: 0.5px;
  transition: all var(--transition-fast);
  padding: 4px 0;
  border-bottom: 2px solid transparent;
}

.see-all:hover {
  color: var(--color-primary-700);
  border-bottom-color: var(--color-primary-500);
}

.cat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.cat-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 22px 20px;
  background: var(--cat-bg);
  border-radius: var(--radius-xl);
  text-decoration: none;
  transition: all var(--transition-base);
  position: relative;
  box-shadow: var(--shadow-sm);
  border: 1px solid rgba(226, 232, 240, 0.5);
}

.cat-card:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-lg);
  border-color: rgba(59, 130, 246, 0.3);
}

.cat-card__ico {
  width: 52px;
  height: 52px;
  background: var(--cat-ico-bg);
  border-radius: var(--radius-lg);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 8px;
  color: var(--color-primary-600);
  box-shadow: var(--shadow-xs);
  transition: all var(--transition-base);
}

.cat-card:hover .cat-card__ico {
  transform: scale(1.1) rotate(5deg);
  box-shadow: var(--shadow-sm);
}

.cat-card__ico svg {
  width: 26px;
  height: 26px;
  display: block;
}

.cat-card strong {
  font: 800 15px Manrope, sans-serif;
  color: var(--bdu-navy);
  letter-spacing: -0.01em;
}

.cat-card p {
  font-size: 12.5px;
  color: var(--color-neutral-600);
  margin: 0 0 12px;
  line-height: 1.5;
}

.cat-card__links {
  display: flex;
  gap: 8px;
  margin-top: auto;
}

.cat-card__links a {
  font: 700 11px 'DM Mono', monospace;
  padding: 6px 14px;
  border-radius: var(--radius-full);
  background: rgba(255, 255, 255, 0.8);
  color: var(--color-primary-600);
  text-decoration: none;
  border: 1px solid rgba(226, 232, 240, 0.8);
  transition: all var(--transition-fast);
  box-shadow: var(--shadow-xs);
}

.cat-card__links a:hover {
  background: #fff;
  border-color: rgba(59, 130, 246, 0.3);
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
}

@keyframes fade-in {
  from { opacity: 0; }
  to { opacity: 1; }
}

@keyframes slide-up {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes scale-in {
  from {
    opacity: 0;
    transform: scale(0.95);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

@media (max-width: 820px) {
  .dash-body {
    grid-template-columns: 1fr;
  }
  
  .dash-col--side {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 18px;
  }
  
  .cat-grid {
    grid-template-columns: repeat(3, 1fr);
  }
}

@media (max-width: 600px) {
  .dash {
    padding: 32px 20px 80px;
  }
  
  .stats-row {
    grid-template-columns: 1fr;
    gap: 14px;
  }
  
  .action-grid {
    grid-template-columns: 1fr;
  }
  
  .dash-col--side {
    grid-template-columns: 1fr;
  }
  
  .dash-banner {
    padding: 32px 28px;
    flex-direction: column;
    text-align: center;
  }
  
  .dash-banner__left {
    order: 2;
  }
  
  .dash-banner__right {
    order: 1;
  }
  
  .big-avatar {
    width: 72px;
    height: 72px;
    font-size: 20px;
  }
  
  .cat-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 14px;
  }
}
</style>
