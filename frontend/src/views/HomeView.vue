<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import itemService from '../services/itemService'
import BduIcon from '../components/common/BduIcon.vue'

const auth = useAuthStore()
const router = useRouter()
const isAuth = computed(() => auth.isAuthenticated.value)
const categoryChoices = ref([])
const selectedCategoryId = ref('')
const categoryLoading = ref(true)
const activeFaq = ref(0)

const features = [
  { icon: 'megaphone', title: 'Report Lost or Found', desc: 'Create a campus item report', to: '/report-item' },
  { icon: 'search', title: 'Find an Item', desc: 'Browse found item reports', to: '/found-items' },
  { icon: 'check', title: 'Submit a Claim', desc: 'Prove ownership for review', to: '/found-items' },
  { icon: 'shield', title: 'Safe Handover', desc: 'Officer-reviewed item returns', to: '/#how-it-works' },
]

const steps = [
  { num: '01', title: 'Report Lost or Found', desc: 'Submit item details, category, campus location, incident date, and an optional photo.' },
  { num: '02', title: 'Search and Match Reports', desc: 'Browse approved found reports or check possible matches for your lost report.' },
  { num: '03', title: 'Officer Review and Handover', desc: 'Provide ownership evidence for officer review, then arrange a documented handover.' },
]

const campusHighlights = [
  { src: '/images/bdu-library.jpg', label: 'Main Library & Study Halls' },
  { src: '/images/bdu-engineering.jpg', label: 'Faculty of Engineering' },
  { src: '/images/bdu-courtyard.jpg', label: 'Academic Courtyards' },
  { src: '/images/bdu-fountain.jpg', label: 'Campus Grounds & Gardens' },
]

const faqs = [
  { q: 'How do I report a lost or found item?', a: 'Choose Report Item, select Lost or Found, add the item details and campus location, then submit your report.' },
  { q: 'How do I claim a found item?', a: 'Open an approved found report, submit a claim, and provide identifying ownership evidence for an officer to review.' },
  { q: 'Does an approved claim mean the item is returned?', a: 'No. An officer must verify your identity and record a separate physical handover.' },
  { q: 'Who can use CampusFind?', a: 'Students, staff, registered campus guests, and external users can register to report items and track claims.' },
]

function unwrapCategories(response) {
  if (Array.isArray(response)) return response
  if (Array.isArray(response?.content)) return response.content
  if (Array.isArray(response?.categories)) return response.categories
  return []
}

async function loadCategoryChoices() {
  try {
    categoryChoices.value = unwrapCategories(await itemService.getCategories())
  } catch {
    categoryChoices.value = []
  } finally {
    categoryLoading.value = false
  }
}

function browseCategory() {
  const categoryId = selectedCategoryId.value
  router.push(categoryId
    ? { name: 'FoundItems', query: { categoryId } }
    : { name: 'FoundItems' })
}

onMounted(async () => {
  await loadCategoryChoices()
})
</script>
<template>
  <div class="bdu-home">
    <!-- Hero Banner -->
    <section class="hero-banner">
      <img :src="'/images/bdu-campus-hero.jpg'" alt="Bahir Dar University campus overlooking Lake Tana" class="hero-banner__bg" />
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
            <RouterLink class="hero-btn hero-btn--glass" :to="isAuth ? '/report-item?type=LOST' : '/register'">
              <BduIcon name="edit" :size="15" /> Report Lost Item <span aria-hidden="true">→</span>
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
            <img :src="'/images/bdu-campus-gate.jpg'" alt="Bahir Dar University main campus entrance gate" />
          </div>
        </article>

        <!-- Right Card: Recent Items -->
        <article class="recent-card category-search-card">
          <div class="recent-card__header">
            <div class="recent-card__title">
              <BduIcon name="search" :size="18" />
              <h2>Find an item by category</h2>
            </div>
            <RouterLink to="/found-items" class="recent-card__viewall">Browse all <span aria-hidden="true">→</span></RouterLink>
          </div>
          <div class="recent-card__body">
            <p class="category-search-copy">Choose a category to browse approved found reports.</p>
            <form class="category-picker" @submit.prevent="browseCategory">
              <label class="sr-only" for="home-category-choice">Choose an item category</label>
              <select id="home-category-choice" v-model="selectedCategoryId" aria-label="Choose an item category">
                <option value="">{{ categoryLoading ? 'Loading categories…' : categoryChoices.length ? 'Choose a category' : 'No categories available' }}</option>
                <option v-for="category in categoryChoices" :key="category.categoryId ?? category.id" :value="String(category.categoryId ?? category.id)">
                  {{ category.categoryName || category.name }}
                </option>
              </select>
              <button class="button" type="submit">Browse category <span aria-hidden="true">→</span></button>
            </form>
            <div class="category-search-links">
              <RouterLink to="/lost-items">Browse lost reports</RouterLink>
              <RouterLink :to="isAuth ? '/report-item?type=FOUND' : '/register'">Report a found item</RouterLink>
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
          <RouterLink to="/#how-it-works" class="button">See how it works →</RouterLink>
          <RouterLink :to="{ name: 'Contact' }" class="faq-contact-link">Contact support ↗</RouterLink>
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

  </div>
</template>
<style scoped>
.bdu-home {
  background: linear-gradient(180deg, #f8fafc 0%, #ffffff 50%, #f1f5f9 100%);
  color: var(--ink);
}

.home-container {
  max-width: 1240px;
  width: calc(100% - 40px);
  margin: auto;
}

/* Hero Banner - Modern Gradient with Glassmorphism */
.hero-banner {
  position: relative;
  min-height: 520px;
  display: flex;
  align-items: center;
  overflow: hidden;
  background: linear-gradient(135deg, #0a468c 0%, #062f60 50%, #05224a 100%);
  color: #fff;
}

.hero-banner__bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 42%;
  opacity: 0.25;
  animation: subtle-zoom 20s ease-in-out infinite alternate;
}

@keyframes subtle-zoom {
  from { transform: scale(1); }
  to { transform: scale(1.05); }
}

.hero-banner__overlay {
  position: absolute;
  inset: 0;
  background: radial-gradient(ellipse at top right, rgba(59, 130, 246, 0.15), transparent 50%),
              radial-gradient(ellipse at bottom left, rgba(245, 188, 28, 0.08), transparent 60%);
}

.hero-banner__inner {
  position: relative;
  z-index: 2;
  padding: 64px 0 86px;
  animation: fadeIn 0.8s var(--ease-out);
}

.hero-banner__copy {
  max-width: 680px;
}

.hero-banner h1 {
  margin: 0 0 16px;
  font: 800 clamp(32px, 4vw, 52px) / 1.15 Manrope, sans-serif;
  letter-spacing: -0.04em;
  color: #fff;
  text-shadow: 0 2px 20px rgba(0, 0, 0, 0.3);
  animation: slideUp 0.6s var(--ease-out) 0.2s both;
}

.hero-banner h1 span {
  background: linear-gradient(135deg, #ffd047 0%, #f5bc1c 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.hero-banner__slogan {
  margin: 0 0 16px;
  font: 700 24px Manrope, sans-serif;
  font-style: italic;
  color: #e6effa;
  animation: slideUp 0.6s var(--ease-out) 0.3s both;
}

.hero-banner__desc {
  margin: 0 0 32px;
  max-width: 540px;
  font-size: 16px;
  line-height: 1.7;
  color: #cbd5e1;
  animation: slideUp 0.6s var(--ease-out) 0.4s both;
}

.hero-banner__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  animation: slideUp 0.6s var(--ease-out) 0.5s both;
}

.hero-btn {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 14px 28px;
  border-radius: var(--radius-full);
  font-size: 14px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--transition-base);
  box-shadow: var(--shadow-lg);
}

.hero-btn--gold {
  background: linear-gradient(135deg, #ffd047 0%, #f5bc1c 100%);
  color: #072244;
  box-shadow: 0 8px 24px rgba(245, 188, 28, 0.35);
}

.hero-btn--gold:hover {
  transform: translateY(-3px);
  box-shadow: 0 12px 32px rgba(245, 188, 28, 0.45);
}

.hero-btn--glass {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  border: 1.5px solid rgba(255, 255, 255, 0.3);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
}

.hero-btn--glass:hover {
  background: rgba(255, 255, 255, 0.15);
  border-color: rgba(255, 255, 255, 0.5);
  transform: translateY(-3px);
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.2);
}

.hero-quick-links {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  margin-top: 24px;
  animation: fadeIn 1s var(--ease-out) 0.6s both;
}

.hero-quick-links a {
  color: #ffd047;
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--transition-fast);
  padding: 4px 0;
  border-bottom: 2px solid transparent;
}

.hero-quick-links a:hover {
  color: #fff;
  border-bottom-color: #ffd047;
}

.hero-ribbon {
  position: absolute;
  right: 0;
  bottom: 0;
  z-index: 2;
  padding: 32px 40px 20px 72px;
  background: linear-gradient(155deg, transparent 20%, rgba(245, 188, 28, 0.95) 20.5%, rgba(245, 188, 28, 0.95) 26%, rgba(6, 47, 96, 0.95) 26.5%);
  backdrop-filter: blur(10px);
  color: #fff;
  text-align: right;
  line-height: 1.3;
  box-shadow: var(--shadow-xl);
  animation: slide-in-right 0.8s var(--ease-out) 0.7s both;
}

.hero-ribbon span {
  display: block;
  font-size: 13px;
  color: #e6effa;
  font-style: italic;
}

.hero-ribbon strong {
  font: 700 16px Manrope, sans-serif;
  font-style: italic;
  color: #fff;
  text-shadow: 0 2px 8px rgba(0, 0, 0, 0.2);
}

/* 4-Column Feature Strip - Glassmorphism Cards */
.feature-strip-wrap {
  position: relative;
  z-index: 3;
  margin-top: -48px;
  margin-bottom: 48px;
}

.feature-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.feature-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 24px 20px;
  text-decoration: none;
  color: var(--ink);
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.5);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-lg);
  transition: all var(--transition-base);
  animation: scaleIn 0.4s var(--ease-out) both;
}

.feature-item:nth-child(1) { animation-delay: 0.1s; }
.feature-item:nth-child(2) { animation-delay: 0.2s; }
.feature-item:nth-child(3) { animation-delay: 0.3s; }
.feature-item:nth-child(4) { animation-delay: 0.4s; }

.feature-item:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-xl);
  border-color: rgba(59, 130, 246, 0.3);
}

.feature-item__icon {
  width: 52px;
  height: 52px;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 22px;
  flex-shrink: 0;
  box-shadow: 0 4px 16px rgba(59, 130, 246, 0.3);
  transition: all var(--transition-base);
}

.feature-item:hover .feature-item__icon {
  transform: scale(1.1) rotate(5deg);
  box-shadow: 0 6px 24px rgba(59, 130, 246, 0.5);
}

.feature-item strong {
  display: block;
  font: 800 15px Manrope, sans-serif;
  color: var(--bdu-navy);
  margin-bottom: 4px;
}

.feature-item small {
  display: block;
  font-size: 12.5px;
  color: var(--muted);
  line-height: 1.5;
}

/* Lower Split Section - Modern Cards */
.split-section {
  padding: 16px 0 56px;
}

.split-grid {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  gap: 28px;
  align-items: stretch;
}

.about-card {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.95), rgba(248, 250, 252, 0.95));
  backdrop-filter: blur(12px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-2xl);
  padding: 32px;
  box-shadow: var(--shadow-lg);
  display: grid;
  grid-template-columns: 1fr 0.95fr;
  gap: 28px;
  align-items: center;
  transition: all var(--transition-base);
  animation: fadeIn 0.6s var(--ease-out) 0.5s both;
}

.about-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-2xl);
}

.about-card__text h2 {
  margin: 0 0 16px;
  font: 800 26px Manrope, sans-serif;
  color: var(--bdu-navy);
  letter-spacing: -0.02em;
}

.about-card__text p {
  margin: 0 0 24px;
  font-size: 14.5px;
  line-height: 1.7;
  color: var(--color-neutral-600);
}

.about-card__btn {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 12px 24px;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #0a468c 0%, #062f60 100%);
  color: #fff;
  font-size: 13.5px;
  font-weight: 700;
  text-decoration: none;
  box-shadow: 0 4px 16px rgba(10, 70, 140, 0.25);
  transition: all var(--transition-base);
}

.about-card__btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 24px rgba(10, 70, 140, 0.4);
}

.about-card__photo {
  height: 100%;
  min-height: 240px;
  border-radius: var(--radius-xl);
  overflow: hidden;
  border: 1px solid var(--line);
  box-shadow: var(--shadow-md);
  position: relative;
  transition: all var(--transition-base);
}

.about-card:hover .about-card__photo {
  box-shadow: var(--shadow-lg);
}

.about-card__photo img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.6s var(--ease-out);
}

.about-card:hover .about-card__photo img {
  transform: scale(1.05);
}

/* Recent Items Card - Gradient Header */
.recent-card {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.95), rgba(248, 250, 252, 0.95));
  backdrop-filter: blur(12px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-2xl);
  box-shadow: var(--shadow-lg);
  overflow: hidden;
  display: flex;
  flex-direction: column;
  transition: all var(--transition-base);
  animation: fadeIn 0.6s var(--ease-out) 0.6s both;
}

.recent-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-2xl);
}

.recent-card__header {
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
  color: #fff;
  padding: 16px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.15);
}

.recent-card__title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.recent-card__title h2 {
  margin: 0;
  font: 800 18px Manrope, sans-serif;
}

.recent-card__viewall {
  color: rgba(255, 255, 255, 0.9);
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--transition-fast);
  padding: 4px 8px;
  border-radius: var(--radius-md);
}

.recent-card__viewall:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.15);
}

.recent-card__body {
  padding: 24px;
  flex: 1;
  display: flex;
  align-items: center;
}

.recent-empty {
  width: 100%;
  text-align: center;
  padding: 32px 16px;
  color: var(--muted);
  font-size: 14px;
}

.recent-empty__cta {
  display: inline-block;
  margin-top: 12px;
  color: var(--color-primary-500);
  font-weight: 700;
  text-decoration: none;
  transition: color var(--transition-fast);
}

.recent-empty__cta:hover {
  color: var(--color-primary-600);
}

.recent-carousel {
  width: 100%;
  display: grid;
  grid-template-columns: 32px 1fr 32px;
  align-items: center;
  gap: 12px;
}

.carousel-arrow {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-lg);
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--color-primary-500);
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
  display: grid;
  place-items: center;
  box-shadow: var(--shadow-sm);
  transition: all var(--transition-fast);
}

.carousel-arrow:hover:not(:disabled) {
  background: var(--color-primary-50);
  border-color: var(--color-primary-300);
  transform: scale(1.1);
}

.carousel-arrow:disabled {
  opacity: 0.3;
  cursor: default;
}

.recent-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.recent-tile {
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  padding: 12px 10px;
  text-align: center;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  transition: all var(--transition-base);
  box-shadow: var(--shadow-xs);
}

.recent-tile:hover {
  transform: translateY(-4px);
  border-color: var(--color-primary-400);
  box-shadow: var(--shadow-md);
}

.recent-tile__img {
  width: 100%;
  height: 80px;
  border-radius: var(--radius-md);
  overflow: hidden;
  background: var(--color-neutral-100);
  box-shadow: var(--shadow-xs);
}

.recent-tile__img :deep(.item-image) {
  min-height: 80px;
}

.recent-tile__name {
  font: 700 12.5px Manrope, sans-serif;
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
  font-size: 11px;
  color: var(--muted);
}

.recent-tile__badge {
  margin-top: auto;
  padding: 4px 14px;
  border-radius: var(--radius-full);
  font-size: 11px;
  font-weight: 700;
  color: #fff;
  box-shadow: var(--shadow-xs);
}

.badge--lost { background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%); }
.badge--found { background: linear-gradient(135deg, #22c55e 0%, #16a34a 100%); }

/* How It Works & Gallery - Premium Layout */
.how-section {
  padding: 56px 0 64px;
  background: linear-gradient(180deg, transparent 0%, rgba(248, 250, 252, 0.6) 100%);
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 32px;
}

.section-head h2 {
  margin: 8px 0 0;
  font: 800 32px Manrope, sans-serif;
  color: var(--bdu-navy);
  letter-spacing: -0.03em;
}

.text-link {
  color: var(--color-primary-500);
  font-size: 14px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--transition-fast);
  padding: 4px 0;
  border-bottom: 2px solid transparent;
}

.text-link:hover {
  color: var(--color-primary-700);
  border-bottom-color: var(--color-primary-500);
}

.steps-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 40px;
}

.step-box {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-top: 4px solid transparent;
  border-radius: var(--radius-xl);
  padding: 28px;
  box-shadow: var(--shadow-md);
  transition: all var(--transition-base);
  animation: scaleIn 0.4s var(--ease-out) both;
  position: relative;
  overflow: hidden;
}

.step-box:nth-child(1) {
  border-top-color: #3b82f6;
  animation-delay: 0.1s;
}
.step-box:nth-child(2) {
  border-top-color: #22c55e;
  animation-delay: 0.2s;
}
.step-box:nth-child(3) {
  border-top-color: #f59e0b;
  animation-delay: 0.3s;
}

.step-box::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 100px;
  opacity: 0.03;
  pointer-events: none;
}

.step-box:nth-child(1)::before {
  background: linear-gradient(180deg, #3b82f6, transparent);
}
.step-box:nth-child(2)::before {
  background: linear-gradient(180deg, #22c55e, transparent);
}
.step-box:nth-child(3)::before {
  background: linear-gradient(180deg, #f59e0b, transparent);
}

.step-box:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-xl);
}

.step-box__num {
  display: inline-block;
  padding: 6px 12px;
  border-radius: var(--radius-md);
  background: rgba(59, 130, 246, 0.1);
  color: var(--bdu-navy);
  font: 700 12px 'DM Mono', monospace;
  margin-bottom: 14px;
  border: 1px solid rgba(59, 130, 246, 0.2);
}

.step-box:nth-child(2) .step-box__num {
  background: rgba(34, 197, 94, 0.1);
  border-color: rgba(34, 197, 94, 0.2);
}

.step-box:nth-child(3) .step-box__num {
  background: rgba(245, 158, 11, 0.1);
  border-color: rgba(245, 158, 11, 0.2);
}

.step-box h3 {
  margin: 0 0 10px;
  font: 800 18px Manrope, sans-serif;
  color: var(--ink);
  letter-spacing: -0.01em;
}

.step-box p {
  margin: 0;
  font-size: 14px;
  line-height: 1.7;
  color: var(--color-neutral-600);
}

.campus-gallery {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}

.gallery-tile {
  margin: 0;
  background: rgba(255, 255, 255, 0.95);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-xl);
  overflow: hidden;
  box-shadow: var(--shadow-md);
  transition: all var(--transition-base);
  animation: fadeIn 0.4s var(--ease-out) both;
}

.gallery-tile:nth-child(1) { animation-delay: 0.1s; }
.gallery-tile:nth-child(2) { animation-delay: 0.2s; }
.gallery-tile:nth-child(3) { animation-delay: 0.3s; }
.gallery-tile:nth-child(4) { animation-delay: 0.4s; }

.gallery-tile:hover {
  transform: translateY(-6px);
  box-shadow: var(--shadow-xl);
}

.gallery-tile img {
  width: 100%;
  height: 160px;
  object-fit: cover;
  display: block;
  transition: transform 0.6s var(--ease-out);
}

.gallery-tile:hover img {
  transform: scale(1.1);
}

.gallery-tile figcaption {
  padding: 14px 16px;
  font-size: 13px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.4;
}

/* FAQ - Modern Accordion Design */
.faq-section {
  padding: 32px 0 80px;
  background: linear-gradient(180deg, rgba(248, 250, 252, 0.6) 0%, #ffffff 100%);
}

.faq-layout {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: 40px;
  align-items: start;
}

.faq-intro h2 {
  margin: 12px 0 14px;
  font: 800 30px Manrope, sans-serif;
  color: var(--bdu-navy);
  letter-spacing: -0.02em;
}

.faq-intro p {
  margin: 0 0 24px;
  color: var(--color-neutral-600);
  font-size: 14.5px;
  line-height: 1.7;
}

.faq-contact-link {
  display: inline-flex;
  align-items: center;
  min-height: 48px;
  margin-left: 16px;
  color: var(--color-primary-500);
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--transition-fast);
  padding: 4px 0;
  border-bottom: 2px solid transparent;
}

.faq-contact-link:hover {
  color: var(--color-primary-700);
  border-bottom-color: var(--color-primary-500);
}

.faq-list {
  display: grid;
  gap: 12px;
}

.faq-item {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(226, 232, 240, 0.8);
  border-radius: var(--radius-xl);
  overflow: hidden;
  transition: all var(--transition-base);
  box-shadow: var(--shadow-sm);
  animation: fadeIn 0.4s var(--ease-out) both;
}

.faq-item:nth-child(1) { animation-delay: 0.1s; }
.faq-item:nth-child(2) { animation-delay: 0.2s; }
.faq-item:nth-child(3) { animation-delay: 0.3s; }
.faq-item:nth-child(4) { animation-delay: 0.4s; }

.faq-item:hover {
  box-shadow: var(--shadow-md);
}

.faq-item--open {
  border-color: rgba(59, 130, 246, 0.4);
  box-shadow: var(--shadow-lg);
}

.faq-trigger {
  width: 100%;
  padding: 18px 22px;
  border: 0;
  background: transparent;
  color: var(--ink);
  font: 700 14.5px Manrope, sans-serif;
  text-align: left;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  cursor: pointer;
  transition: all var(--transition-fast);
}

.faq-item--open .faq-trigger {
  color: var(--color-primary-600);
}

.faq-plus {
  font-size: 24px;
  color: var(--color-primary-500);
  font-weight: 300;
  transition: all var(--transition-base);
  width: 28px;
  height: 28px;
  border-radius: var(--radius-md);
  display: grid;
  place-items: center;
  background: rgba(59, 130, 246, 0.08);
  flex-shrink: 0;
}

.faq-item--open .faq-plus {
  transform: rotate(180deg);
  background: rgba(59, 130, 246, 0.15);
}

.faq-answer {
  margin: 0;
  padding: 0 22px 20px;
  font-size: 14px;
  line-height: 1.7;
  color: var(--color-neutral-600);
  animation: slideDown 0.3s var(--ease-out);
}

@keyframes slide-down {
  from {
    opacity: 0;
    transform: translateY(-8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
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

@keyframes slide-in-right {
  from {
    opacity: 0;
    transform: translateX(30px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

@media (max-width: 1024px) {
  .split-grid,
  .faq-layout {
    grid-template-columns: 1fr;
  }

  .feature-strip {
    grid-template-columns: repeat(2, 1fr);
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

  .hero-banner {
    min-height: 440px;
  }

  .hero-banner h1 {
    font-size: clamp(28px, 7vw, 36px);
  }
}

@media (max-width: 520px) {
  .feature-strip,
  .campus-gallery {
    grid-template-columns: 1fr;
  }

  .hero-banner__actions {
    flex-direction: column;
    width: 100%;
  }

  .hero-btn {
    width: 100%;
    justify-content: center;
  }
}
</style>

<style scoped>
/* Keep the category search as the data-driven action in the reference split layout. */
.category-search-copy {
  margin: 0 0 20px;
  color: var(--color-neutral-600);
  font-size: 14px;
  line-height: 1.7;
}

.category-picker {
  display: grid;
  gap: 14px;
}

.category-picker select {
  width: 100%;
  min-height: 50px;
  padding: 0 16px;
  border: 1.5px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  color: var(--ink);
  font-size: 14px;
  font-weight: 500;
  transition: all var(--transition-fast);
}

.category-picker select:focus {
  outline: none;
  border-color: var(--color-primary-400);
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

.category-picker .button {
  justify-self: start;
  min-height: 48px;
  padding: 12px 24px;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%);
  color: white;
  border: none;
  font-weight: 700;
  font-size: 14px;
  cursor: pointer;
  transition: all var(--transition-base);
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.25);
}

.category-picker .button:hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(59, 130, 246, 0.35);
}

.category-search-links {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  margin-top: 20px;
}

.category-search-links a {
  color: var(--color-primary-500);
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  transition: all var(--transition-fast);
  padding: 4px 0;
  border-bottom: 2px solid transparent;
}

.category-search-links a:hover {
  color: var(--color-primary-700);
  border-bottom-color: var(--color-primary-500);
}

@media (max-width: 600px) {
  .category-search-links {
    gap: 14px;
  }
}
</style>
