<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import BduIcon from '../components/common/BduIcon.vue'
import { useItemBoard } from '../stores/useItemBoard'

const {
  items,
  categories,
  locations,
  loading,
  error,
  filters,
  page,
  pageSize,
  totalPages,
  totalElements,
  reportPath,
  loadItems,
  updateFilters,
  goToPage,
  viewItem,
  claimItem,
} = useItemBoard('FOUND')

const VIEW_STORAGE_KEY = 'campusfind-browse-view-found'

function readStoredViewMode() {
  try {
    const saved = window.localStorage.getItem(VIEW_STORAGE_KEY)
    return saved === 'list' ? 'list' : 'grid'
  } catch {
    return 'grid'
  }
}

const viewMode = ref(readStoredViewMode())
const searchInput = ref(filters.search || '')
const mobileFiltersOpen = ref(false)
let searchDebounce = null

function setViewMode(mode) {
  viewMode.value = mode
  try {
    window.localStorage.setItem(VIEW_STORAGE_KEY, mode)
  } catch {
    // Ignore storage failures in restricted contexts.
  }
}

watch(
  () => filters.search,
  (next) => {
    if (next !== searchInput.value) searchInput.value = next || ''
  },
)

function onSearchInput() {
  window.clearTimeout(searchDebounce)
  searchDebounce = window.setTimeout(() => {
    updateFilters({ search: searchInput.value.trim() })
  }, 320)
}

function submitSearch() {
  window.clearTimeout(searchDebounce)
  updateFilters({ search: searchInput.value.trim() })
}

function clearSearch() {
  window.clearTimeout(searchDebounce)
  searchInput.value = ''
  updateFilters({ search: '' })
}

function selectCategory(id) {
  const value = id === '' ? '' : String(id)
  const next = String(filters.categoryId) === value ? '' : value
  updateFilters({ categoryId: next })
}

function resetAllFilters() {
  window.clearTimeout(searchDebounce)
  searchInput.value = ''
  updateFilters({
    search: '',
    categoryId: '',
    locationId: '',
    status: '',
    sort: 'newest',
    fromDate: '',
    toDate: '',
  })
}

const activeFilterChips = computed(() => {
  const chips = []
  if (filters.search) {
    chips.push({ key: 'search', label: `Search: "${filters.search}"`, clear: clearSearch })
  }
  if (filters.categoryId) {
    const match = categories.value.find(
      (cat) => String(cat.categoryId ?? cat.id) === String(filters.categoryId),
    )
    chips.push({
      key: 'categoryId',
      label: `Category: ${match?.categoryName || match?.name || filters.categoryId}`,
      clear: () => updateFilters({ categoryId: '' }),
    })
  }
  if (filters.locationId) {
    const match = locations.value.find(
      (loc) => String(loc.locationId ?? loc.id) === String(filters.locationId),
    )
    chips.push({
      key: 'locationId',
      label: `Location: ${match?.buildingName || filters.locationId}`,
      clear: () => updateFilters({ locationId: '' }),
    })
  }
  if (filters.status) {
    chips.push({
      key: 'status',
      label: `Status: ${formatEnumLabel(filters.status)}`,
      clear: () => updateFilters({ status: '' }),
    })
  }
  if (filters.fromDate) {
    chips.push({
      key: 'fromDate',
      label: `From: ${filters.fromDate}`,
      clear: () => updateFilters({ fromDate: '' }),
    })
  }
  if (filters.toDate) {
    chips.push({
      key: 'toDate',
      label: `To: ${filters.toDate}`,
      clear: () => updateFilters({ toDate: '' }),
    })
  }
  return chips
})

const activeFilterCount = computed(() => activeFilterChips.value.length)

const claimableOnPage = computed(() => items.value.filter(canClaimItem).length)

const resultRangeText = computed(() => {
  if (!totalElements.value) return '0 reports'
  const start = page.value * pageSize + 1
  const end = Math.min(totalElements.value, (page.value + 1) * pageSize)
  return `Showing ${start}–${end} of ${totalElements.value} reports`
})

const visiblePages = computed(() => {
  const total = totalPages.value
  const current = page.value
  if (total <= 5) return Array.from({ length: total }, (_, i) => i)
  const start = Math.max(0, Math.min(current - 2, total - 5))
  return Array.from({ length: 5 }, (_, i) => start + i)
})

function itemId(item) {
  return item.publicId ?? item.reportId ?? item.id
}

function itemTitle(item) {
  return item.itemName || item.name || 'Untitled item'
}

function itemStatus(item) {
  return String(item.status || 'FOUND').toUpperCase()
}

function canClaimItem(item) {
  return String(item.reportType || 'FOUND').toUpperCase() === 'FOUND'
    && !item.reportedByViewer
    && item.reviewStatus === 'APPROVED'
    && item.custodyStatus === 'RECEIVED_IN_OFFICE'
    && itemStatus(item) === 'IN_OFFICE'
}

function categoryName(item) {
  return item.categoryName || item.category?.categoryName || item.category?.name || 'Other'
}

function locationLabel(item) {
  if (item.locationName) return item.locationName
  const loc = item.location
  if (typeof loc === 'string') return loc
  if (loc?.buildingName) {
    return loc.roomNumber ? `${loc.buildingName} — ${loc.roomNumber}` : loc.buildingName
  }
  return item.buildingName || 'Location not listed'
}

function displayDate(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return new Intl.DateTimeFormat(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }).format(date)
}

function formatEnumLabel(value) {
  if (!value) return ''
  return String(value)
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

function categoryVisual(name) {
  const lower = String(name || '').toLowerCase()
  if (lower.includes('electr') || lower.includes('phone') || lower.includes('laptop')) {
    return { icon: 'layers', theme: 'cat--blue' }
  }
  if (lower.includes('doc') || lower.includes('id') || lower.includes('book') || lower.includes('card')) {
    return { icon: 'clipboard', theme: 'cat--amber' }
  }
  if (lower.includes('bag') || lower.includes('wallet') || lower.includes('purse')) {
    return { icon: 'box', theme: 'cat--indigo' }
  }
  if (lower.includes('key')) {
    return { icon: 'shield', theme: 'cat--teal' }
  }
  if (lower.includes('cloth') || lower.includes('shoe') || lower.includes('access')) {
    return { icon: 'tag', theme: 'cat--slate' }
  }
  return { icon: 'check', theme: 'cat--green' }
}

function statusBadgeClass(status) {
  const key = String(status || '').toLowerCase()
  if (key === 'in_office') return 'badge--office'
  if (key === 'claimed') return 'badge--claimed'
  if (key === 'returned') return 'badge--returned'
  if (key === 'closed') return 'badge--closed'
  return 'badge--found'
}

function cardDelayStyle(index) {
  const delay = 0.1 + Math.min(index, 5) * 0.08
  return { animationDelay: `${delay.toFixed(2)}s` }
}

onBeforeUnmount(() => {
  window.clearTimeout(searchDebounce)
})
</script>

<template>
  <section class="catalog-shell catalog-shell--found">
    <div class="ambient-orb ambient-orb--one" aria-hidden="true"></div>
    <div class="ambient-orb ambient-orb--two" aria-hidden="true"></div>

    <div class="catalog-container">
      <!-- Solid Emerald Gradient Hero Banner -->
      <header class="catalog-hero catalog-hero--found anim-1">
        <div class="catalog-hero__glow" aria-hidden="true"></div>
        <div class="catalog-hero__copy">
          <p class="hero-eyebrow">
            <span class="eyebrow-dot" aria-hidden="true"></span>
            GOOD PEOPLE, GOOD FINDS
          </p>
          <h1>Found items</h1>
          <p class="hero-lead">
            Browse verified items turned in across campus. If one belongs to you, open its details and submit an ownership claim with proof.
          </p>
        </div>

        <div class="catalog-hero__actions">
          <RouterLink class="hero-cta hero-cta--gold" :to="reportPath">
            <BduIcon name="plus" :size="16" />
            <span>Report a found item</span>
            <span aria-hidden="true">→</span>
          </RouterLink>
          <RouterLink class="hero-cta hero-cta--glass" to="/lost-items">
            <BduIcon name="search" :size="16" />
            <span>Browse lost items</span>
          </RouterLink>
        </div>
      </header>

      <!-- Solid Gradient Stat Strip -->
      <div class="stats-strip anim-2" aria-label="Found items summary">
        <div class="stat-tile stat-tile--green">
          <span class="stat-tile__label">Matching Reports</span>
          <strong class="stat-tile__value">{{ loading ? '…' : totalElements }}</strong>
        </div>
        <div class="stat-tile stat-tile--navy">
          <span class="stat-tile__label">Ready to Claim (Page)</span>
          <strong class="stat-tile__value">{{ loading ? '…' : claimableOnPage }}</strong>
        </div>
        <div class="stat-tile stat-tile--glass">
          <span class="stat-tile__label">Categories</span>
          <strong class="stat-tile__value">{{ categories.length || '—' }}</strong>
        </div>
        <div class="stat-tile stat-tile--glass">
          <span class="stat-tile__label">Active Filters</span>
          <strong class="stat-tile__value">{{ activeFilterCount }}</strong>
        </div>
      </div>

      <!-- Main Layout: Glassmorphism Sidebar + Results -->
      <div class="catalog-layout">
        <!-- Mobile Filter Trigger -->
        <div class="mobile-filter-bar">
          <button
            type="button"
            class="mobile-filter-btn"
            :aria-expanded="mobileFiltersOpen"
            aria-controls="found-filter-sidebar"
            @click="mobileFiltersOpen = !mobileFiltersOpen"
          >
            <BduIcon name="grid" :size="16" />
            <span>{{ mobileFiltersOpen ? 'Hide filters' : 'Filters' }}</span>
            <span v-if="activeFilterCount" class="filter-count-pill">{{ activeFilterCount }}</span>
          </button>
        </div>

        <!-- Glassmorphism Filter Sidebar -->
        <aside
          id="found-filter-sidebar"
          class="filter-sidebar anim-3"
          :class="{ 'filter-sidebar--open': mobileFiltersOpen }"
          aria-label="Filter found items"
        >
          <div class="sidebar-card">
            <div class="sidebar-card__head">
              <h2>
                <BduIcon name="search" :size="16" />
                <span>Refine results</span>
              </h2>
              <button
                v-if="activeFilterCount"
                type="button"
                class="reset-link"
                @click="resetAllFilters"
              >
                Reset all
              </button>
            </div>

            <!-- Category Pills -->
            <div class="filter-group">
              <span class="filter-label">Category</span>
              <div class="category-pills" role="group" aria-label="Filter by category">
                <button
                  type="button"
                  class="cat-pill"
                  :class="{ 'cat-pill--active': !filters.categoryId }"
                  :aria-pressed="!filters.categoryId"
                  @click="selectCategory('')"
                >
                  All categories
                </button>
                <button
                  v-for="cat in categories"
                  :key="cat.categoryId ?? cat.id"
                  type="button"
                  class="cat-pill"
                  :class="{ 'cat-pill--active': String(filters.categoryId) === String(cat.categoryId ?? cat.id) }"
                  :aria-pressed="String(filters.categoryId) === String(cat.categoryId ?? cat.id)"
                  @click="selectCategory(cat.categoryId ?? cat.id)"
                >
                  {{ cat.categoryName || cat.name }}
                </button>
              </div>
            </div>

            <!-- Location Select -->
            <div v-if="locations.length" class="filter-group">
              <label class="filter-label" for="found-location">Campus location</label>
              <select
                id="found-location"
                class="filter-control"
                :value="filters.locationId"
                @change="updateFilters({ locationId: $event.target.value })"
              >
                <option value="">All locations</option>
                <option
                  v-for="loc in locations"
                  :key="loc.locationId ?? loc.id"
                  :value="String(loc.locationId ?? loc.id)"
                >
                  {{ loc.buildingName }}{{ loc.roomNumber ? ` (${loc.roomNumber})` : '' }}
                </option>
              </select>
            </div>

            <!-- Status Select -->
            <div class="filter-group">
              <label class="filter-label" for="found-status">Status</label>
              <select
                id="found-status"
                class="filter-control"
                :value="filters.status"
                @change="updateFilters({ status: $event.target.value })"
              >
                <option value="">All statuses</option>
                <option value="IN_OFFICE">In office (claimable)</option>
                <option value="FOUND">Found</option>
                <option value="CLAIMED">Claimed</option>
                <option value="RETURNED">Returned</option>
                <option value="CLOSED">Closed</option>
              </select>
            </div>

            <!-- Date Range -->
            <div class="filter-group">
              <span class="filter-label">Incident date range</span>
              <div class="date-pair">
                <label class="date-field">
                  <span>From</span>
                  <input
                    class="filter-control"
                    type="date"
                    :value="filters.fromDate"
                    aria-label="Found items from date"
                    @change="updateFilters({ fromDate: $event.target.value })"
                  />
                </label>
                <label class="date-field">
                  <span>To</span>
                  <input
                    class="filter-control"
                    type="date"
                    :value="filters.toDate"
                    aria-label="Found items through date"
                    @change="updateFilters({ toDate: $event.target.value })"
                  />
                </label>
              </div>
            </div>
          </div>

          <!-- Cross-link Card -->
          <div class="sidebar-promo sidebar-promo--blue">
            <span class="promo-icon" aria-hidden="true">
              <BduIcon name="search" :size="18" />
            </span>
            <strong>Did you lose an item?</strong>
            <p>Don’t see your belonging here yet? Browse lost reports or submit one so officers can match it.</p>
            <RouterLink class="promo-link" to="/lost-items">
              Browse lost items →
            </RouterLink>
          </div>
        </aside>

        <!-- Main Results Column -->
        <div class="results-column">
          <!-- Modern Search Bar + Sort + Grid/List Toggle -->
          <div class="results-toolbar anim-4">
            <form class="modern-search" role="search" @submit.prevent="submitSearch">
              <BduIcon name="search" :size="18" class="modern-search__icon" />
              <input
                v-model="searchInput"
                type="search"
                placeholder="Search found items by name, brand, or description…"
                aria-label="Search found items"
                @input="onSearchInput"
              />
              <button
                v-if="searchInput"
                type="button"
                class="modern-search__clear"
                aria-label="Clear search"
                @click="clearSearch"
              >
                <BduIcon name="close" :size="16" />
              </button>
              <button type="submit" class="modern-search__submit">Search</button>
            </form>

            <div class="toolbar-controls">
              <label class="sort-wrap">
                <span class="sr-only">Sort found items</span>
                <select
                  class="sort-select"
                  :value="filters.sort"
                  aria-label="Sort found items"
                  @change="updateFilters({ sort: $event.target.value })"
                >
                  <option value="newest">Newest first</option>
                  <option value="oldest">Oldest first</option>
                </select>
              </label>

              <div class="view-toggle" role="group" aria-label="Results view layout">
                <button
                  type="button"
                  class="view-toggle__btn"
                  :class="{ 'view-toggle__btn--active': viewMode === 'grid' }"
                  :aria-pressed="viewMode === 'grid'"
                  aria-label="Grid view"
                  @click="setViewMode('grid')"
                >
                  <BduIcon name="grid" :size="16" />
                </button>
                <button
                  type="button"
                  class="view-toggle__btn"
                  :class="{ 'view-toggle__btn--active': viewMode === 'list' }"
                  :aria-pressed="viewMode === 'list'"
                  aria-label="List view"
                  @click="setViewMode('list')"
                >
                  <BduIcon name="list" :size="16" />
                </button>
              </div>
            </div>
          </div>

          <!-- Active Filter Chips & Results Count -->
          <div class="results-meta anim-5">
            <span class="results-count" aria-live="polite">
              {{ loading ? 'Loading found reports…' : resultRangeText }}
            </span>

            <div v-if="activeFilterChips.length" class="active-chips">
              <button
                v-for="chip in activeFilterChips"
                :key="chip.key"
                type="button"
                class="active-chip"
                :aria-label="`Remove filter ${chip.label}`"
                @click="chip.clear"
              >
                <span>{{ chip.label }}</span>
                <BduIcon name="close" :size="12" />
              </button>
            </div>
          </div>

          <!-- Loading Skeletons -->
          <div
            v-if="loading"
            class="items-surface"
            :class="viewMode === 'list' ? 'items-list' : 'items-grid'"
            role="status"
            aria-live="polite"
          >
            <span class="sr-only">Loading found items…</span>
            <div v-for="n in 6" :key="n" class="skeleton-card" :class="{ 'skeleton-card--list': viewMode === 'list' }">
              <div class="skeleton skeleton-media"></div>
              <div class="skeleton-body">
                <div class="skeleton skeleton-pill"></div>
                <div class="skeleton skeleton-title"></div>
                <div class="skeleton skeleton-line"></div>
                <div class="skeleton skeleton-line skeleton-line--short"></div>
              </div>
            </div>
          </div>

          <!-- Error State -->
          <div v-else-if="error" class="state-panel state-panel--error anim-5" role="alert">
            <span class="state-panel__icon state-panel__icon--error" aria-hidden="true">
              <BduIcon name="info" :size="26" />
            </span>
            <h2>Found items couldn’t be loaded</h2>
            <p>{{ error }}</p>
            <button type="button" class="state-btn state-btn--green" @click="loadItems">
              Try again
            </button>
          </div>

          <!-- Empty State -->
          <div v-else-if="items.length === 0" class="state-panel anim-5">
            <span class="state-panel__icon" aria-hidden="true">
              <BduIcon name="search" :size="26" />
            </span>
            <h2>No found item reports match</h2>
            <p>Adjust your search or filters, or post a Lost item report so finders and officers can match it.</p>
            <div class="state-panel__actions">
              <button
                v-if="activeFilterCount"
                type="button"
                class="state-btn state-btn--green"
                @click="resetAllFilters"
              >
                Reset filters
              </button>
              <RouterLink class="state-btn state-btn--ghost" to="/lost-items">
                See lost item reports →
              </RouterLink>
            </div>
          </div>

          <!-- Item Cards (Grid or List View) -->
          <div
            v-else
            class="items-surface"
            :class="viewMode === 'list' ? 'items-list' : 'items-grid'"
            aria-live="polite"
          >
            <article
              v-for="(item, index) in items"
              :key="itemId(item)"
              class="catalog-card"
              :class="{ 'catalog-card--list': viewMode === 'list' }"
              :style="cardDelayStyle(index)"
            >
              <!-- Privacy-safe Visual Header -->
              <button
                type="button"
                class="card-media"
                :class="categoryVisual(categoryName(item)).theme"
                :aria-label="`View details for ${itemTitle(item)}`"
                @click="viewItem(item)"
              >
                <div class="card-media__glow" aria-hidden="true"></div>
                <span class="card-media__icon" aria-hidden="true">
                  <BduIcon
                    v-if="categoryVisual(categoryName(item)).icon !== 'tag'"
                    :name="categoryVisual(categoryName(item)).icon"
                    :size="28"
                  />
                  <svg v-else viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M20.59 13.41 13.42 20.58a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82Z" />
                    <line x1="7" y1="7" x2="7.01" y2="7" />
                  </svg>
                </span>

                <span class="card-type-pill badge--found">FOUND</span>
                <span
                  v-if="itemStatus(item) !== 'FOUND'"
                  class="card-status-pill"
                  :class="statusBadgeClass(itemStatus(item))"
                >
                  <span v-if="canClaimItem(item)" class="pill-dot" aria-hidden="true"></span>
                  {{ formatEnumLabel(itemStatus(item)) }}
                </span>
              </button>

              <!-- Card Content -->
              <div class="card-body">
                <div class="card-meta">
                  <span class="card-cat-badge" :class="categoryVisual(categoryName(item)).theme">
                    {{ categoryName(item) }}
                  </span>
                  <span v-if="item.incidentDate || item.date || item.createdAt" class="card-date">
                    {{ displayDate(item.incidentDate || item.date || item.createdAt) }}
                  </span>
                </div>

                <h2 class="card-title">
                  <button type="button" class="card-title-btn" @click="viewItem(item)">
                    {{ itemTitle(item) }}
                  </button>
                </h2>

                <p class="card-desc">
                  {{ item.description || 'No description provided for this report.' }}
                </p>

                <div class="card-location">
                  <BduIcon name="pin" :size="14" />
                  <span>
                    {{ locationLabel(item) }}
                    <template v-if="item.campusName"> · {{ item.campusName }}</template>
                  </span>
                </div>

                <div class="card-footer">
                  <button type="button" class="card-view-btn" @click="viewItem(item)">
                    <span>View details</span>
                    <svg class="btn-arrow" viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                      <path d="M5 12h14m-6-6 6 6-6 6" />
                    </svg>
                  </button>

                  <button
                    v-if="canClaimItem(item)"
                    type="button"
                    class="card-claim-btn"
                    @click="claimItem(item)"
                  >
                    <BduIcon name="check" :size="14" />
                    <span>Claim</span>
                  </button>
                </div>
              </div>
            </article>
          </div>

          <!-- Modern Pagination -->
          <nav v-if="totalPages > 1 && !loading && !error" class="pagination-bar anim-6" aria-label="Found item pages">
            <button
              type="button"
              class="page-btn"
              :disabled="page === 0"
              @click="goToPage(page - 1)"
            >
              ← Previous
            </button>

            <div class="page-numbers">
              <button
                v-for="p in visiblePages"
                :key="p"
                type="button"
                class="page-num"
                :class="{ 'page-num--active': p === page }"
                :aria-current="p === page ? 'page' : undefined"
                @click="goToPage(p)"
              >
                {{ p + 1 }}
              </button>
            </div>

            <button
              type="button"
              class="page-btn"
              :disabled="page + 1 >= totalPages"
              @click="goToPage(page + 1)"
            >
              Next →
            </button>
          </nav>

          <!-- Crosslink Footer -->
          <div class="crosslink-row anim-6">
            <RouterLink class="crosslink-pill" to="/lost-items">
              <span>Still missing something? See lost item reports</span>
              <span aria-hidden="true">→</span>
            </RouterLink>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
/* ── Page Shell ── */
.catalog-shell {
  position: relative;
  min-height: 75vh;
  padding: 40px 24px 96px;
  background:
    radial-gradient(circle at 8% 4%, rgba(21, 128, 61, 0.08) 0%, transparent 40%),
    radial-gradient(circle at 92% 24%, rgba(14, 116, 144, 0.08) 0%, transparent 38%),
    linear-gradient(180deg, #f8fafc 0%, #f1f5fb 55%, #ffffff 100%);
  overflow-x: clip;
}

.ambient-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  pointer-events: none;
  z-index: 0;
  opacity: 0.45;
}

.ambient-orb--one {
  width: 360px;
  height: 360px;
  top: 90px;
  right: -100px;
  background: rgba(34, 197, 94, 0.16);
  animation: float 9s ease-in-out infinite;
}

.ambient-orb--two {
  width: 280px;
  height: 280px;
  bottom: 120px;
  left: -80px;
  background: rgba(59, 130, 246, 0.13);
  animation: float 11s ease-in-out infinite reverse;
}

.catalog-container {
  position: relative;
  z-index: 1;
  max-width: 1280px;
  margin: 0 auto;
}

/* ── Staggered Entrance Animations (0.1s - 0.6s) ── */
.anim-1 { animation: slideDown 0.45s var(--ease-out) 0.1s both; }
.anim-2 { animation: slideUp 0.5s var(--ease-out) 0.2s both; }
.anim-3 { animation: scaleIn 0.5s var(--ease-out) 0.3s both; }
.anim-4 { animation: slideUp 0.5s var(--ease-out) 0.4s both; }
.anim-5 { animation: fadeIn 0.55s var(--ease-out) 0.5s both; }
.anim-6 { animation: fadeIn 0.6s var(--ease-out) 0.6s both; }

/* ── Hero Banner (Solid Emerald Gradient) ── */
.catalog-hero {
  position: relative;
  overflow: hidden;
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 24px;
  flex-wrap: wrap;
  padding: 40px 42px;
  border-radius: var(--radius-2xl);
  color: #ffffff;
  box-shadow: var(--shadow-2xl);
  margin-bottom: 24px;
}

.catalog-hero--found {
  background: linear-gradient(135deg, #064e3b 0%, #15803d 52%, #0f766e 100%);
}

.catalog-hero__glow {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse at top right, rgba(74, 222, 128, 0.22), transparent 52%),
    radial-gradient(ellipse at bottom left, rgba(245, 188, 28, 0.15), transparent 55%);
  pointer-events: none;
}

.catalog-hero__copy {
  position: relative;
  z-index: 1;
  max-width: 620px;
}

.hero-eyebrow {
  margin: 0 0 10px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font: 700 11px 'DM Mono', monospace;
  letter-spacing: 0.14em;
  color: #ffd047;
  text-transform: uppercase;
}

.eyebrow-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #f5bc1c;
  animation: pulse 2s ease-in-out infinite;
}

.catalog-hero h1 {
  margin: 0 0 12px;
  font: 800 clamp(32px, 4vw, 48px) / 1.08 Manrope, sans-serif;
  letter-spacing: -0.03em;
  color: #ffffff;
}

.hero-lead {
  margin: 0;
  color: #ecfdf5;
  font-size: 15px;
  line-height: 1.65;
}

.catalog-hero__actions {
  position: relative;
  z-index: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.hero-cta {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 13px 22px;
  border-radius: var(--radius-full);
  font-size: 13.5px;
  font-weight: 800;
  text-decoration: none;
  box-shadow: var(--shadow-lg);
  transition: transform var(--transition-fast), box-shadow var(--transition-fast), background var(--transition-fast);
}

.hero-cta:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-xl);
}

.hero-cta--gold {
  background: linear-gradient(135deg, #ffd047 0%, #f5bc1c 100%);
  color: #0b2240;
}

.hero-cta--glass {
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.34);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  color: #ffffff;
}

.hero-cta--glass:hover {
  background: rgba(255, 255, 255, 0.22);
}

/* ── Stat Strip ── */
.stats-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 28px;
}

.stat-tile {
  padding: 18px 22px;
  border-radius: var(--radius-xl);
  display: flex;
  flex-direction: column;
  gap: 4px;
  box-shadow: var(--shadow-md);
  transition: transform var(--transition-base), box-shadow var(--transition-base);
}

.stat-tile:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-xl);
}

.stat-tile__label {
  font: 600 11px 'DM Mono', monospace;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.stat-tile__value {
  font: 800 28px Manrope, sans-serif;
  letter-spacing: -0.02em;
  line-height: 1.15;
}

.stat-tile--green {
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  color: #ffffff;
}

.stat-tile--navy {
  background: linear-gradient(135deg, #0a468c 0%, #062d5c 100%);
  color: #ffffff;
}

.stat-tile--green .stat-tile__label,
.stat-tile--navy .stat-tile__label {
  color: rgba(255, 255, 255, 0.86);
}

.stat-tile--glass {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border: 1px solid rgba(226, 232, 240, 0.9);
  color: #0f2744;
}

.stat-tile--glass .stat-tile__label {
  color: #475569;
}

/* ── Main Layout Grid ── */
.catalog-layout {
  display: grid;
  grid-template-columns: 290px minmax(0, 1fr);
  gap: 26px;
  align-items: start;
}

.mobile-filter-bar {
  display: none;
}

/* ── Filter Sidebar (Glassmorphism) ── */
.filter-sidebar {
  position: sticky;
  top: 94px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.sidebar-card {
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(226, 232, 240, 0.92);
  border-radius: var(--radius-2xl);
  padding: 22px;
  box-shadow: var(--shadow-lg);
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.sidebar-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-bottom: 14px;
  border-bottom: 1px solid #e2e8f0;
}

.sidebar-card__head h2 {
  margin: 0;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font: 800 16px Manrope, sans-serif;
  color: #0f2744;
}

.reset-link {
  border: 0;
  background: none;
  color: #15803d;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
  padding: 2px 4px;
}

.reset-link:hover {
  text-decoration: underline;
}

.filter-group {
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.filter-label {
  font: 700 11px 'DM Mono', monospace;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: #475569;
}

.category-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
  max-height: 220px;
  overflow-y: auto;
  padding: 2px;
}

.cat-pill {
  padding: 7px 12px;
  border-radius: var(--radius-full);
  border: 1px solid #cbd5e1;
  background: rgba(248, 250, 252, 0.9);
  color: #1e293b;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  transition: transform var(--transition-fast), background var(--transition-fast), border-color var(--transition-fast), color var(--transition-fast);
}

.cat-pill:hover {
  border-color: #16a34a;
  background: #f0fdf4;
  color: #14532d;
}

.cat-pill--active {
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  border-color: transparent;
  color: #ffffff;
  box-shadow: 0 4px 12px rgba(21, 128, 61, 0.25);
}

.filter-control {
  width: 100%;
  height: 42px;
  padding: 0 12px;
  border: 1.5px solid #cbd5e1;
  border-radius: var(--radius-lg);
  background: #ffffff;
  color: #0f2744;
  font-size: 13.5px;
  font-weight: 500;
  transition: border-color var(--transition-fast), box-shadow var(--transition-fast);
}

.filter-control:focus {
  outline: none;
  border-color: #15803d;
  box-shadow: 0 0 0 3px rgba(22, 163, 74, 0.16);
}

.date-pair {
  display: grid;
  gap: 10px;
}

.date-field {
  display: grid;
  gap: 4px;
}

.date-field span {
  font-size: 12px;
  font-weight: 600;
  color: #475569;
}

/* Sidebar Promo Card */
.sidebar-promo {
  padding: 22px;
  border-radius: var(--radius-2xl);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  display: flex;
  flex-direction: column;
  gap: 8px;
  box-shadow: var(--shadow-md);
}

.sidebar-promo--blue {
  background: linear-gradient(135deg, rgba(239, 246, 255, 0.96), rgba(219, 234, 254, 0.85));
  border: 1px solid #93c5fd;
}

.promo-icon {
  width: 38px;
  height: 38px;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
  color: #ffffff;
  display: grid;
  place-items: center;
}

.sidebar-promo strong {
  font: 800 15px Manrope, sans-serif;
  color: #0f2744;
}

.sidebar-promo p {
  margin: 0;
  color: #334155;
  font-size: 12.5px;
  line-height: 1.55;
}

.promo-link {
  margin-top: 4px;
  color: #1e40af;
  font-size: 13px;
  font-weight: 800;
  text-decoration: none;
}

.promo-link:hover {
  text-decoration: underline;
}

/* ── Results Toolbar ── */
.results-column {
  min-width: 0;
}

.results-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}

.modern-search {
  flex: 1 1 320px;
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 54px;
  padding: 6px 8px 6px 16px;
  border-radius: var(--radius-xl);
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border: 1.5px solid rgba(203, 213, 225, 0.9);
  box-shadow: var(--shadow-md);
  transition: border-color var(--transition-fast), box-shadow var(--transition-fast);
}

.modern-search:focus-within {
  border-color: #15803d;
  box-shadow: 0 0 0 4px rgba(22, 163, 74, 0.14), var(--shadow-lg);
}

.modern-search__icon {
  color: #15803d;
  flex-shrink: 0;
}

.modern-search input {
  flex: 1;
  min-width: 0;
  border: 0 !important;
  outline: 0 !important;
  box-shadow: none !important;
  background: transparent !important;
  color: #0f2744;
  font-size: 14px;
  font-weight: 500;
}

.modern-search input::placeholder {
  color: #64748b;
}

.modern-search__clear {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  border: 0;
  background: #f1f5f9;
  color: #475569;
  display: grid;
  place-items: center;
  cursor: pointer;
}

.modern-search__clear:hover {
  background: #e2e8f0;
  color: #0f2744;
}

.modern-search__submit {
  height: 40px;
  padding: 0 18px;
  border: 0;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  color: #ffffff;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: transform var(--transition-fast), box-shadow var(--transition-fast);
}

.modern-search__submit:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 16px rgba(21, 128, 61, 0.3);
}

.toolbar-controls {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sort-select {
  height: 54px;
  padding: 0 14px;
  border: 1.5px solid rgba(203, 213, 225, 0.9);
  border-radius: var(--radius-xl);
  background: rgba(255, 255, 255, 0.95);
  color: #0f2744;
  font-size: 13.5px;
  font-weight: 600;
  box-shadow: var(--shadow-sm);
  cursor: pointer;
}

.view-toggle {
  display: inline-flex;
  padding: 5px;
  border-radius: var(--radius-xl);
  background: rgba(255, 255, 255, 0.95);
  border: 1.5px solid rgba(203, 213, 225, 0.9);
  box-shadow: var(--shadow-sm);
  gap: 4px;
}

.view-toggle__btn {
  width: 40px;
  height: 40px;
  border: 0;
  border-radius: var(--radius-lg);
  background: transparent;
  color: #475569;
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: background var(--transition-fast), color var(--transition-fast);
}

.view-toggle__btn:hover {
  background: #f0fdf4;
  color: #14532d;
}

.view-toggle__btn--active {
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  color: #ffffff;
  box-shadow: 0 4px 10px rgba(21, 128, 61, 0.28);
}

/* ── Results Meta & Active Chips ── */
.results-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 18px;
}

.results-count {
  font-size: 13.5px;
  font-weight: 700;
  color: #334155;
}

.active-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.active-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 11px;
  border-radius: var(--radius-full);
  border: 1px solid #86efac;
  background: #f0fdf4;
  color: #14532d;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: background var(--transition-fast), border-color var(--transition-fast);
}

.active-chip:hover {
  background: #dcfce7;
  border-color: #4ade80;
}

/* ── Item Grid & List Layouts ── */
.items-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.items-list {
  display: grid;
  grid-template-columns: 1fr;
  gap: 14px;
}

/* ── Item Card (Glassmorphism + Hover Lift) ── */
.catalog-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: var(--radius-2xl);
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border: 1px solid rgba(226, 232, 240, 0.92);
  box-shadow: var(--shadow-md);
  animation: scaleIn 0.45s var(--ease-out) both;
  transition: transform var(--transition-base), box-shadow var(--transition-base), border-color var(--transition-base);
}

.catalog-card:hover {
  transform: translateY(-6px);
  border-color: rgba(22, 163, 74, 0.45);
  box-shadow: var(--shadow-2xl);
}

.catalog-card--list {
  display: grid;
  grid-template-columns: 200px minmax(0, 1fr);
  align-items: stretch;
}

.card-media {
  position: relative;
  display: grid;
  place-items: center;
  width: 100%;
  height: 158px;
  padding: 0;
  border: 0;
  cursor: pointer;
  overflow: hidden;
}

.catalog-card--list .card-media {
  height: 100%;
  min-height: 164px;
}

.card-media__glow {
  position: absolute;
  width: 160px;
  height: 160px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.5);
  filter: blur(28px);
  pointer-events: none;
}

.card-media__icon {
  position: relative;
  width: 60px;
  height: 60px;
  border-radius: var(--radius-xl);
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid rgba(255, 255, 255, 0.95);
  display: grid;
  place-items: center;
  box-shadow: var(--shadow-md);
  transition: transform var(--transition-base), box-shadow var(--transition-base);
}

.catalog-card:hover .card-media__icon {
  transform: scale(1.1) rotate(5deg);
  box-shadow: var(--shadow-lg);
}

.card-type-pill,
.card-status-pill {
  position: absolute;
  top: 12px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 11px;
  border-radius: var(--radius-full);
  font: 700 10.5px 'DM Mono', monospace;
  letter-spacing: 0.05em;
  text-transform: uppercase;
  box-shadow: var(--shadow-sm);
}

.card-type-pill { left: 12px; }
.card-status-pill { right: 12px; }

.pill-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #ffffff;
  animation: pulse 2s ease-in-out infinite;
}

.badge--found {
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  color: #ffffff;
}

.badge--office {
  background: linear-gradient(135deg, #0a468c 0%, #1d4ed8 100%);
  color: #ffffff;
}

.badge--claimed {
  background: linear-gradient(135deg, #b45309 0%, #92400e 100%);
  color: #ffffff;
}

.badge--returned {
  background: linear-gradient(135deg, #0f766e 0%, #115e59 100%);
  color: #ffffff;
}

.badge--closed {
  background: linear-gradient(135deg, #475569 0%, #334155 100%);
  color: #ffffff;
}

/* Category Gradient Themes */
.cat--green { background: linear-gradient(145deg, #f0fdf4 0%, #dcfce7 100%); color: #14532d; }
.cat--blue { background: linear-gradient(145deg, #eff6ff 0%, #dbeafe 100%); color: #1e40af; }
.cat--amber { background: linear-gradient(145deg, #fffbeb 0%, #fef3c7 100%); color: #78350f; }
.cat--indigo { background: linear-gradient(145deg, #eef2ff 0%, #dbeafe 100%); color: #312e81; }
.cat--teal { background: linear-gradient(145deg, #f0fdfa 0%, #ccfbf1 100%); color: #134e4a; }
.cat--slate { background: linear-gradient(145deg, #f8fafc 0%, #e2e8f0 100%); color: #1e293b; }

.card-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 18px;
  gap: 10px;
}

.card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}

.card-cat-badge {
  padding: 4px 10px;
  border-radius: var(--radius-full);
  font-size: 11px;
  font-weight: 700;
  border: 1px solid rgba(15, 23, 42, 0.08);
}

.card-date {
  color: #475569;
  font-size: 11.5px;
  font-weight: 600;
}

.card-title {
  margin: 0;
  font: 800 17px / 1.3 Manrope, sans-serif;
  letter-spacing: -0.02em;
}

.card-title-btn {
  padding: 0;
  border: 0;
  background: none;
  color: #0f2744;
  text-align: left;
  font: inherit;
  cursor: pointer;
}

.card-title-btn:hover {
  color: #15803d;
}

.card-desc {
  margin: 0;
  color: #475569;
  font-size: 13px;
  line-height: 1.55;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.catalog-card--list .card-desc {
  -webkit-line-clamp: 3;
}

.card-location {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #334155;
  font-size: 12.5px;
  font-weight: 600;
  margin-top: auto;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding-top: 12px;
  border-top: 1px solid #e2e8f0;
  flex-wrap: wrap;
}

.card-view-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 13px;
  border: 1.5px solid #cbd5e1;
  border-radius: var(--radius-lg);
  background: #ffffff;
  color: #0f2744;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
  transition: transform var(--transition-fast), border-color var(--transition-fast), color var(--transition-fast);
}

.card-view-btn:hover {
  transform: translateY(-2px);
  border-color: #15803d;
  color: #14532d;
}

.btn-arrow {
  transition: transform var(--transition-fast);
}

.card-view-btn:hover .btn-arrow {
  transform: translateX(3px);
}

.card-claim-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 9px 14px;
  border: 0;
  border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #15803d 0%, #0a468c 100%);
  color: #ffffff;
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(21, 128, 61, 0.24);
  transition: transform var(--transition-fast), box-shadow var(--transition-fast);
}

.card-claim-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 18px rgba(10, 70, 140, 0.3);
}

/* ── Skeleton Cards ── */
.skeleton-card {
  border-radius: var(--radius-2xl);
  overflow: hidden;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid #e2e8f0;
}

.skeleton-card--list {
  display: grid;
  grid-template-columns: 200px 1fr;
}

.skeleton-media {
  height: 158px;
  border-radius: 0;
}

.skeleton-card--list .skeleton-media {
  height: 100%;
  min-height: 164px;
}

.skeleton-body {
  padding: 18px;
  display: grid;
  gap: 10px;
}

.skeleton-pill { width: 92px; height: 22px; border-radius: var(--radius-full); }
.skeleton-title { width: 72%; height: 22px; }
.skeleton-line { width: 100%; height: 14px; }
.skeleton-line--short { width: 58%; }

/* ── Empty / Error Panels ── */
.state-panel {
  display: grid;
  justify-items: center;
  gap: 12px;
  padding: 54px 28px;
  border-radius: var(--radius-2xl);
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(14px);
  border: 1.5px dashed #cbd5e1;
  text-align: center;
  box-shadow: var(--shadow-md);
}

.state-panel--error {
  border-style: solid;
  border-color: #fecaca;
}

.state-panel__icon {
  width: 58px;
  height: 58px;
  border-radius: var(--radius-xl);
  background: #f0fdf4;
  color: #15803d;
  display: grid;
  place-items: center;
}

.state-panel__icon--error {
  background: #fef2f2;
  color: #b91c1c;
}

.state-panel h2 {
  margin: 0;
  font: 800 22px Manrope, sans-serif;
  color: #0f2744;
}

.state-panel p {
  margin: 0;
  max-width: 440px;
  color: #475569;
  font-size: 14px;
  line-height: 1.6;
}

.state-panel__actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  margin-top: 6px;
}

.state-btn {
  display: inline-flex;
  align-items: center;
  padding: 11px 18px;
  border-radius: var(--radius-lg);
  font-size: 13.5px;
  font-weight: 700;
  text-decoration: none;
  cursor: pointer;
  border: 1px solid transparent;
}

.state-btn--green {
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  color: #ffffff;
}

.state-btn--ghost {
  background: #ffffff;
  border-color: #cbd5e1;
  color: #0f2744;
}

/* ── Modern Pagination ── */
.pagination-bar {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 32px;
  padding: 12px 16px;
  border-radius: var(--radius-full);
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(226, 232, 240, 0.92);
  box-shadow: var(--shadow-md);
}

.page-numbers {
  display: flex;
  gap: 6px;
}

.page-btn,
.page-num {
  min-width: 38px;
  height: 38px;
  padding: 0 14px;
  border: 1px solid #cbd5e1;
  border-radius: var(--radius-full);
  background: #ffffff;
  color: #0f2744;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  transition: background var(--transition-fast), border-color var(--transition-fast), color var(--transition-fast);
}

.page-num {
  padding: 0;
}

.page-btn:hover:not(:disabled),
.page-num:hover:not(.page-num--active) {
  background: #f0fdf4;
  border-color: #4ade80;
  color: #14532d;
}

.page-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.page-num--active {
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  border-color: transparent;
  color: #ffffff;
}

.crosslink-row {
  margin-top: 28px;
  display: flex;
  justify-content: center;
}

.crosslink-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 11px 20px;
  border-radius: var(--radius-full);
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid #cbd5e1;
  color: #15803d;
  font-size: 13.5px;
  font-weight: 700;
  text-decoration: none;
  box-shadow: var(--shadow-sm);
  transition: transform var(--transition-fast), border-color var(--transition-fast);
}

.crosslink-pill:hover {
  transform: translateY(-2px);
  border-color: #16a34a;
}

/* Focus Accessibility */
.hero-cta:focus-visible,
.cat-pill:focus-visible,
.reset-link:focus-visible,
.filter-control:focus-visible,
.modern-search__clear:focus-visible,
.modern-search__submit:focus-visible,
.sort-select:focus-visible,
.view-toggle__btn:focus-visible,
.active-chip:focus-visible,
.card-media:focus-visible,
.card-title-btn:focus-visible,
.card-view-btn:focus-visible,
.card-claim-btn:focus-visible,
.page-btn:focus-visible,
.page-num:focus-visible,
.mobile-filter-btn:focus-visible,
.crosslink-pill:focus-visible,
.promo-link:focus-visible,
.state-btn:focus-visible {
  outline: 3px solid var(--bdu-gold, #f5bc1c);
  outline-offset: 2px;
}

/* ── Responsive Breakpoints ── */
@media (max-width: 1120px) {
  .items-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 960px) {
  .stats-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .catalog-layout {
    grid-template-columns: 1fr;
  }

  .mobile-filter-bar {
    display: block;
  }

  .mobile-filter-btn {
    width: 100%;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    padding: 13px 18px;
    border-radius: var(--radius-xl);
    border: 1.5px solid #cbd5e1;
    background: rgba(255, 255, 255, 0.94);
    backdrop-filter: blur(12px);
    color: #0f2744;
    font-size: 14px;
    font-weight: 700;
    cursor: pointer;
    box-shadow: var(--shadow-sm);
  }

  .filter-count-pill {
    min-width: 22px;
    height: 22px;
    padding: 0 7px;
    border-radius: var(--radius-full);
    background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
    color: #ffffff;
    font-size: 12px;
    display: inline-grid;
    place-items: center;
  }

  .filter-sidebar {
    position: static;
    display: none;
  }

  .filter-sidebar--open {
    display: flex;
  }
}

@media (max-width: 540px) {
  .catalog-shell {
    padding: 24px 14px 64px;
  }

  .catalog-hero {
    padding: 28px 20px;
    border-radius: var(--radius-xl);
  }

  .catalog-hero__actions {
    width: 100%;
    flex-direction: column;
  }

  .hero-cta {
    width: 100%;
    justify-content: center;
  }

  .stats-strip {
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  .stat-tile {
    padding: 14px 16px;
  }

  .stat-tile__value {
    font-size: 22px;
  }

  .items-grid {
    grid-template-columns: 1fr;
  }

  .catalog-card--list,
  .skeleton-card--list {
    grid-template-columns: 1fr;
  }

  .catalog-card--list .card-media {
    height: 150px;
    min-height: 0;
  }

  .toolbar-controls {
    width: 100%;
    justify-content: space-between;
  }

  .sort-wrap,
  .sort-select {
    flex: 1;
    width: 100%;
  }

  .modern-search__submit {
    padding: 0 13px;
  }

  .pagination-bar {
    border-radius: var(--radius-xl);
  }
}

@media (prefers-reduced-motion: reduce) {
  .ambient-orb,
  .anim-1,
  .anim-2,
  .anim-3,
  .anim-4,
  .anim-5,
  .anim-6,
  .eyebrow-dot,
  .pill-dot,
  .catalog-card {
    animation: none !important;
  }
}
</style>
