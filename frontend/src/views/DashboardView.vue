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
  { id: 1, name: 'Electronics',  icon: '📱', color: '#e8f0fb', iconBg: '#d0e2f7', desc: 'Phones, laptops, chargers' },
  { id: 2, name: 'Documents',    icon: '🪪', color: '#fdf3e7', iconBg: '#fce0b8', desc: 'IDs, books, certificates' },
  { id: 3, name: 'Bags',         icon: '🎒', color: '#edf1e6', iconBg: '#d6e2c8', desc: 'Backpacks, wallets, purses' },
  { id: 4, name: 'Keys',         icon: '🔑', color: '#fef9e7', iconBg: '#fdefc3', desc: 'Keys and key rings' },
  { id: 5, name: 'Clothing',     icon: '👕', color: '#f3ecf8', iconBg: '#e4d2f0', desc: 'Clothes, shoes, accessories' },
  { id: 6, name: 'Other',        icon: '📦', color: '#f0f0f0', iconBg: '#e0e0e0', desc: 'Anything else on campus' },
]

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
    itemService.list(),
    claimService.list ? claimService.list() : Promise.reject(),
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
              <span class="browse-card__ico">⌕</span>
              <div>
                <strong>Lost items</strong>
                <p>Search all active lost-item reports.</p>
              </div>
              <span class="browse-card__arr">↗</span>
            </RouterLink>
            <RouterLink class="browse-card" to="/found-items">
              <span class="browse-card__ico">◇</span>
              <div>
                <strong>Found items</strong>
                <p>Browse found items &amp; submit a claim.</p>
              </div>
              <span class="browse-card__arr">↗</span>
            </RouterLink>
            <RouterLink class="browse-card" to="/my-claims">
              <span class="browse-card__ico">▤</span>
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
              <span class="cat-card__ico">{{ cat.icon }}</span>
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
            <span class="side-card__ico">🔔</span>
            <em v-if="unread > 0" class="notif-badge">{{ unread }} new</em>
          </div>
          <strong>Notifications</strong>
          <p>Claim updates, matches &amp; system alerts.</p>
          <span class="side-card__arr">↗</span>
        </RouterLink>

        <!-- Profile -->
        <RouterLink class="side-card" to="/profile">
          <div class="side-card__head">
            <span class="side-card__ico">♙</span>
          </div>
          <strong>Profile &amp; security</strong>
          <p>Update contact info, affiliation &amp; password.</p>
          <span class="side-card__arr">↗</span>
        </RouterLink>

        <!-- Officer / Admin workspace -->
        <RouterLink v-if="auth.isOfficer.value" class="side-card side-card--workspace" to="/admin">
          <div class="side-card__head">
            <span class="side-card__ico">▦</span>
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
  max-width: 980px;
  margin: 0 auto;
  padding: 48px 28px 90px;
}

/* ── Banner ── */
.dash-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  background: linear-gradient(135deg, #2b5440 0%, #315f4d 60%, #3d7060 100%);
  border-radius: 14px;
  padding: 36px 40px;
  margin-bottom: 20px;
  color: #fff;
  position: relative;
  overflow: hidden;
}
.dash-banner::before {
  content: 'C';
  position: absolute;
  right: 120px; bottom: -60px;
  font: 300 260px Manrope, sans-serif;
  color: #ffffff08;
  pointer-events: none;
}
.eyebrow-label {
  font: 500 11px 'DM Mono', monospace;
  letter-spacing: 1px;
  color: #a8d4be;
  margin: 0 0 6px;
}
.dash-banner h1 {
  font: 700 clamp(28px, 4vw, 40px) Manrope, sans-serif;
  letter-spacing: -1px;
  margin: 0 0 6px;
  color: #fff;
}
.dash-tagline {
  font-size: 13px;
  color: #c5dfd2;
  margin: 0 0 14px;
}
.dash-chips { display: flex; gap: 7px; flex-wrap: wrap; }
.chip {
  padding: 4px 10px; border-radius: 999px;
  font: 700 10px 'DM Mono', monospace; letter-spacing: .5px;
}
.chip--type { background: #ffffff18; color: #d8f0e6; }
.chip--role { background: #d5e477; color: #2b4a1e; }

.big-avatar {
  width: 68px; height: 68px; border-radius: 50%;
  background: #ffffff22;
  border: 2px solid #ffffff44;
  color: #fff;
  font: 700 22px Manrope, sans-serif;
  display: grid; place-items: center;
  flex-shrink: 0;
  backdrop-filter: blur(4px);
}

/* ── Stats ── */
.stats-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 28px;
}
.stat-box {
  background: #fff;
  border: 1px solid #e7e7df;
  border-radius: 10px;
  padding: 18px 22px;
  text-align: center;
  transition: border-color .15s;
}
.stat-box:hover { border-color: #bbc99e; }
.stat-box--alert { border-top: 3px solid #315f4d; }
.stat-box__num {
  font: 700 30px Manrope, sans-serif;
  color: #315f4d;
  letter-spacing: -1px;
}
.stat-box__label { font-size: 11px; color: #829064; margin-top: 2px; }

/* ── Body grid ── */
.dash-body {
  display: grid;
  grid-template-columns: 1fr 280px;
  gap: 20px;
  align-items: start;
}
.dash-col { display: flex; flex-direction: column; gap: 20px; }

/* ── Sections ── */
.dash-section { display: flex; flex-direction: column; gap: 10px; }
.section-label {
  font: 700 10px 'DM Mono', monospace;
  color: #829064; letter-spacing: 1px; text-transform: uppercase;
}

/* ── Action cards ── */
.action-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.action-card {
  display: flex; flex-direction: column; gap: 8px;
  padding: 22px 20px;
  border-radius: 11px;
  text-decoration: none;
  transition: transform .15s, box-shadow .15s;
  position: relative;
}
.action-card:hover { transform: translateY(-3px); box-shadow: 0 8px 24px #2a3d2a18; }
.action-card--lost { background: linear-gradient(145deg, #2b5440, #315f4d); color: #fff; }
.action-card--found { background: linear-gradient(145deg, #3a6e5a, #4a856e); color: #fff; }
.action-card__top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.action-card__ico {
  font-size: 20px;
  width: 38px; height: 38px;
  background: #ffffff1a;
  border-radius: 8px;
  display: grid; place-items: center;
}
.action-card__arr { font-size: 18px; opacity: .6; }
.action-card strong { font: 700 15px Manrope, sans-serif; color: inherit; }
.action-card p { font-size: 12px; opacity: .8; margin: 0; line-height: 1.5; color: inherit; }

/* ── Browse cards ── */
.browse-grid { display: flex; flex-direction: column; gap: 8px; }
.browse-card {
  display: flex; align-items: center; gap: 14px;
  padding: 15px 18px;
  background: #fff;
  border: 1px solid #e7e7df;
  border-radius: 9px;
  text-decoration: none;
  transition: transform .15s, border-color .15s;
  position: relative;
}
.browse-card:hover { transform: translateX(3px); border-color: #bbc99e; }
.browse-card__ico {
  font-size: 18px; color: #819064;
  width: 36px; height: 36px;
  background: #f2f4ec; border-radius: 8px;
  display: grid; place-items: center; flex-shrink: 0;
}
.browse-card div { flex: 1; }
.browse-card strong { display: block; font: 700 13px Manrope, sans-serif; color: #314239; margin-bottom: 2px; }
.browse-card p { font-size: 11px; color: #77817b; margin: 0; }
.browse-card__arr { color: #bbc99e; font-size: 14px; }

/* ── Side cards ── */
.side-card {
  display: flex; flex-direction: column; gap: 6px;
  padding: 20px;
  background: #fff;
  border: 1px solid #e7e7df;
  border-radius: 11px;
  text-decoration: none;
  position: relative;
  transition: transform .15s, border-color .15s, box-shadow .15s;
}
.side-card:hover { transform: translateY(-2px); border-color: #bbc99e; box-shadow: 0 4px 16px #2a3d2a0d; }
.side-card--notif { border-top: 3px solid #315f4d; }
.side-card--workspace { background: #edf1e6; border-color: #c7d4b3; }
.side-card--workspace:hover { background: #e5ebd8; }
.side-card__head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 4px; }
.side-card__ico { font-size: 20px; color: #819064; }
.side-card strong { font: 700 14px Manrope, sans-serif; color: #314239; }
.side-card p { font-size: 12px; color: #77817b; margin: 0; line-height: 1.5; }
.side-card__arr { position: absolute; bottom: 18px; right: 18px; color: #bbc99e; font-size: 13px; }

.notif-badge {
  font-style: normal; font-size: 10px; font-weight: 700;
  padding: 3px 9px; border-radius: 999px;
  background: #315f4d; color: #fff;
}
.workspace-tag {
  font: 700 9px 'DM Mono', monospace; letter-spacing: .5px;
  padding: 3px 8px; border-radius: 999px;
  background: #c7d4b3; color: #315f4d;
}

@media (max-width: 820px) {
  .dash-body { grid-template-columns: 1fr; }
  .dash-col--side { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
}
@media (max-width: 600px) {
  .dash { padding: 28px 16px 70px; }
  .stats-row { grid-template-columns: 1fr; }
  .action-grid { grid-template-columns: 1fr; }
  .dash-col--side { grid-template-columns: 1fr; }
  .dash-banner { padding: 26px 24px; }
  .big-avatar { width: 52px; height: 52px; font-size: 17px; }
}

/* ── Categories ── */
.section-label-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}
.section-label-row .section-label { margin-bottom: 0; }
.see-all {
  font: 700 11px 'DM Mono', monospace;
  color: #315f4d;
  text-decoration: none;
  letter-spacing: .3px;
}
.see-all:hover { text-decoration: underline; }

.cat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}
.cat-card {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 16px;
  background: var(--cat-bg);
  border-radius: 10px;
  text-decoration: none;
  transition: transform .15s, box-shadow .15s;
  position: relative;
}
.cat-card:hover { transform: translateY(-2px); box-shadow: 0 6px 18px #2a3d2a12; }
.cat-card__ico {
  font-size: 22px;
  width: 40px; height: 40px;
  background: var(--cat-ico-bg);
  border-radius: 9px;
  display: grid; place-items: center;
  margin-bottom: 4px;
}
.cat-card strong {
  font: 700 13px Manrope, sans-serif;
  color: #20332d;
}
.cat-card p {
  font-size: 11px;
  color: #77817b;
  margin: 0 0 8px;
  line-height: 1.4;
}
.cat-card__links {
  display: flex;
  gap: 6px;
  margin-top: auto;
}
.cat-card__links a {
  font: 700 10px 'DM Mono', monospace;
  padding: 4px 10px;
  border-radius: 999px;
  background: #ffffff88;
  color: #315f4d;
  text-decoration: none;
  border: 1px solid #ffffff66;
  transition: background .12s;
}
.cat-card__links a:hover { background: #fff; }

@media (max-width: 820px) {
  .cat-grid { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 600px) {
  .cat-grid { grid-template-columns: repeat(2, 1fr); }
}
</style>
