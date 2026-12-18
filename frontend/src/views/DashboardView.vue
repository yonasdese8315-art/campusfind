<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import notificationService from '../services/notificationService'
import itemService from '../services/itemService'
import claimService from '../services/claimService'
import ItemImage from '../components/items/ItemImage.vue'
import BduIcon from '../components/common/BduIcon.vue'

const auth = useAuthStore()
const router = useRouter()
const unread = ref(0)
const myItems = ref([])
const myClaimsCount = ref('—')
const loading = ref(true)

const categories = [
  { id: 1, name: 'Electronics', image: '/images/categories/electronics.jpg', desc: 'Phones, laptops, chargers' },
  { id: 2, name: 'Documents', image: '/images/categories/documents.jpg', desc: 'IDs, books, certificates' },
  { id: 3, name: 'Bags', image: '/images/categories/bags.jpg', desc: 'Backpacks, wallets, purses' },
  { id: 4, name: 'Keys', image: '/images/categories/keys.svg', desc: 'Keys and key rings' },
  { id: 5, name: 'Clothing', image: '/images/categories/clothing.jpg', desc: 'Clothes, shoes, accessories' },
  { id: 6, name: 'Other', image: '/images/categories/other.svg', desc: 'Anything else on campus' },
]

const firstName = computed(() => {
  const full = auth.user.value?.fullName || auth.user.value?.name || ''
  return full.split(/\s+/)[0] || 'there'
})
const fullName = computed(() => auth.user.value?.fullName || auth.user.value?.name || '')
const userType = computed(() => auth.user.value?.userType || '')
const roles = computed(() => (auth.roles.value.length ? auth.roles.value : ['USER']))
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

const myItemsCount = computed(() => (loading.value ? '…' : myItems.value.length))
const recentMyItems = computed(() => myItems.value.slice(0, 4))

function extractList(res) {
  if (Array.isArray(res)) return res
  if (Array.isArray(res?.content)) return res.content
  if (Array.isArray(res?.items)) return res.items
  return []
}

function itemImage(item) {
  return (
    item.imageUrl ||
    item.imagePath ||
    item.images?.[0]?.imagePath ||
    item.images?.[0]?.imageUrl ||
    item.image ||
    item.photoUrl ||
    ''
  )
}

function formatDate(value) {
  if (!value) return 'Recent'
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? String(value)
    : new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', year: 'numeric' }).format(date)
}

function openItem(item) {
  const id = item.publicId ?? item.reportId ?? item.id
  if (id) router.push({ name: 'ItemDetails', params: { id } })
}

onMounted(async () => {
  const [notifs, items, claims] = await Promise.allSettled([
    notificationService.list(),
    itemService.listMine(),
    claimService.listMine(),
  ])

  if (notifs.status === 'fulfilled') {
    const list = extractList(notifs.value)
    unread.value = await notificationService
      .unreadCount()
      .catch(() => list.filter((n) => !(n.read ?? n.isRead ?? false)).length)
  }
  if (items.status === 'fulfilled') {
    myItems.value = extractList(items.value)
  }
  if (claims.status === 'fulfilled') {
    myClaimsCount.value = extractList(claims.value).length
  }
  loading.value = false
})
</script>

<template>
  <div class="bdu-dash">
    <!-- Hero Banner -->
    <section class="dash-hero">
      <img src="/images/bdu-campus-hero.jpg" alt="Bahir Dar University campus" class="dash-hero__bg" />
      <div class="dash-hero__overlay"></div>

      <div class="dash-container dash-hero__inner">
        <div class="dash-hero__copy">
          <p class="dash-hero__eyebrow">{{ greeting }}, {{ firstName }}</p>
          <h1>My Lost &amp; Found <span>Dashboard</span></h1>
          <p class="dash-hero__sub">
            Manage your reported items, track ownership claims, and stay updated with BDU campus alerts.
          </p>

          <div class="dash-chips">
            <span v-if="userType" class="chip chip--type">{{ userType }}</span>
            <span v-for="r in roles" :key="r" class="chip chip--role">{{ r }}</span>
          </div>

          <div class="dash-hero__actions">
            <RouterLink class="hero-btn hero-btn--gold" to="/report-item?type=LOST">
              <BduIcon name="plus" :size="14" /> Report Lost Item <span aria-hidden="true">→</span>
            </RouterLink>
            <RouterLink class="hero-btn hero-btn--glass" to="/report-item?type=FOUND">
              <BduIcon name="check" :size="14" /> Report Found Item <span aria-hidden="true">→</span>
            </RouterLink>
          </div>

          <div class="dash-hero__avatar">
            <img
              v-if="auth.user.value?.profileImageUrl"
              class="big-avatar big-avatar--photo"
              :src="auth.user.value.profileImageUrl"
              alt=""
            />
            <div v-else class="big-avatar">{{ initials }}</div>
            <span>{{ fullName || firstName }}</span>
          </div>
        </div>
      </div>

      <div class="dash-ribbon" aria-hidden="true">
        <span>Together for a</span>
        <strong>Safe and Organized BDU</strong>
      </div>
    </section>

    <!-- 4-Column Summary Strip -->
    <section class="dash-strip-wrap">
      <div class="dash-container">
        <div class="dash-strip">
          <RouterLink to="/lost-items" class="strip-cell">
            <span class="strip-ico"><BduIcon name="clipboard" :size="19" /></span>
            <div>
              <strong>{{ myItemsCount }}</strong>
              <small>My Item Reports</small>
            </div>
          </RouterLink>

          <RouterLink to="/my-claims" class="strip-cell">
            <span class="strip-ico"><BduIcon name="shield" :size="19" /></span>
            <div>
              <strong>{{ loading ? '…' : myClaimsCount }}</strong>
              <small>My Ownership Claims</small>
            </div>
          </RouterLink>

          <RouterLink to="/notifications" class="strip-cell">
            <span class="strip-ico strip-ico--gold"><BduIcon name="bell" :size="19" /></span>
            <div>
              <strong>{{ unread }}</strong>
              <small>Unread Notifications</small>
            </div>
          </RouterLink>

          <RouterLink to="/contact" class="strip-cell">
            <span class="strip-ico"><BduIcon name="pin" :size="19" /></span>
            <div>
              <strong>Room 102</strong>
              <small>CS Bldg Support Desk</small>
            </div>
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- 2-Column Workspace Grid -->
    <section class="dash-body-wrap">
      <div class="dash-container dash-grid">
        <!-- Left Main Column -->
        <div class="dash-main">
          <!-- My Recent Reports -->
          <article class="panel-card">
            <div class="panel-card__header">
              <div class="panel-card__title">
                <BduIcon name="megaphone" :size="17" />
                <h2>My Recent Reports</h2>
              </div>
              <RouterLink to="/report-item" class="panel-card__link">+ New Report →</RouterLink>
            </div>

            <div class="panel-card__body">
              <div v-if="loading" class="panel-empty">Loading your reports…</div>

              <div v-else-if="!recentMyItems.length" class="panel-empty">
                <p>You haven't submitted any lost or found reports yet.</p>
                <div class="panel-empty__actions">
                  <RouterLink to="/report-item?type=LOST" class="button button--small">Report Lost Item</RouterLink>
                  <RouterLink to="/found-items" class="button button--small button--light">Browse Found Items</RouterLink>
                </div>
              </div>

              <div v-else class="my-items-grid">
                <button
                  v-for="item in recentMyItems"
                  :key="item.publicId ?? item.reportId ?? item.id"
                  type="button"
                  class="my-item-tile"
                  @click="openItem(item)"
                >
                  <div class="my-item-tile__img">
                    <ItemImage :src="itemImage(item)" :alt="item.itemName || 'Item'" />
                  </div>
                  <strong>{{ item.itemName || item.name }}</strong>
                  <small class="my-item-tile__date"><BduIcon name="calendar" :size="11" /> {{ formatDate(item.incidentDate || item.createdAt) }}</small>
                  <span
                    class="item-pill"
                    :class="String(item.reportType || '').toUpperCase() === 'LOST' ? 'pill--lost' : 'pill--found'"
                  >
                    {{ item.status || item.reportType || 'OPEN' }}
                  </span>
                </button>
              </div>
            </div>
          </article>

          <!-- Browse by Category -->
          <article class="panel-card">
            <div class="panel-card__header">
              <div class="panel-card__title">
                <BduIcon name="box" :size="17" />
                <h2>Browse Campus by Category</h2>
              </div>
              <RouterLink to="/found-items" class="panel-card__link">View All Found →</RouterLink>
            </div>

            <div class="panel-card__body">
              <div class="cat-grid">
                <div v-for="cat in categories" :key="cat.id" class="cat-tile">
                  <div class="cat-tile__photo">
                    <img :src="cat.image" :alt="cat.name" loading="lazy" />
                  </div>
                  <div class="cat-tile__head">
                    <div>
                      <strong>{{ cat.name }}</strong>
                      <small>{{ cat.desc }}</small>
                    </div>
                  </div>
                  <div class="cat-tile__links">
                    <RouterLink :to="`/found-items?category=${cat.id}`">Found</RouterLink>
                    <RouterLink :to="`/lost-items?category=${cat.id}`">Lost</RouterLink>
                  </div>
                </div>
              </div>
            </div>
          </article>
        </div>

        <!-- Right Sidebar Column -->
        <aside class="dash-side">
          <article class="panel-card">
            <div class="panel-card__header">
              <div class="panel-card__title">
                <BduIcon name="grid" :size="17" />
                <h2>Quick Navigation</h2>
              </div>
            </div>

            <div class="side-nav-list">
              <RouterLink to="/found-items" class="side-nav-item">
                <span class="side-nav-ico"><BduIcon name="search" :size="16" /></span>
                <div>
                  <strong>Browse Found Items</strong>
                  <small>Search found belongings &amp; submit claims</small>
                </div>
                <span class="side-nav-arr">→</span>
              </RouterLink>

              <RouterLink to="/lost-items" class="side-nav-item">
                <span class="side-nav-ico"><BduIcon name="megaphone" :size="16" /></span>
                <div>
                  <strong>Browse Lost Items</strong>
                  <small>Check active lost reports on campus</small>
                </div>
                <span class="side-nav-arr">→</span>
              </RouterLink>

              <RouterLink to="/my-claims" class="side-nav-item">
                <span class="side-nav-ico"><BduIcon name="clipboard" :size="16" /></span>
                <div>
                  <strong>My Claims</strong>
                  <small>Track pending &amp; approved claims</small>
                </div>
                <span class="side-nav-arr">→</span>
              </RouterLink>

              <RouterLink to="/notifications" class="side-nav-item">
                <span class="side-nav-ico"><BduIcon name="bell" :size="16" /></span>
                <div>
                  <strong>Notifications</strong>
                  <small>{{ unread > 0 ? `${unread} unread alerts` : 'Claim updates & matches' }}</small>
                </div>
                <span class="side-nav-arr">→</span>
              </RouterLink>

              <RouterLink to="/profile" class="side-nav-item">
                <span class="side-nav-ico"><BduIcon name="user" :size="16" /></span>
                <div>
                  <strong>Profile &amp; Security</strong>
                  <small>Update phone, affiliation &amp; password</small>
                </div>
                <span class="side-nav-arr">→</span>
              </RouterLink>

              <RouterLink v-if="auth.isOfficer.value" to="/admin" class="side-nav-item side-nav-item--admin">
                <span class="side-nav-ico"><BduIcon name="shield" :size="16" /></span>
                <div>
                  <strong>{{ auth.isAdmin.value ? 'Admin Workspace' : 'Officer Workspace' }}</strong>
                  <small>Verify claims, handovers &amp; records</small>
                </div>
                <span class="side-nav-arr">→</span>
              </RouterLink>
            </div>
          </article>

          <article class="support-card">
            <h3>BDU Support Desk</h3>
            <p>Need help verifying an ownership claim or visiting the Lost &amp; Found office?</p>
            <ul>
              <li><strong>Office:</strong> Computer Science Bldg, Room 102</li>
              <li><strong>Hours:</strong> Mon – Fri, 8:30 AM – 5:00 PM</li>
              <li><strong>Phone:</strong> +251-582-320000</li>
              <li><strong>Email:</strong> info@bdu.edu.et</li>
            </ul>
            <RouterLink to="/contact" class="support-card__btn">Contact Support →</RouterLink>
          </article>
        </aside>
      </div>
    </section>
  </div>
</template>

<style scoped>
.bdu-dash {
  background: #fff;
  color: var(--ink);
}

.dash-container {
  max-width: 1240px;
  width: calc(100% - 40px);
  margin: auto;
}

/* Hero */
.dash-hero {
  position: relative;
  min-height: 275px;
  display: flex;
  align-items: center;
  overflow: hidden;
  background: #062d5c;
  color: #fff;
}

.dash-hero__bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 40%;
}

.dash-hero__overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    95deg,
    rgba(5, 34, 74, 0.94) 0%,
    rgba(6, 45, 92, 0.85) 52%,
    rgba(6, 45, 92, 0.42) 100%
  );
}

.dash-hero__inner {
  position: relative;
  z-index: 2;
  padding: 36px 0 60px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
}

.dash-hero__eyebrow {
  margin: 0 0 6px;
  color: #f5bc1c;
  font: 700 12px 'DM Mono', monospace;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.dash-hero h1 {
  margin: 0 0 8px;
  font: 800 clamp(26px, 3.4vw, 38px) Manrope, sans-serif;
  letter-spacing: -0.03em;
}

.dash-hero h1 span {
  color: #f5bc1c;
}

.dash-hero__sub {
  margin: 0 0 14px;
  max-width: 560px;
  font-size: 13.5px;
  line-height: 1.6;
  color: #dce9f7;
}

.dash-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 18px;
}

.chip {
  padding: 4px 11px;
  border-radius: 999px;
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 0.5px;
}

.chip--type {
  background: rgba(255, 255, 255, 0.16);
  color: #fff;
}

.chip--role {
  background: #f5bc1c;
  color: #062d5c;
}

.dash-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.hero-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 18px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 800;
  text-decoration: none;
  transition: transform 0.16s, background-color 0.16s;
}

.hero-btn--gold {
  background: #f5bc1c;
  color: #062d5c;
}

.hero-btn--gold:hover {
  background: #ffd047;
  transform: translateY(-1px);
}

.hero-btn--glass {
  background: rgba(6, 38, 78, 0.78);
  color: #fff;
  border: 1.5px solid rgba(255, 255, 255, 0.5);
}

.hero-btn--glass:hover {
  background: rgba(10, 56, 112, 0.94);
  transform: translateY(-1px);
}

.dash-hero__avatar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 18px;
  text-align: left;
}

.dash-hero__avatar .big-avatar {
  width: 38px;
  height: 38px;
  font-size: 13px;
}

.big-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.16);
  border: 3px solid #f5bc1c;
  color: #fff;
  font: 800 22px Manrope, sans-serif;
  display: grid;
  place-items: center;
  backdrop-filter: blur(6px);
}

.big-avatar--photo {
  object-fit: cover;
}

.dash-hero__avatar span {
  font-size: 12px;
  font-weight: 700;
  color: #e4eef9;
}

.dash-ribbon {
  position: absolute;
  right: 0;
  bottom: 0;
  z-index: 2;
  padding: 20px 28px 12px 58px;
  background: linear-gradient(155deg, transparent 22%, #f5bc1c 22.5%, #f5bc1c 27%, #062f60 27.5%);
  color: #fff;
  text-align: right;
  line-height: 1.2;
}

.dash-ribbon span {
  display: block;
  font-size: 11px;
  color: #dbeafe;
  font-style: italic;
}

.dash-ribbon strong {
  font: 700 13.5px Manrope, sans-serif;
  font-style: italic;
}

/* Strip */
.dash-strip-wrap {
  position: relative;
  z-index: 3;
  margin-top: -28px;
  margin-bottom: 24px;
}

.dash-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  box-shadow: var(--shadow-md);
  overflow: hidden;
}

.strip-cell {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 16px 18px;
  text-decoration: none;
  color: var(--ink);
  border-right: 1px solid var(--line);
  transition: background-color 0.16s;
}

.strip-cell:last-child {
  border-right: 0;
}

.strip-cell:hover {
  background: var(--surface-soft);
}

.strip-ico {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: var(--bdu-blue);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 18px;
  flex-shrink: 0;
}

.strip-ico--gold {
  background: #f5bc1c;
  color: #062d5c;
}

.strip-cell strong {
  display: block;
  font: 800 20px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .strip-cell strong {
  color: var(--ink);
}

.strip-cell small {
  display: block;
  font-size: 11.5px;
  color: var(--muted);
}

/* Main Grid */
.dash-body-wrap {
  padding: 4px 0 58px;
}

.dash-grid {
  display: grid;
  grid-template-columns: 1.25fr 0.75fr;
  gap: 22px;
  align-items: start;
}

.dash-main,
.dash-side {
  display: grid;
  gap: 20px;
}

.dash-side {
  background: var(--paper);
}

.panel-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  box-shadow: var(--shadow-sm);
  overflow: hidden;
}

.panel-card__header {
  background: linear-gradient(90deg, #062f60 0%, #0a468c 100%);
  color: #fff;
  padding: 13px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.panel-card__title {
  display: flex;
  align-items: center;
  gap: 9px;
}

.panel-card__title h2 {
  margin: 0;
  font: 800 16px Manrope, sans-serif;
}

.panel-card__link {
  color: #f5bc1c;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}

.panel-card__body {
  padding: 18px;
}

.panel-empty {
  text-align: center;
  padding: 20px 10px;
  color: var(--muted);
  font-size: 13px;
}

.panel-empty__actions {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 12px;
}

.my-items-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.my-item-tile {
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--surface);
  padding: 10px 8px;
  text-align: center;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  transition: transform 0.15s, border-color 0.15s;
}

.my-item-tile:hover {
  transform: translateY(-2px);
  border-color: var(--bdu-blue);
}

.my-item-tile__img {
  width: 100%;
  height: 76px;
  border-radius: 7px;
  overflow: hidden;
  background: var(--surface-soft);
}

.my-item-tile__img :deep(.item-image) {
  min-height: 76px;
}

.my-item-tile strong {
  font: 700 12px Manrope, sans-serif;
  color: var(--ink);
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.my-item-tile small {
  font-size: 10px;
  color: var(--muted);
}

.item-pill {
  margin-top: auto;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 700;
  color: #fff;
}

.pill--lost { background: #1e73e8; }
.pill--found { background: #269c5b; }

/* Categories */
.cat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.cat-tile {
  border: 1px solid var(--line);
  border-radius: 11px;
  padding: 12px;
  background: var(--surface);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.cat-tile__photo {
  width: 100%;
  height: 92px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid var(--line);
  background: #fff;
}

.cat-tile__photo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.my-item-tile__date {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.cat-tile__head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cat-tile__ico {
  width: 36px;
  height: 36px;
  border-radius: 9px;
  background: var(--surface);
  border: 1px solid var(--line);
  display: grid;
  place-items: center;
  font-size: 18px;
  flex-shrink: 0;
}

.cat-tile strong {
  display: block;
  font: 800 13px Manrope, sans-serif;
  color: var(--ink);
}

.cat-tile small {
  display: block;
  font-size: 11px;
  color: var(--muted);
}

.cat-tile__links {
  display: flex;
  gap: 6px;
  margin-top: auto;
}

.cat-tile__links a {
  padding: 4px 11px;
  border-radius: 999px;
  background: var(--surface);
  border: 1px solid var(--line);
  color: var(--bdu-blue);
  font-size: 11px;
  font-weight: 700;
  text-decoration: none;
}

.cat-tile__links a:hover {
  background: var(--bdu-navy);
  color: #fff;
  border-color: var(--bdu-navy);
}

/* Sidebar */
.side-nav-list {
  display: grid;
}

.side-nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  text-decoration: none;
  color: var(--ink);
  border-bottom: 1px solid var(--line);
  transition: background-color 0.15s;
}

.side-nav-item:last-child {
  border-bottom: 0;
}

.side-nav-item:hover {
  background: var(--surface-soft);
}

.side-nav-item--admin {
  background: #edf4fc;
}

:global(.dark-mode) .side-nav-item--admin {
  background: #122c4a;
}

.side-nav-ico {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #e8f1fb;
  color: var(--bdu-navy);
  display: grid;
  place-items: center;
  font-size: 15px;
  flex-shrink: 0;
}

.side-nav-item div {
  flex: 1;
  min-width: 0;
}

.side-nav-item strong {
  display: block;
  font: 700 13px Manrope, sans-serif;
}

.side-nav-item small {
  display: block;
  font-size: 11px;
  color: var(--muted);
}

.side-nav-arr {
  color: var(--bdu-blue);
  font-weight: 800;
}

.support-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-top: 4px solid #f5bc1c;
  border-radius: 14px;
  padding: 20px;
  box-shadow: var(--shadow-sm);
}

.support-card h3 {
  margin: 0 0 6px;
  font: 800 16px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .support-card h3 {
  color: var(--ink);
}

.support-card p {
  margin: 0 0 12px;
  font-size: 12.5px;
  color: var(--muted);
  line-height: 1.5;
}

.support-card ul {
  margin: 0 0 14px;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 6px;
  font-size: 12px;
  color: var(--ink);
}

.support-card__btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  padding: 10px 14px;
  border-radius: 8px;
  background: var(--bdu-navy);
  color: #fff;
  font-size: 12.5px;
  font-weight: 700;
  text-decoration: none;
}

.support-card__btn:hover {
  background: var(--bdu-blue);
}

@media (max-width: 1024px) {
  .dash-grid {
    grid-template-columns: 1fr;
  }

  .dash-strip {
    grid-template-columns: repeat(2, 1fr);
  }

  .strip-cell:nth-child(2) {
    border-right: 0;
  }

  .strip-cell:nth-child(1),
  .strip-cell:nth-child(2) {
    border-bottom: 1px solid var(--line);
  }
}

@media (max-width: 720px) {
  .dash-hero__inner {
    flex-direction: column;
    align-items: flex-start;
  }

  .dash-ribbon {
    display: none;
  }

  .my-items-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .cat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 520px) {
  .dash-strip,
  .cat-grid {
    grid-template-columns: 1fr;
  }

  .strip-cell {
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }

  .strip-cell:last-child {
    border-bottom: 0;
  }
}
</style>
