<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import itemService from '../services/itemService'
import ItemImage from '../components/items/ItemImage.vue'
import BduIcon from '../components/common/BduIcon.vue'

const auth = useAuthStore()
const router = useRouter()
const isAuth = computed(() => auth.isAuthenticated.value)
const darkMode = ref(false)

const recentItems = ref([])
const recentLoading = ref(true)
const carouselOffset = ref(0)
const activeFaq = ref(0)

const features = [
  {
    icon: 'megaphone',
    title: 'Report Lost Item',
    desc: 'Let us know what you lost',
    to: '/report-item?type=LOST',
  },
  {
    icon: 'search',
    title: 'Find an Item',
    desc: 'Search for found items',
    to: '/found-items',
  },
  {
    icon: 'check',
    title: 'Claim an Item',
    desc: 'Get back your item',
    to: '/found-items',
  },
  {
    icon: 'shield',
    title: 'Safe & Secure',
    desc: 'Your trust is our priority',
    to: '/#how-it-works',
  },
]

const steps = [
  {
    num: '01',
    title: 'Report Lost or Found',
    desc: 'Submit item name, category, campus building or location, incident date, and a photo so others can recognize it.',
  },
  {
    num: '02',
    title: 'Search & Match Reports',
    desc: 'Browse Found Items and Lost Items by category or location, or check suggested matches linked to your report.',
  },
  {
    num: '03',
    title: 'Officer Review & Handover',
    desc: 'Submit ownership proof on a found item. Campus officers verify the claim and record a documented physical handover.',
  },
]

const campusHighlights = [
  { src: '/images/bdu-library.jpg', label: 'Main Library & Study Halls' },
  { src: '/images/bdu-engineering.jpg', label: 'Faculty of Engineering' },
  { src: '/images/bdu-courtyard.jpg', label: 'Academic Courtyards' },
  { src: '/images/bdu-fountain.jpg', label: 'Campus Grounds & Gardens' },
]

const faqs = [
  {
    q: 'How do I report a lost or found item at BDU?',
    a: 'Click "Report Item" in the top bar (or log in first), choose whether the item is Lost or Found, select the category and campus location, and upload a photo if available.',
  },
  {
    q: 'How do I claim a found item that belongs to me?',
    a: 'Open the item from Browse Items (Found Items), click "Claim this item", and describe identifying details or attach ownership proof. An officer will review your claim before handover.',
  },
  {
    q: 'Where is the BDU Lost & Found Support Desk located?',
    a: 'Our support desk is at Bahir Dar University (Polytechnic / Main Campus), Computer Science Building, Room 102, open Monday – Friday from 8:30 AM – 5:00 PM.',
  },
  {
    q: 'Who can access the BDU Lost and Found Management System?',
    a: 'Students, university staff, registered campus guests, and community members can all register an account to report items and track claims.',
  },
]

const visibleRecent = computed(() => {
  if (!recentItems.value.length) return []
  const slice = recentItems.value.slice(carouselOffset.value, carouselOffset.value + 4)
  if (slice.length < 4 && recentItems.value.length > 4) {
    return [...slice, ...recentItems.value.slice(0, 4 - slice.length)]
  }
  return slice
})

function itemTitle(item) {
  return item.itemName || item.name || 'Campus Item'
}

function itemType(item) {
  return String(item.reportType || item.type || 'FOUND').toUpperCase()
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

function shiftCarousel(dir) {
  const len = recentItems.value.length
  if (len <= 4) return
  carouselOffset.value = (carouselOffset.value + dir + len) % len
}

function openItem(item) {
  const id = item.publicId ?? item.reportId ?? item.id
  if (id) router.push({ name: 'ItemDetails', params: { id } })
}

function toggleTheme() {
  darkMode.value = !darkMode.value
  document.documentElement.classList.toggle('dark-mode', darkMode.value)
  localStorage.setItem('campusfind-theme', darkMode.value ? 'dark' : 'light')
}

onMounted(async () => {
  const savedTheme = localStorage.getItem('campusfind-theme')
  darkMode.value = savedTheme
    ? savedTheme === 'dark'
    : window.matchMedia('(prefers-color-scheme: dark)').matches
  document.documentElement.classList.toggle('dark-mode', darkMode.value)

  try {
    const res = await itemService.listPublic({ size: 8 })
    const list = Array.isArray(res) ? res : res?.content || res?.items || []
    recentItems.value = list.slice(0, 8)
  } catch {
    recentItems.value = []
  } finally {
    recentLoading.value = false
  }
})
</script>

<template>
  <div class="bdu-home">
    <!-- Hero Banner -->
    <section class="hero-banner">
      <img src="/images/bdu-campus-hero.jpg" alt="Bahir Dar University campus overlooking Lake Tana" class="hero-banner__bg" />
      <div class="hero-banner__overlay"></div>

      <div class="home-container hero-banner__inner">
        <div class="hero-banner__copy">
          <h1>
            Bahir Dar University<br />
            <span>Lost and Found Management System</span>
          </h1>
          <p class="hero-banner__slogan">Report. Find. Reclaim.</p>
          <p class="hero-banner__desc">
            A trusted platform to report lost items, find found items, and get back what you have lost at BDU.
          </p>

          <div class="hero-banner__actions">
            <RouterLink class="hero-btn hero-btn--gold" to="/found-items">
              <BduIcon name="search" :size="15" /> Browse Items <span aria-hidden="true">→</span>
            </RouterLink>
            <RouterLink class="hero-btn hero-btn--glass" to="/report-item">
              <BduIcon name="edit" :size="15" /> Report an Item <span aria-hidden="true">→</span>
            </RouterLink>
          </div>

          <div v-if="isAuth" class="hero-quick-links">
            <RouterLink to="/dashboard">Go to My Dashboard →</RouterLink>
            <RouterLink to="/my-claims">My Claims</RouterLink>
            <RouterLink v-if="auth.isOfficer.value" to="/admin">
              {{ auth.isAdmin.value ? 'Admin Workspace' : 'Officer Workspace' }}
            </RouterLink>
          </div>
        </div>
      </div>

      <!-- Bottom-right diagonal BDU badge -->
      <div class="hero-ribbon" aria-hidden="true">
        <span>Together for a</span>
        <strong>Safe and Organized BDU</strong>
      </div>
    </section>

    <!-- 4-Column Feature Strip -->
    <section class="feature-strip-wrap">
      <div class="home-container">
        <div class="feature-strip">
          <RouterLink v-for="feat in features" :key="feat.title" :to="feat.to" class="feature-item">
            <span class="feature-item__icon"><BduIcon :name="feat.icon" :size="20" /></span>
            <div>
              <strong>{{ feat.title }}</strong>
              <small>{{ feat.desc }}</small>
            </div>
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- Main Split: About Our Service + Recent Items -->
    <section id="about" class="split-section">
      <div class="home-container split-grid">
        <!-- Left Card: About Our Service -->
        <article class="about-card">
          <div class="about-card__text">
            <h2>About Our Service</h2>
            <p>
              The <strong>BDU Lost and Found Management System</strong> is designed to help students, staff, and visitors report lost items, find found items, and claim them easily. Together, we can build a safer and more organized university community.
            </p>
            <RouterLink class="about-card__btn" to="/#how-it-works">
              Learn More <span aria-hidden="true">→</span>
            </RouterLink>
          </div>
          <div class="about-card__photo">
            <img src="/images/bdu-campus-gate.jpg" alt="Bahir Dar University main campus entrance gate" />
          </div>
        </article>

        <!-- Right Card: Recent Items -->
        <article class="recent-card">
          <div class="recent-card__header">
            <div class="recent-card__title">
              <BduIcon name="megaphone" :size="18" />
              <h2>Recent Items</h2>
            </div>
            <RouterLink to="/found-items" class="recent-card__viewall">
              View All <span aria-hidden="true">→</span>
            </RouterLink>
          </div>

          <div class="recent-card__body">
            <div v-if="recentLoading" class="recent-empty">Loading recent campus reports…</div>

            <div v-else-if="!recentItems.length" class="recent-empty">
              <p>No public lost or found reports have been posted yet.</p>
              <RouterLink to="/report-item" class="recent-empty__cta">Report an Item →</RouterLink>
            </div>

            <div v-else class="recent-carousel">
              <button
                type="button"
                class="carousel-arrow"
                aria-label="Previous items"
                :disabled="recentItems.length <= 4"
                @click="shiftCarousel(-1)"
              >
                ‹
              </button>

              <div class="recent-grid">
                <button
                  v-for="item in visibleRecent"
                  :key="item.publicId ?? item.reportId ?? item.id"
                  type="button"
                  class="recent-tile"
                  @click="openItem(item)"
                >
                  <div class="recent-tile__img">
                    <ItemImage :src="itemImage(item)" :alt="itemTitle(item)" />
                  </div>
                  <strong class="recent-tile__name">{{ itemTitle(item) }}</strong>
                  <small class="recent-tile__date"><BduIcon name="calendar" :size="11" /> {{ formatDate(item.incidentDate || item.createdAt) }}</small>
                  <span
                    class="recent-tile__badge"
                    :class="itemType(item) === 'LOST' ? 'badge--lost' : 'badge--found'"
                  >
                    {{ itemType(item) === 'LOST' ? 'Lost' : 'Found' }}
                  </span>
                </button>
              </div>

              <button
                type="button"
                class="carousel-arrow"
                aria-label="Next items"
                :disabled="recentItems.length <= 4"
                @click="shiftCarousel(1)"
              >
                ›
              </button>
            </div>
          </div>
        </article>
      </div>
    </section>

    <!-- How It Works & Campus Showcase -->
    <section id="how-it-works" class="how-section">
      <div class="home-container">
        <div class="section-head">
          <div>
            <p class="eyebrow">SIMPLE &amp; TRANSPARENT PROCESS</p>
            <h2>How BDU Lost &amp; Found Works</h2>
          </div>
          <RouterLink class="text-link" to="/found-items">Browse all reports →</RouterLink>
        </div>

        <div class="steps-grid">
          <article v-for="step in steps" :key="step.num" class="step-box">
            <span class="step-box__num">{{ step.num }}</span>
            <h3>{{ step.title }}</h3>
            <p>{{ step.desc }}</p>
          </article>
        </div>

        <div class="campus-gallery">
          <figure v-for="photo in campusHighlights" :key="photo.label" class="gallery-tile">
            <img :src="photo.src" :alt="photo.label" loading="lazy" />
            <figcaption>{{ photo.label }}</figcaption>
          </figure>
        </div>
      </div>
    </section>

    <!-- FAQ Section -->
    <section id="faq" class="faq-section">
      <div class="home-container faq-layout">
        <div class="faq-intro">
          <p class="eyebrow">FREQUENTLY ASKED QUESTIONS</p>
          <h2>Need help finding or claiming an item?</h2>
          <p>Review quick answers below or reach out to our campus support desk directly.</p>
          <RouterLink to="/contact" class="button">Contact Support Desk →</RouterLink>
        </div>

        <div class="faq-list">
          <article
            v-for="(faq, idx) in faqs"
            :key="faq.q"
            class="faq-item"
            :class="{ 'faq-item--open': activeFaq === idx }"
          >
            <button type="button" class="faq-trigger" @click="activeFaq = activeFaq === idx ? -1 : idx">
              <span>{{ faq.q }}</span>
              <span class="faq-plus" aria-hidden="true">{{ activeFaq === idx ? '−' : '+' }}</span>
            </button>
            <p v-if="activeFaq === idx" class="faq-answer">{{ faq.a }}</p>
          </article>
        </div>
      </div>
    </section>

    <button
      class="theme-toggle"
      type="button"
      @click="toggleTheme"
      :aria-label="darkMode ? 'Switch to light mode' : 'Switch to dark mode'"
      :title="darkMode ? 'Switch to light mode' : 'Switch to dark mode'"
    >
      <BduIcon :name="darkMode ? 'sun' : 'moon'" :size="18" />
    </button>
  </div>
</template>

<style scoped>
.bdu-home {
  background: #fff;
  color: var(--ink);
}

.home-container {
  max-width: 1240px;
  width: calc(100% - 40px);
  margin: auto;
}

/* Hero Banner */
.hero-banner {
  position: relative;
  min-height: 410px;
  display: flex;
  align-items: center;
  overflow: hidden;
  background: #062d5c;
  color: #fff;
}

.hero-banner__bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 42%;
}

.hero-banner__overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    95deg,
    rgba(5, 34, 74, 0.94) 0%,
    rgba(6, 45, 92, 0.84) 44%,
    rgba(6, 45, 92, 0.34) 76%,
    rgba(6, 45, 92, 0.16) 100%
  );
}

.hero-banner__inner {
  position: relative;
  z-index: 2;
  padding: 52px 0 74px;
}

.hero-banner__copy {
  max-width: 650px;
}

.hero-banner h1 {
  margin: 0 0 10px;
  font: 800 clamp(28px, 3.6vw, 44px) / 1.15 Manrope, sans-serif;
  letter-spacing: -0.03em;
  color: #fff;
}

.hero-banner h1 span {
  color: #f5bc1c;
}

.hero-banner__slogan {
  margin: 0 0 12px;
  font: 700 22px Manrope, sans-serif;
  font-style: italic;
  color: #ffffff;
}

.hero-banner__desc {
  margin: 0 0 24px;
  max-width: 500px;
  font-size: 14.5px;
  line-height: 1.65;
  color: #e4eef9;
}

.hero-banner__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.hero-btn {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 12px 22px;
  border-radius: 999px;
  font-size: 13.5px;
  font-weight: 800;
  text-decoration: none;
  transition: transform 0.18s, box-shadow 0.18s, background-color 0.18s;
}

.hero-btn--gold {
  background: #f5bc1c;
  color: #072244;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.22);
}

.hero-btn--gold:hover {
  background: #ffd047;
  transform: translateY(-2px);
}

.hero-btn--glass {
  background: rgba(6, 38, 78, 0.78);
  color: #fff;
  border: 1.5px solid rgba(255, 255, 255, 0.55);
}

.hero-btn--glass:hover {
  background: rgba(10, 56, 112, 0.92);
  transform: translateY(-2px);
}

.hero-quick-links {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 18px;
}

.hero-quick-links a {
  color: #f5bc1c;
  font-size: 12.5px;
  font-weight: 700;
  text-decoration: none;
}

.hero-quick-links a:hover {
  text-decoration: underline;
}

.hero-ribbon {
  position: absolute;
  right: 0;
  bottom: 0;
  z-index: 2;
  padding: 28px 34px 18px 66px;
  background: linear-gradient(155deg, transparent 22%, #f5bc1c 22.5%, #f5bc1c 27%, #062f60 27.5%);
  color: #fff;
  text-align: right;
  line-height: 1.25;
}

.hero-ribbon span {
  display: block;
  font-size: 12px;
  color: #dbeafe;
  font-style: italic;
}

.hero-ribbon strong {
  font: 700 15px Manrope, sans-serif;
  font-style: italic;
  color: #fff;
}

/* 4-Column Feature Strip */
.feature-strip-wrap {
  position: relative;
  z-index: 3;
  margin-top: -32px;
  margin-bottom: 26px;
}

.feature-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  box-shadow: var(--shadow-md);
  overflow: hidden;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 20px;
  text-decoration: none;
  color: var(--ink);
  border-right: 1px solid var(--line);
  transition: background-color 0.16s;
}

.feature-item:last-child {
  border-right: 0;
}

.feature-item:hover {
  background: var(--surface-soft);
}

.feature-item__icon {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: #0a468c;
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 19px;
  flex-shrink: 0;
}

.feature-item strong {
  display: block;
  font: 800 14.5px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .feature-item strong {
  color: var(--ink);
}

.feature-item small {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: var(--muted);
}

/* Lower Split Section */
.split-section {
  padding: 6px 0 42px;
}

.split-grid {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  gap: 22px;
  align-items: stretch;
}

.about-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 24px;
  box-shadow: var(--shadow-sm);
  display: grid;
  grid-template-columns: 1fr 0.95fr;
  gap: 20px;
  align-items: center;
}

.about-card__text h2 {
  margin: 0 0 10px;
  font: 800 22px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .about-card__text h2 {
  color: var(--ink);
}

.about-card__text p {
  margin: 0 0 18px;
  font-size: 13.5px;
  line-height: 1.65;
  color: var(--muted);
}

.about-card__btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 18px;
  border-radius: 8px;
  background: var(--bdu-navy);
  color: #fff;
  font-size: 12.5px;
  font-weight: 700;
  text-decoration: none;
}

.about-card__btn:hover {
  background: var(--bdu-blue);
}

.about-card__photo {
  height: 100%;
  min-height: 200px;
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid var(--line);
}

.about-card__photo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

/* Recent Items Card */
.recent-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  box-shadow: var(--shadow-sm);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.recent-card__header {
  background: linear-gradient(90deg, #062f60 0%, #0a468c 100%);
  color: #fff;
  padding: 13px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.recent-card__title {
  display: flex;
  align-items: center;
  gap: 9px;
}

.recent-card__title h2 {
  margin: 0;
  font: 800 17px Manrope, sans-serif;
}

.recent-card__viewall {
  color: #e6effa;
  font-size: 12.5px;
  font-weight: 700;
  text-decoration: none;
}

.recent-card__viewall:hover {
  color: #f5bc1c;
}

.recent-card__body {
  padding: 16px;
  flex: 1;
  display: flex;
  align-items: center;
}

.recent-empty {
  width: 100%;
  text-align: center;
  padding: 26px 12px;
  color: var(--muted);
  font-size: 13px;
}

.recent-empty__cta {
  display: inline-block;
  margin-top: 8px;
  color: var(--bdu-blue);
  font-weight: 700;
  text-decoration: none;
}

.recent-carousel {
  width: 100%;
  display: grid;
  grid-template-columns: 28px 1fr 28px;
  align-items: center;
  gap: 8px;
}

.carousel-arrow {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  border: 1px solid var(--line);
  background: var(--surface-soft);
  color: var(--bdu-blue);
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
  display: grid;
  place-items: center;
}

.carousel-arrow:disabled {
  opacity: 0.35;
  cursor: default;
}

.recent-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.recent-tile {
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
  transition: transform 0.16s, border-color 0.16s;
}

.recent-tile:hover {
  transform: translateY(-2px);
  border-color: var(--bdu-blue);
}

.recent-tile__img {
  width: 100%;
  height: 74px;
  border-radius: 7px;
  overflow: hidden;
  background: var(--surface-soft);
}

.recent-tile__img :deep(.item-image) {
  min-height: 74px;
}

.recent-tile__name {
  font: 700 12px Manrope, sans-serif;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
}

.recent-tile__date {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 10px;
  color: var(--muted);
}

.recent-tile__badge {
  margin-top: auto;
  padding: 3px 12px;
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 700;
  color: #fff;
}

.badge--lost { background: #1e73e8; }
.badge--found { background: #269c5b; }

/* How It Works & Gallery */
.how-section {
  padding: 36px 0 46px;
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}

.section-head h2 {
  margin: 6px 0 0;
  font: 800 26px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .section-head h2 {
  color: var(--ink);
}

.steps-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-bottom: 24px;
}

.step-box {
  background: var(--surface);
  border: 1px solid var(--line);
  border-top: 4px solid var(--bdu-blue);
  border-radius: 12px;
  padding: 20px;
  box-shadow: var(--shadow-sm);
}

.step-box__num {
  display: inline-block;
  padding: 4px 9px;
  border-radius: 6px;
  background: #e8f1fb;
  color: var(--bdu-navy);
  font: 700 11px 'DM Mono', monospace;
  margin-bottom: 10px;
}

.step-box h3 {
  margin: 0 0 6px;
  font: 800 16px Manrope, sans-serif;
  color: var(--ink);
}

.step-box p {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--muted);
}

.campus-gallery {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.gallery-tile {
  margin: 0;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.gallery-tile img {
  width: 100%;
  height: 140px;
  object-fit: cover;
  display: block;
}

.gallery-tile figcaption {
  padding: 10px 12px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink);
}

/* FAQ */
.faq-section {
  padding: 24px 0 64px;
}

.faq-layout {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: 28px;
  align-items: start;
}

.faq-intro h2 {
  margin: 8px 0 10px;
  font: 800 26px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .faq-intro h2 {
  color: var(--ink);
}

.faq-intro p {
  margin: 0 0 18px;
  color: var(--muted);
  font-size: 13.5px;
  line-height: 1.65;
}

.faq-list {
  display: grid;
  gap: 10px;
}

.faq-item {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 10px;
  overflow: hidden;
}

.faq-item--open {
  border-color: var(--bdu-blue);
}

.faq-trigger {
  width: 100%;
  padding: 15px 18px;
  border: 0;
  background: transparent;
  color: var(--ink);
  font: 700 13.5px Manrope, sans-serif;
  text-align: left;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  cursor: pointer;
}

.faq-plus {
  font-size: 18px;
  color: var(--bdu-blue);
}

.faq-answer {
  margin: 0;
  padding: 0 18px 16px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--muted);
}

.theme-toggle {
  position: fixed;
  right: 20px;
  bottom: 20px;
  z-index: 40;
  width: 42px;
  height: 42px;
  border-radius: 50%;
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--bdu-navy);
  box-shadow: var(--shadow-md);
  cursor: pointer;
  font-size: 18px;
  display: grid;
  place-items: center;
}

@media (max-width: 1024px) {
  .split-grid,
  .faq-layout {
    grid-template-columns: 1fr;
  }

  .feature-strip {
    grid-template-columns: repeat(2, 1fr);
  }

  .feature-item:nth-child(2) {
    border-right: 0;
  }

  .feature-item:nth-child(1),
  .feature-item:nth-child(2) {
    border-bottom: 1px solid var(--line);
  }

  .campus-gallery {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 720px) {
  .about-card,
  .steps-grid {
    grid-template-columns: 1fr;
  }

  .recent-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .hero-ribbon {
    display: none;
  }
}

@media (max-width: 520px) {
  .feature-strip,
  .campus-gallery {
    grid-template-columns: 1fr;
  }

  .feature-item {
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }

  .feature-item:last-child {
    border-bottom: 0;
  }
}
</style>
