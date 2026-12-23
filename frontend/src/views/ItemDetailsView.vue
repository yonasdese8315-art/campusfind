<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import ClaimForm from '../components/claims/ClaimForm.vue'
import BduIcon from '../components/common/BduIcon.vue'
import itemService from '../services/itemService'
import claimService from '../services/claimService'
import conversationService from '../services/conversationService'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const item = ref(null)
const matches = ref([])
const loading = ref(true)
const error = ref('')
const showClaim = ref(false)
const claimLoading = ref(false)
const claimError = ref('')
const claimSuccess = ref('')
const copiedLink = ref(false)
const messagingFinder = ref(false)
const messageError = ref('')

// Gallery & Lightbox state
const galleryImages = ref([])
const activeImageIndex = ref(0)
const imagesLoading = ref(false)
const lightboxOpen = ref(false)
const lightboxZoomed = ref(false)
const lightboxCloseBtn = ref(null)
const galleryTriggerBtn = ref(null)
let createdObjectUrls = []
let copyTimer = null

const reportId = computed(() => item.value?.publicId ?? item.value?.reportId ?? item.value?.id)
const shortReference = computed(() => {
  const raw = String(reportId.value ?? '')
  if (!raw) return '—'
  if (/^\d+$/.test(raw)) return `#${raw}`
  return `#${raw.slice(0, 8).toUpperCase()}`
})
const itemTitle = computed(() => item.value?.itemName || item.value?.name || 'Item report')
const reportType = computed(() => String(item.value?.reportType || item.value?.type || 'FOUND').toUpperCase())
const itemStatus = computed(() => String(item.value?.status || reportType.value).toUpperCase())
const reviewStatus = computed(() => String(item.value?.reviewStatus || '').toUpperCase())
const custodyStatus = computed(() => String(item.value?.custodyStatus || '').toUpperCase())

const isReportOwner = computed(() => {
  if (item.value?.reportedByViewer) return true
  const viewerId = auth.user.value?.userId ?? auth.user.value?.id
  const reporterId = item.value?.reporterUserId ?? item.value?.userId
  return viewerId != null && reporterId != null && String(viewerId) === String(reporterId)
})

const canViewPrivateReport = computed(
  () => isReportOwner.value || auth.isOfficer.value || auth.isAdmin.value,
)

const isOfficerOnly = computed(() => auth.isOfficer.value && !auth.isAdmin.value)

const categoryLabel = computed(
  () => item.value?.categoryName || item.value?.category?.categoryName || item.value?.category?.name || 'Other',
)

const campusLabel = computed(() => item.value?.campusName || '')
const locationCategoryLabel = computed(() => formatEnumLabel(item.value?.locationCategory))

const locationLabel = computed(() => {
  if (!item.value) return 'Not provided'
  if (item.value.buildingName) {
    return item.value.roomNumber
      ? `${item.value.buildingName} — ${item.value.roomNumber}`
      : item.value.buildingName
  }
  if (item.value.locationName) return item.value.locationName
  const loc = item.value.location
  if (typeof loc === 'string') return loc
  if (loc?.buildingName) {
    return loc.roomNumber ? `${loc.buildingName} — ${loc.roomNumber}` : loc.buildingName
  }
  return 'Not provided'
})

const incidentDateRaw = computed(() => item.value?.incidentDate || item.value?.date || item.value?.createdAt || '')
const incidentDateLabel = computed(() => formatDate(incidentDateRaw.value) || 'Not provided')
const reportedDateLabel = computed(() => formatDate(item.value?.createdAt) || '')
const reporterName = computed(() => item.value?.reporterName || item.value?.user?.fullName || '')

const activeImage = computed(() => galleryImages.value[activeImageIndex.value] || null)
const hasMultipleImages = computed(() => galleryImages.value.length > 1)

const canClaim = computed(
  () => reportType.value === 'FOUND'
    && !item.value?.reportedByViewer
    && !isReportOwner.value
    && reviewStatus.value === 'APPROVED'
    && custodyStatus.value === 'RECEIVED_IN_OFFICE'
    && itemStatus.value === 'IN_OFFICE',
)

const canMessageFinder = computed(
  () => isOfficerOnly.value
    && reportType.value === 'FOUND'
    && Boolean(item.value?.publicId)
    && reviewStatus.value !== 'REJECTED'
    && !['RETURNED', 'CLOSED'].includes(itemStatus.value),
)

const backRoute = computed(() => (reportType.value === 'LOST' ? '/lost-items' : '/found-items'))
const isLiveStatus = computed(() => ['LOST', 'FOUND', 'IN_OFFICE'].includes(itemStatus.value))

const statusBadgeClass = computed(() => {
  const key = itemStatus.value.toLowerCase()
  if (key === 'found') return 'badge--found'
  if (key === 'in_office') return 'badge--office'
  if (key === 'lost') return 'badge--lost'
  if (key === 'claimed') return 'badge--claimed'
  if (key === 'returned') return 'badge--returned'
  if (key === 'closed') return 'badge--closed'
  return 'badge--neutral'
})

const custodyBadgeLabel = computed(() => {
  if (!custodyStatus.value) return 'Not recorded'
  if (custodyStatus.value === 'RECEIVED_IN_OFFICE') return 'In Campus Office'
  if (custodyStatus.value === 'WITH_FINDER') return 'With Finder'
  return formatEnumLabel(custodyStatus.value)
})

const reviewBadgeLabel = computed(() => {
  if (!reviewStatus.value) return ''
  if (reviewStatus.value === 'PENDING_REVIEW') return 'Pending Review'
  return formatEnumLabel(reviewStatus.value)
})

const claimBlockedMessage = computed(() => {
  if (reportType.value !== 'FOUND' || canClaim.value) return ''
  if (isReportOwner.value) {
    return 'You submitted this found report. Claims can only be submitted by someone claiming ownership.'
  }
  if (itemStatus.value === 'RETURNED') {
    return 'This item has already been returned to its owner and is closed to new claims.'
  }
  if (itemStatus.value === 'CLAIMED') {
    return 'An ownership claim has already been approved for this item.'
  }
  if (itemStatus.value === 'CLOSED') {
    return 'This report is closed and is no longer accepting claims.'
  }
  if (reviewStatus.value === 'PENDING_REVIEW') {
    return 'This report is awaiting officer review before claims can be submitted.'
  }
  if (reviewStatus.value === 'REJECTED') {
    return 'This report was rejected during review and cannot be claimed.'
  }
  if (custodyStatus.value !== 'RECEIVED_IN_OFFICE') {
    return 'This item has not yet been received at the Campus Lost & Found Office. Check back once custody is confirmed.'
  }
  return `This item currently has status ${formatEnumLabel(itemStatus.value)} and is not accepting new claims.`
})

const emptyPhotoCaption = computed(() => {
  if (imagesLoading.value) return 'Loading authorized photo…'
  if (canViewPrivateReport.value) return 'No photo was attached to this report.'
  return 'For reporter privacy, uploaded item photos are visible only to the owner and campus officers.'
})

const categoryVisual = computed(() => {
  const name = categoryLabel.value.toLowerCase()
  if (name.includes('electr') || name.includes('phone') || name.includes('laptop')) {
    return { icon: 'layers', theme: 'visual--blue' }
  }
  if (name.includes('doc') || name.includes('id') || name.includes('book') || name.includes('card')) {
    return { icon: 'clipboard', theme: 'visual--amber' }
  }
  if (name.includes('bag') || name.includes('wallet') || name.includes('purse')) {
    return { icon: 'box', theme: 'visual--indigo' }
  }
  if (name.includes('key')) {
    return { icon: 'shield', theme: 'visual--teal' }
  }
  if (name.includes('cloth') || name.includes('shoe') || name.includes('access')) {
    return { icon: 'tag', theme: 'visual--slate' }
  }
  return { icon: reportType.value === 'LOST' ? 'search' : 'check', theme: reportType.value === 'LOST' ? 'visual--blue' : 'visual--green' }
})

function formatEnumLabel(value) {
  if (!value) return ''
  return String(value)
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

function formatDate(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return new Intl.DateTimeFormat(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }).format(date)
}

function revokeGalleryUrls() {
  for (const url of createdObjectUrls) {
    URL.revokeObjectURL(url)
  }
  createdObjectUrls = []
  galleryImages.value = []
  activeImageIndex.value = 0
}

function selectImage(index) {
  if (index < 0 || index >= galleryImages.value.length) return
  activeImageIndex.value = index
  lightboxZoomed.value = false
}

function prevImage() {
  if (!galleryImages.value.length) return
  activeImageIndex.value = (activeImageIndex.value - 1 + galleryImages.value.length) % galleryImages.value.length
  lightboxZoomed.value = false
}

function nextImage() {
  if (!galleryImages.value.length) return
  activeImageIndex.value = (activeImageIndex.value + 1) % galleryImages.value.length
  lightboxZoomed.value = false
}

async function openLightbox(index = activeImageIndex.value) {
  if (!galleryImages.value.length) return
  activeImageIndex.value = index
  lightboxZoomed.value = false
  lightboxOpen.value = true
  document.body.style.overflow = 'hidden'
  await nextTick()
  lightboxCloseBtn.value?.focus()
}

function closeLightbox() {
  if (!lightboxOpen.value) return
  lightboxOpen.value = false
  lightboxZoomed.value = false
  document.body.style.overflow = ''
  nextTick(() => {
    galleryTriggerBtn.value?.focus()
  })
}

function handleKeydown(event) {
  if (!lightboxOpen.value) return
  if (event.key === 'Escape') {
    event.preventDefault()
    closeLightbox()
  } else if (event.key === 'ArrowLeft' && hasMultipleImages.value) {
    event.preventDefault()
    prevImage()
  } else if (event.key === 'ArrowRight' && hasMultipleImages.value) {
    event.preventDefault()
    nextImage()
  }
}

async function copyShareLink() {
  try {
    await navigator.clipboard.writeText(window.location.href)
    copiedLink.value = true
    window.clearTimeout(copyTimer)
    copyTimer = window.setTimeout(() => {
      copiedLink.value = false
    }, 2400)
  } catch {
    copiedLink.value = false
  }
}

async function loadAuthorizedGallery(numericReportId) {
  imagesLoading.value = true
  try {
    const metadata = await itemService.getReportImages(numericReportId)
    const imageList = Array.isArray(metadata) ? metadata : []
    if (!imageList.length) return

    const results = await Promise.allSettled(
      imageList.map(async (img, idx) => {
        const imageId = img?.imageId ?? img?.id
        if (!imageId) return null
        const blob = await itemService.getReportImageContent(numericReportId, imageId)
        if (!blob) return null
        const url = URL.createObjectURL(blob)
        createdObjectUrls.push(url)
        return {
          id: imageId,
          url,
          alt: `${itemTitle.value} — photo ${idx + 1}`,
          name: img?.fileName || img?.originalFilename || `Photo ${idx + 1}`,
        }
      }),
    )
    galleryImages.value = results
      .filter((entry) => entry.status === 'fulfilled' && entry.value)
      .map((entry) => entry.value)
  } catch {
    // Gracefully fall back to the empty/privacy visual stage when authorized images cannot be fetched.
  } finally {
    imagesLoading.value = false
  }
}

async function loadItem() {
  closeLightbox()
  revokeGalleryUrls()
  loading.value = true
  error.value = ''
  messageError.value = ''
  claimError.value = ''
  claimSuccess.value = ''
  showClaim.value = false

  try {
    const routeId = String(route.params.id)
    item.value = /^\d+$/.test(routeId)
      ? await itemService.getById(routeId)
      : await itemService.getPublicById(routeId)

    const numericReportId = item.value?.reportId ?? item.value?.id
    if (canViewPrivateReport.value && /^\d+$/.test(String(numericReportId ?? ''))) {
      await loadAuthorizedGallery(numericReportId)
    }

    showClaim.value = route.query.claim === '1' && auth.isAuthenticated.value && canClaim.value
    matches.value = []
  } catch (requestError) {
    error.value = requestError.message || 'Please check the report link and try again.'
  } finally {
    loading.value = false
  }
}

async function submitClaim(payload) {
  claimLoading.value = true
  claimError.value = ''
  try {
    const result = await claimService.create(payload)
    claimSuccess.value = result?.evidenceUploadError
      ? `Your claim was submitted, but the evidence file could not be uploaded: ${result.evidenceUploadError}`
      : 'Your claim has been submitted as PENDING for officer review.'
    showClaim.value = false
  } catch (requestError) {
    claimError.value = requestError.message
  } finally {
    claimLoading.value = false
  }
}

async function messageFinder() {
  if (!item.value?.publicId || messagingFinder.value) return
  messagingFinder.value = true
  messageError.value = ''
  const safeName = itemTitle.value.replace(/[\r\n]+/g, ' ').trim()
  const caseStatus = item.value?.reviewStatus || item.value?.status || 'UNKNOWN'
  try {
    const conversation = await conversationService.create({
      itemReportId: item.value.publicId,
      message: `Case item: ${safeName}\nCase status: ${caseStatus}\nCase type: FOUND REPORT\n\nI’m contacting you about this found-item report. Please reply here if you have any questions.`,
    })
    await router.push({
      name: 'Messages',
      query: {
        conversation: conversation.publicId,
        caseItemName: safeName,
        caseStatus,
        caseType: 'FOUND_REPORT',
      },
    })
  } catch (requestError) {
    messageError.value = requestError.message || 'Could not start a conversation with the finder.'
  } finally {
    messagingFinder.value = false
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
  loadItem()
})

watch(() => route.params.id, loadItem)

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleKeydown)
  window.clearTimeout(copyTimer)
  document.body.style.overflow = ''
  revokeGalleryUrls()
})
</script>

<template>
  <section class="detail-shell">
    <div class="detail-bg-orb detail-bg-orb--one" aria-hidden="true"></div>
    <div class="detail-bg-orb detail-bg-orb--two" aria-hidden="true"></div>

    <div class="detail-container">
      <!-- Top Navigation Bar -->
      <nav class="detail-topbar anim-1" aria-label="Breadcrumb">
        <RouterLink class="back-pill" :to="backRoute">
          <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M19 12H5m6 6-6-6 6-6" />
          </svg>
          <span>Back to {{ reportType === 'LOST' ? 'lost' : 'found' }} items</span>
        </RouterLink>

        <div v-if="item && !loading && !error" class="topbar-actions">
          <button
            type="button"
            class="copy-pill"
            :class="{ 'copy-pill--done': copiedLink }"
            @click="copyShareLink"
          >
            <svg v-if="copiedLink" viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M20 6 9 17l-5-5" />
            </svg>
            <svg v-else viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71" />
              <path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71" />
            </svg>
            <span>{{ copiedLink ? 'Link copied' : 'Copy link' }}</span>
          </button>
          <span class="sr-only" aria-live="polite">
            {{ copiedLink ? 'Item link copied to clipboard.' : '' }}
          </span>
        </div>
      </nav>

      <!-- Loading Skeleton State -->
      <div v-if="loading" class="detail-loading" role="status" aria-live="polite">
        <span class="sr-only">Loading item details…</span>
        <div class="detail-grid">
          <div class="skeleton skeleton-gallery"></div>
          <div class="skeleton-stack">
            <div class="skeleton skeleton-badge"></div>
            <div class="skeleton skeleton-title"></div>
            <div class="skeleton skeleton-text"></div>
            <div class="skeleton skeleton-text skeleton-text--short"></div>
            <div class="skeleton skeleton-card"></div>
            <div class="skeleton skeleton-button"></div>
          </div>
        </div>
      </div>

      <!-- Error State -->
      <div v-else-if="error" class="state-card state-card--error anim-2" role="alert">
        <div class="state-icon state-icon--error" aria-hidden="true">
          <svg viewBox="0 0 24 24" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="12" cy="12" r="9" />
            <path d="M12 8v4m0 4h.01" />
          </svg>
        </div>
        <h1>Item couldn’t be loaded</h1>
        <p>{{ error }}</p>
        <div class="state-actions">
          <button type="button" class="action-btn action-btn--primary" @click="loadItem">
            Try again
          </button>
          <RouterLink class="action-btn action-btn--ghost" :to="backRoute">
            Browse items
          </RouterLink>
        </div>
      </div>

      <!-- Main Item Details Content -->
      <div v-else-if="item" class="detail-content">
        <!-- Hero Stat Strip (Solid Gradients) -->
        <div class="stat-strip anim-2" aria-label="Report summary">
          <div
            class="summary-tile"
            :class="reportType === 'LOST' ? 'summary-tile--blue' : 'summary-tile--green'"
          >
            <span class="summary-tile__label">Report Type</span>
            <strong class="summary-tile__value">{{ reportType }}</strong>
          </div>
          <div class="summary-tile summary-tile--navy">
            <span class="summary-tile__label">Reference</span>
            <strong class="summary-tile__value">{{ shortReference }}</strong>
          </div>
          <div class="summary-tile summary-tile--glass">
            <span class="summary-tile__label">Category</span>
            <strong class="summary-tile__value">{{ categoryLabel }}</strong>
          </div>
          <div class="summary-tile summary-tile--glass">
            <span class="summary-tile__label">Incident Date</span>
            <strong class="summary-tile__value">{{ incidentDateLabel }}</strong>
          </div>
        </div>

        <!-- Main Split Grid: Gallery + Info Panel -->
        <div class="detail-grid">
          <!-- Left Column: Large Image Gallery -->
          <div class="gallery-column anim-3">
            <div class="gallery-card">
              <div class="gallery-stage">
                <!-- Authorized Photo(s) View -->
                <template v-if="activeImage">
                  <button
                    ref="galleryTriggerBtn"
                    type="button"
                    class="gallery-trigger"
                    :aria-label="`Open fullscreen view for ${activeImage.alt}`"
                    @click="openLightbox(activeImageIndex)"
                  >
                    <img
                      :src="activeImage.url"
                      :alt="activeImage.alt"
                      class="gallery-main-img"
                    />
                    <span class="gallery-zoom-hint" aria-hidden="true">
                      <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
                        <polyline points="15 3 21 3 21 9" />
                        <polyline points="9 21 3 21 3 15" />
                        <line x1="21" y1="3" x2="14" y2="10" />
                        <line x1="3" y1="21" x2="10" y2="14" />
                      </svg>
                      Enlarge photo
                    </span>
                  </button>

                  <!-- Prev / Next Stage Arrows -->
                  <button
                    v-if="hasMultipleImages"
                    type="button"
                    class="stage-nav stage-nav--prev"
                    aria-label="Previous photo"
                    @click.stop="prevImage"
                  >
                    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                      <path d="m15 18-6-6 6-6" />
                    </svg>
                  </button>
                  <button
                    v-if="hasMultipleImages"
                    type="button"
                    class="stage-nav stage-nav--next"
                    aria-label="Next photo"
                    @click.stop="nextImage"
                  >
                    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                      <path d="m9 18 6-6-6-6" />
                    </svg>
                  </button>

                  <span class="gallery-counter" aria-live="polite">
                    {{ activeImageIndex + 1 }} / {{ galleryImages.length }}
                  </span>
                </template>

                <!-- Privacy / No-Photo Placeholder Stage -->
                <div
                  v-else
                  class="gallery-placeholder"
                  :class="categoryVisual.theme"
                  role="img"
                  :aria-label="`${itemTitle}; ${emptyPhotoCaption}`"
                >
                  <div class="placeholder-glow" aria-hidden="true"></div>
                  <div class="placeholder-icon" aria-hidden="true">
                    <span v-if="imagesLoading" class="btn-spinner btn-spinner--dark"></span>
                    <BduIcon v-else-if="categoryVisual.icon !== 'tag'" :name="categoryVisual.icon" :size="40" />
                    <svg v-else viewBox="0 0 24 24" width="40" height="40" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                      <path d="M20.59 13.41 13.42 20.58a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82Z" />
                      <line x1="7" y1="7" x2="7.01" y2="7" />
                    </svg>
                  </div>
                  <strong class="placeholder-title">
                    {{ imagesLoading ? 'Loading photo…' : canViewPrivateReport ? 'No photo attached' : 'Protected item photo' }}
                  </strong>
                  <p class="placeholder-copy">{{ emptyPhotoCaption }}</p>
                </div>

                <!-- Overlay Report Type Pill -->
                <span
                  class="stage-type-badge"
                  :class="reportType === 'LOST' ? 'badge--lost' : 'badge--found'"
                >
                  {{ reportType === 'LOST' ? 'Lost Report' : 'Found Report' }}
                </span>
              </div>

              <!-- Thumbnail Strip (when multiple photos exist) -->
              <div v-if="hasMultipleImages" class="gallery-thumbs" role="list" aria-label="Item photo thumbnails">
                <button
                  v-for="(img, idx) in galleryImages"
                  :key="img.id"
                  type="button"
                  role="listitem"
                  class="thumb-btn"
                  :class="{ 'thumb-btn--active': idx === activeImageIndex }"
                  :aria-label="`Show photo ${idx + 1}`"
                  :aria-pressed="idx === activeImageIndex"
                  @click="selectImage(idx)"
                >
                  <img :src="img.url" :alt="img.alt" />
                </button>
              </div>

              <!-- Gallery Footer Meta -->
              <div class="gallery-footer">
                <div class="gallery-footer__item">
                  <BduIcon name="shield" :size="15" />
                  <span>{{ canViewPrivateReport ? 'Authorized private preview' : 'Privacy-protected public listing' }}</span>
                </div>
                <button
                  v-if="activeImage"
                  type="button"
                  class="gallery-open-btn"
                  @click="openLightbox(activeImageIndex)"
                >
                  Fullscreen view
                </button>
              </div>
            </div>

            <!-- Contact Finder / Campus Office Glassmorphism Card -->
            <aside class="contact-card anim-5" aria-labelledby="contact-finder-heading">
              <div class="contact-card__head">
                <span class="contact-card__icon" :class="reportType === 'LOST' ? 'icon--blue' : 'icon--green'" aria-hidden="true">
                  <BduIcon name="message" :size="20" />
                </span>
                <div>
                  <p class="contact-card__eyebrow">
                    {{ isOfficerOnly && reportType === 'FOUND' ? 'OFFICER ACTION' : 'SAFE COMMUNICATION' }}
                  </p>
                  <h2 id="contact-finder-heading">
                    <template v-if="isOfficerOnly && reportType === 'FOUND'">Contact finder</template>
                    <template v-else-if="isReportOwner">Your report privacy</template>
                    <template v-else-if="reportType === 'LOST'">Spotted this item?</template>
                    <template v-else>Contact finder via Campus Office</template>
                  </h2>
                </div>
              </div>

              <!-- Officer viewing a FOUND item -->
              <template v-if="isOfficerOnly && reportType === 'FOUND'">
                <p class="contact-card__text">
                  <template v-if="reporterName">
                    Reported by <strong>{{ reporterName }}</strong>.
                  </template>
                  Start a recorded officer-to-finder conversation about custody, verification, or handover details.
                </p>
                <p v-if="messageError" class="inline-alert inline-alert--error" role="alert">{{ messageError }}</p>
                <button
                  v-if="canMessageFinder"
                  type="button"
                  class="action-btn action-btn--navy"
                  :disabled="messagingFinder"
                  @click="messageFinder"
                >
                  <span v-if="messagingFinder" class="btn-spinner" aria-hidden="true"></span>
                  <BduIcon v-else name="send" :size="15" />
                  <span>{{ messagingFinder ? 'Opening thread…' : 'Message finder' }}</span>
                </button>
                <p v-else class="contact-card__muted">
                  Messaging is closed because this report is rejected, returned, or closed.
                </p>
              </template>

              <!-- Report Owner -->
              <template v-else-if="isReportOwner">
                <p class="contact-card__text">
                  Your personal contact details are never exposed publicly. Campus officers will reach you through Messages or notifications when updates occur.
                </p>
                <div class="contact-card__actions">
                  <RouterLink class="action-btn action-btn--ghost" to="/my-reports">
                    Manage my reports
                  </RouterLink>
                  <RouterLink class="action-btn action-btn--navy" to="/messages">
                    Open messages
                  </RouterLink>
                </div>
              </template>

              <!-- Public / Regular User viewing LOST item -->
              <template v-else-if="reportType === 'LOST'">
                <p class="contact-card__text">
                  Personal contact details are hidden for safety. If you found this item, submit a found report or notify the Lost &amp; Found Office with reference <strong>{{ shortReference }}</strong>.
                </p>
                <div class="contact-card__actions">
                  <RouterLink
                    class="action-btn action-btn--green"
                    :to="auth.isAuthenticated.value ? '/report-item?type=FOUND' : { name: 'Login', query: { redirect: '/report-item?type=FOUND' } }"
                  >
                    <BduIcon name="plus" :size="15" />
                    <span>Report found match</span>
                  </RouterLink>
                  <RouterLink class="action-btn action-btn--ghost" :to="{ name: 'Contact' }">
                    Contact office
                  </RouterLink>
                </div>
              </template>

              <!-- Public / Regular User / Admin viewing FOUND item -->
              <template v-else>
                <p class="contact-card__text">
                  Finder identity is kept private to protect campus members. To ask about this item or arrange verified pickup, reach the Lost &amp; Found Office referencing <strong>{{ shortReference }}</strong>.
                </p>
                <div class="contact-channels">
                  <a href="tel:+251976521278" class="channel-chip">
                    <BduIcon name="phone" :size="14" />
                    <span>0976521278</span>
                  </a>
                  <a href="mailto:adisu@gmail.com" class="channel-chip">
                    <BduIcon name="mail" :size="14" />
                    <span>adisu@gmail.com</span>
                  </a>
                </div>
                <div class="contact-card__actions">
                  <RouterLink class="action-btn action-btn--navy" :to="{ name: 'Contact' }">
                    <BduIcon name="headset" :size="15" />
                    <span>Contact Campus Office</span>
                  </RouterLink>
                  <RouterLink v-if="auth.isAuthenticated.value" class="action-btn action-btn--ghost" to="/messages">
                    Messages
                  </RouterLink>
                </div>
              </template>
            </aside>
          </div>

          <!-- Right Column: Details, Status Badges, Claim Action -->
          <article class="info-card anim-4">
            <div class="info-accent" :class="reportType === 'LOST' ? 'accent--blue' : 'accent--green'" aria-hidden="true"></div>

            <div class="info-body">
              <!-- Gradient Status Badges Row -->
              <div class="badge-row">
                <span class="status-badge" :class="statusBadgeClass">
                  <span v-if="isLiveStatus" class="status-dot" aria-hidden="true"></span>
                  {{ formatEnumLabel(itemStatus) }}
                </span>

                <span class="category-badge">
                  {{ categoryLabel }}
                </span>

                <span v-if="custodyStatus" class="meta-badge" :class="custodyStatus === 'RECEIVED_IN_OFFICE' ? 'meta-badge--verified' : 'meta-badge--pending'">
                  <BduIcon :name="custodyStatus === 'RECEIVED_IN_OFFICE' ? 'check' : 'box'" :size="13" />
                  {{ custodyBadgeLabel }}
                </span>

                <span v-if="canViewPrivateReport && reviewBadgeLabel" class="meta-badge meta-badge--neutral">
                  {{ reviewBadgeLabel }}
                </span>
              </div>

              <h1 class="detail-title">{{ itemTitle }}</h1>

              <p class="detail-description">
                {{ item.description || 'No additional description was provided for this report.' }}
              </p>

              <!-- Private Verification Details (Owner / Officer / Admin only) -->
              <section v-if="canViewPrivateReport && item.verificationDetails" class="private-box">
                <div class="private-box__head">
                  <BduIcon name="shield" :size="16" />
                  <h2>Private verification details</h2>
                </div>
                <p>{{ item.verificationDetails }}</p>
                <small>Visible only to the report owner, officers, and admins.</small>
              </section>

              <!-- Structured Location & Report Metadata -->
              <div class="meta-panel">
                <h2 class="meta-panel__title">Report details</h2>
                <dl class="meta-grid">
                  <div class="meta-row">
                    <dt>
                      <BduIcon name="pin" :size="14" />
                      <span>Campus location</span>
                    </dt>
                    <dd>
                      <strong>{{ locationLabel }}</strong>
                      <span v-if="campusLabel || locationCategoryLabel" class="meta-sub">
                        {{ [campusLabel, locationCategoryLabel].filter(Boolean).join(' · ') }}
                      </span>
                    </dd>
                  </div>

                  <div class="meta-row">
                    <dt>
                      <BduIcon name="calendar" :size="14" />
                      <span>Incident date</span>
                    </dt>
                    <dd><strong>{{ incidentDateLabel }}</strong></dd>
                  </div>

                  <div v-if="reportedDateLabel" class="meta-row">
                    <dt>
                      <BduIcon name="clipboard" :size="14" />
                      <span>Reported on</span>
                    </dt>
                    <dd><strong>{{ reportedDateLabel }}</strong></dd>
                  </div>

                  <div v-if="canViewPrivateReport && item.locationDetail" class="meta-row">
                    <dt>
                      <BduIcon name="info" :size="14" />
                      <span>Location note</span>
                    </dt>
                    <dd><strong>{{ item.locationDetail }}</strong></dd>
                  </div>

                  <div v-if="reporterName" class="meta-row">
                    <dt>
                      <BduIcon name="user" :size="14" />
                      <span>Reported by</span>
                    </dt>
                    <dd><strong>{{ reporterName }}</strong></dd>
                  </div>
                </dl>
              </div>

              <!-- Claim Success Banner -->
              <div v-if="claimSuccess" class="inline-alert inline-alert--success" role="status">
                <BduIcon name="check" :size="18" />
                <div>
                  <p>{{ claimSuccess }}</p>
                  <RouterLink to="/my-claims" class="alert-link">Track my claims →</RouterLink>
                </div>
              </div>

              <!-- Animated Claim CTA Section -->
              <div v-if="canClaim && !showClaim" class="claim-cta-box anim-6">
                <div class="claim-cta-copy">
                  <strong>Is this item yours?</strong>
                  <span>Submit proof of ownership so a campus officer can verify and arrange a safe handover.</span>
                </div>

                <RouterLink
                  v-if="!auth.isAuthenticated.value"
                  class="claim-cta-btn"
                  :to="{ name: 'Login', query: { redirect: route.fullPath } }"
                >
                  <BduIcon name="user" :size="18" />
                  <span>Log in to claim</span>
                  <svg class="cta-arrow" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M5 12h14m-6-6 6 6-6 6" />
                  </svg>
                </RouterLink>

                <button
                  v-else
                  type="button"
                  class="claim-cta-btn"
                  @click="showClaim = true"
                >
                  <BduIcon name="check" :size="18" />
                  <span>Claim this item</span>
                  <svg class="cta-arrow" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                    <path d="M5 12h14m-6-6 6 6-6 6" />
                  </svg>
                </button>
              </div>

              <!-- Non-claimable Info Note -->
              <div v-else-if="claimBlockedMessage" class="inline-alert inline-alert--info">
                <BduIcon name="info" :size="18" />
                <p>{{ claimBlockedMessage }}</p>
              </div>

              <!-- Integrated Claim Form -->
              <Transition name="claim-reveal">
                <div v-if="showClaim" class="claim-form-shell">
                  <ClaimForm
                    :item="item"
                    :submitting="claimLoading"
                    :error="claimError"
                    @submit="submitClaim"
                    @cancel="showClaim = false"
                  />
                </div>
              </Transition>

              <!-- Officer Safety Assurance Strip -->
              <div class="trust-note">
                <BduIcon name="shield" :size="15" />
                <span>All approved claims require identity verification and a documented physical handover at the Campus Lost &amp; Found Office.</span>
              </div>
            </div>
          </article>
        </div>

        <!-- Possible Item Matches -->
        <section v-if="matches.length" class="matches-card anim-6" aria-labelledby="matches-heading">
          <div class="matches-head">
            <h2 id="matches-heading">Possible item matches</h2>
            <p>Matches are suggested connections between lost and found reports — they do not prove ownership or automatically approve claims.</p>
          </div>
          <ul class="matches-list">
            <li v-for="match in matches" :key="match.matchId ?? match.id" class="match-row">
              <span>Match #{{ match.matchId ?? match.id }} · {{ formatEnumLabel(match.matchStatus || 'SUGGESTED') }}</span>
              <strong v-if="match.matchScore != null" class="match-score">{{ match.matchScore }}%</strong>
            </li>
          </ul>
        </section>
      </div>
    </div>

    <!-- Modern Fullscreen Lightbox -->
    <Teleport to="body">
      <Transition name="lightbox-fade">
        <div
          v-if="lightboxOpen && activeImage"
          class="lightbox-backdrop"
          role="dialog"
          aria-modal="true"
          aria-label="Item photo lightbox"
          @click.self="closeLightbox"
        >
          <div class="lightbox-toolbar">
            <span class="lightbox-counter">{{ activeImageIndex + 1 }} / {{ galleryImages.length }}</span>
            <span class="lightbox-caption">{{ activeImage.name }}</span>
            <div class="lightbox-controls">
              <button
                type="button"
                class="lightbox-btn"
                :aria-label="lightboxZoomed ? 'Zoom out' : 'Zoom in'"
                @click="lightboxZoomed = !lightboxZoomed"
              >
                <svg v-if="lightboxZoomed" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <circle cx="11" cy="11" r="8" />
                  <line x1="21" y1="21" x2="16.65" y2="16.65" />
                  <line x1="8" y1="11" x2="14" y2="11" />
                </svg>
                <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                  <circle cx="11" cy="11" r="8" />
                  <line x1="21" y1="21" x2="16.65" y2="16.65" />
                  <line x1="11" y1="8" x2="11" y2="14" />
                  <line x1="8" y1="11" x2="14" y2="11" />
                </svg>
              </button>
              <button
                ref="lightboxCloseBtn"
                type="button"
                class="lightbox-btn"
                aria-label="Close photo lightbox"
                @click="closeLightbox"
              >
                <BduIcon name="close" :size="20" />
              </button>
            </div>
          </div>

          <div class="lightbox-stage" @click.self="closeLightbox">
            <button
              v-if="hasMultipleImages"
              type="button"
              class="lightbox-arrow lightbox-arrow--prev"
              aria-label="Previous photo"
              @click="prevImage"
            >
              <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="m15 18-6-6 6-6" />
              </svg>
            </button>

            <img
              :src="activeImage.url"
              :alt="activeImage.alt"
              class="lightbox-img"
              :class="{ 'lightbox-img--zoomed': lightboxZoomed }"
              @click="lightboxZoomed = !lightboxZoomed"
            />

            <button
              v-if="hasMultipleImages"
              type="button"
              class="lightbox-arrow lightbox-arrow--next"
              aria-label="Next photo"
              @click="nextImage"
            >
              <svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="m9 18 6-6-6-6" />
              </svg>
            </button>
          </div>

          <div v-if="hasMultipleImages" class="lightbox-thumbs">
            <button
              v-for="(img, idx) in galleryImages"
              :key="img.id"
              type="button"
              class="lightbox-thumb"
              :class="{ 'lightbox-thumb--active': idx === activeImageIndex }"
              :aria-label="`View photo ${idx + 1}`"
              @click="selectImage(idx)"
            >
              <img :src="img.url" :alt="img.alt" />
            </button>
          </div>
        </div>
      </Transition>
    </Teleport>
  </section>
</template>

<style scoped>
/* ── Page Shell & Ambient Depth ── */
.detail-shell {
  position: relative;
  min-height: 75vh;
  padding: 40px 24px 96px;
  background:
    radial-gradient(circle at 12% 8%, rgba(59, 130, 246, 0.09) 0%, transparent 42%),
    radial-gradient(circle at 88% 18%, rgba(34, 197, 94, 0.07) 0%, transparent 38%),
    linear-gradient(180deg, #f8fafc 0%, #f1f5fb 52%, #ffffff 100%);
  overflow-x: clip;
}

.detail-bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  pointer-events: none;
  z-index: 0;
  opacity: 0.45;
}

.detail-bg-orb--one {
  width: 340px;
  height: 340px;
  top: 40px;
  right: -90px;
  background: rgba(59, 130, 246, 0.18);
  animation: float 9s ease-in-out infinite;
}

.detail-bg-orb--two {
  width: 280px;
  height: 280px;
  bottom: 120px;
  left: -80px;
  background: rgba(245, 188, 28, 0.16);
  animation: float 11s ease-in-out infinite reverse;
}

.detail-container {
  position: relative;
  z-index: 1;
  max-width: 1220px;
  margin: 0 auto;
}

/* ── Staggered Animations (0.1s - 0.6s) using design-system.css keyframes ── */
.anim-1 { animation: slideDown 0.45s var(--ease-out) 0.1s both; }
.anim-2 { animation: slideUp 0.5s var(--ease-out) 0.2s both; }
.anim-3 { animation: scaleIn 0.5s var(--ease-out) 0.3s both; }
.anim-4 { animation: slideUp 0.55s var(--ease-out) 0.4s both; }
.anim-5 { animation: slideUp 0.55s var(--ease-out) 0.5s both; }
.anim-6 { animation: fadeIn 0.6s var(--ease-out) 0.6s both; }

/* ── Top Navigation Bar ── */
.detail-topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}

.back-pill,
.copy-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 16px;
  border-radius: var(--radius-full);
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(203, 213, 225, 0.8);
  color: #0f2744;
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  cursor: pointer;
  box-shadow: var(--shadow-sm);
  transition: transform var(--transition-fast), box-shadow var(--transition-fast), border-color var(--transition-fast), background var(--transition-fast);
}

.back-pill:hover,
.copy-pill:hover {
  transform: translateY(-2px);
  border-color: var(--color-primary-300);
  background: #ffffff;
  box-shadow: var(--shadow-md);
}

.copy-pill--done {
  background: linear-gradient(135deg, var(--color-success-700) 0%, #166534 100%);
  border-color: transparent;
  color: #ffffff;
}

/* ── Solid Gradient Summary Stat Strip ── */
.stat-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 26px;
}

.summary-tile {
  padding: 18px 20px;
  border-radius: var(--radius-xl);
  display: flex;
  flex-direction: column;
  gap: 4px;
  box-shadow: var(--shadow-md);
  transition: transform var(--transition-base), box-shadow var(--transition-base);
}

.summary-tile:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-xl);
}

.summary-tile__label {
  font: 600 11px 'DM Mono', monospace;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.summary-tile__value {
  font: 800 17px Manrope, sans-serif;
  letter-spacing: -0.02em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.summary-tile--blue {
  background: linear-gradient(135deg, #1d4ed8 0%, #1e3a8a 100%);
  color: #ffffff;
}

.summary-tile--green {
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  color: #ffffff;
}

.summary-tile--navy {
  background: linear-gradient(135deg, #0a468c 0%, #062d5c 100%);
  color: #ffffff;
}

.summary-tile--blue .summary-tile__label,
.summary-tile--green .summary-tile__label,
.summary-tile--navy .summary-tile__label {
  color: rgba(255, 255, 255, 0.82);
}

.summary-tile--glass {
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border: 1px solid rgba(226, 232, 240, 0.9);
  color: #0f2744;
}

.summary-tile--glass .summary-tile__label {
  color: #475569;
}

/* ── Main Split Grid ── */
.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.08fr) minmax(0, 1fr);
  gap: 28px;
  align-items: start;
}

.gallery-column {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

/* ── Gallery Card ── */
.gallery-card {
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: var(--radius-2xl);
  padding: 16px;
  box-shadow: var(--shadow-xl);
}

.gallery-stage {
  position: relative;
  height: 440px;
  border-radius: var(--radius-xl);
  overflow: hidden;
  background: #eef3fa;
}

.gallery-trigger {
  position: relative;
  display: block;
  width: 100%;
  height: 100%;
  padding: 0;
  border: 0;
  background: transparent;
  cursor: zoom-in;
}

.gallery-main-img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s var(--ease-out);
}

.gallery-trigger:hover .gallery-main-img {
  transform: scale(1.03);
}

.gallery-zoom-hint {
  position: absolute;
  bottom: 16px;
  left: 16px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 14px;
  border-radius: var(--radius-full);
  background: rgba(15, 39, 68, 0.78);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  color: #ffffff;
  font-size: 12px;
  font-weight: 700;
  opacity: 0.92;
  transition: transform var(--transition-fast), opacity var(--transition-fast);
}

.gallery-trigger:hover .gallery-zoom-hint {
  transform: translateY(-2px);
  opacity: 1;
}

.stage-type-badge {
  position: absolute;
  top: 16px;
  left: 16px;
  padding: 7px 14px;
  border-radius: var(--radius-full);
  font: 700 11px 'DM Mono', monospace;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  box-shadow: var(--shadow-md);
  pointer-events: none;
}

.gallery-counter {
  position: absolute;
  bottom: 16px;
  right: 16px;
  padding: 6px 12px;
  border-radius: var(--radius-full);
  background: rgba(15, 39, 68, 0.78);
  backdrop-filter: blur(8px);
  color: #ffffff;
  font: 700 12px 'DM Mono', monospace;
}

.stage-nav {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 42px;
  height: 42px;
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 50%;
  background: rgba(15, 39, 68, 0.72);
  backdrop-filter: blur(10px);
  color: #ffffff;
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: transform var(--transition-fast), background var(--transition-fast);
}

.stage-nav:hover {
  background: rgba(15, 39, 68, 0.92);
  transform: translateY(-50%) scale(1.06);
}

.stage-nav--prev { left: 14px; }
.stage-nav--next { right: 14px; }

/* Placeholder Stage (Privacy / No Photo) */
.gallery-placeholder {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 36px;
  gap: 12px;
  overflow: hidden;
}

.visual--blue {
  background: linear-gradient(145deg, #eff6ff 0%, #dbeafe 55%, #e0f2fe 100%);
  color: #1e3a8a;
}

.visual--green {
  background: linear-gradient(145deg, #f0fdf4 0%, #dcfce7 55%, #e0f2fe 100%);
  color: #14532d;
}

.visual--amber {
  background: linear-gradient(145deg, #fffbeb 0%, #fef3c7 60%, #fde68a 100%);
  color: #78350f;
}

.visual--indigo {
  background: linear-gradient(145deg, #eef2ff 0%, #dbeafe 55%, #e0e7ff 100%);
  color: #1e3a8a;
}

.visual--teal {
  background: linear-gradient(145deg, #f0fdfa 0%, #ccfbf1 55%, #dbeafe 100%);
  color: #134e4a;
}

.visual--slate {
  background: linear-gradient(145deg, #f8fafc 0%, #e2e8f0 60%, #dbeafe 100%);
  color: #1e293b;
}

.placeholder-glow {
  position: absolute;
  width: 240px;
  height: 240px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.55);
  filter: blur(36px);
  pointer-events: none;
}

.placeholder-icon {
  position: relative;
  width: 88px;
  height: 88px;
  border-radius: var(--radius-2xl);
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.9);
  display: grid;
  place-items: center;
  box-shadow: var(--shadow-lg);
  margin-bottom: 4px;
}

.placeholder-title {
  position: relative;
  font: 800 18px Manrope, sans-serif;
  color: #0f2744;
}

.placeholder-copy {
  position: relative;
  max-width: 340px;
  margin: 0;
  color: #334155;
  font-size: 13.5px;
  line-height: 1.6;
}

.gallery-thumbs {
  display: flex;
  gap: 10px;
  margin-top: 14px;
  overflow-x: auto;
  padding-bottom: 4px;
}

.thumb-btn {
  flex: 0 0 74px;
  height: 62px;
  padding: 0;
  border-radius: var(--radius-md);
  border: 2px solid transparent;
  overflow: hidden;
  background: #e2e8f0;
  cursor: pointer;
  opacity: 0.72;
  transition: opacity var(--transition-fast), border-color var(--transition-fast), transform var(--transition-fast);
}

.thumb-btn:hover {
  opacity: 0.95;
  transform: translateY(-2px);
}

.thumb-btn--active {
  border-color: var(--color-primary-600);
  opacity: 1;
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.18);
}

.thumb-btn img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.gallery-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 14px;
  padding: 4px 6px 2px;
  flex-wrap: wrap;
}

.gallery-footer__item {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: #475569;
  font-size: 12.5px;
  font-weight: 600;
}

.gallery-open-btn {
  border: 0;
  background: none;
  color: var(--color-primary-700);
  font-size: 12.5px;
  font-weight: 700;
  cursor: pointer;
  text-decoration: underline;
  text-underline-offset: 3px;
}

/* ── Contact Finder Glassmorphism Card ── */
.contact-card {
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.92) 0%, rgba(239, 246, 255, 0.85) 100%);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(191, 219, 254, 0.85);
  border-radius: var(--radius-2xl);
  padding: 24px;
  box-shadow: var(--shadow-lg);
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.contact-card__head {
  display: flex;
  align-items: center;
  gap: 14px;
}

.contact-card__icon {
  width: 48px;
  height: 48px;
  border-radius: var(--radius-lg);
  display: grid;
  place-items: center;
  color: #ffffff;
  flex-shrink: 0;
  box-shadow: var(--shadow-md);
}

.icon--blue {
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
}

.icon--green {
  background: linear-gradient(135deg, #16a34a 0%, #166534 100%);
}

.contact-card__eyebrow {
  margin: 0 0 2px;
  font: 700 10.5px 'DM Mono', monospace;
  letter-spacing: 0.1em;
  color: var(--color-primary-700);
}

.contact-card h2 {
  margin: 0;
  font: 800 18px Manrope, sans-serif;
  color: #0f2744;
  letter-spacing: -0.02em;
}

.contact-card__text {
  margin: 0;
  color: #334155;
  font-size: 13.5px;
  line-height: 1.65;
}

.contact-card__muted {
  margin: 0;
  color: #475569;
  font-size: 13px;
  font-style: italic;
}

.contact-channels {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.channel-chip {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 12px;
  border-radius: var(--radius-full);
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid #cbd5e1;
  color: #0f2744;
  font-size: 12.5px;
  font-weight: 700;
  text-decoration: none;
  transition: transform var(--transition-fast), border-color var(--transition-fast);
}

.channel-chip:hover {
  transform: translateY(-2px);
  border-color: var(--color-primary-500);
  color: var(--color-primary-700);
}

.contact-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

/* ── Right Column: Main Info Card ── */
.info-card {
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(226, 232, 240, 0.9);
  border-radius: var(--radius-2xl);
  overflow: hidden;
  box-shadow: var(--shadow-2xl);
}

.info-accent {
  height: 5px;
  position: relative;
  overflow: hidden;
}

.accent--blue {
  background: linear-gradient(90deg, #1e40af 0%, #2563eb 50%, #3b82f6 100%);
}

.accent--green {
  background: linear-gradient(90deg, #14532d 0%, #15803d 50%, #16a34a 100%);
}

.info-accent::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.45), transparent);
  animation: shimmer 2.4s linear infinite;
}

.info-body {
  padding: 32px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* ── Gradient Status & Category Badges ── */
.badge-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 14px;
  border-radius: var(--radius-full);
  font: 700 11.5px 'DM Mono', monospace;
  letter-spacing: 0.05em;
  text-transform: uppercase;
  box-shadow: var(--shadow-sm);
}

.status-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #ffffff;
  animation: pulse 2s ease-in-out infinite;
}

.badge--lost {
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
  color: #ffffff;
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

.badge--closed,
.badge--neutral {
  background: linear-gradient(135deg, #475569 0%, #334155 100%);
  color: #ffffff;
}

.category-badge {
  padding: 6px 13px;
  border-radius: var(--radius-full);
  background: var(--color-primary-50);
  border: 1px solid var(--color-primary-200);
  color: #1e40af;
  font-size: 12px;
  font-weight: 700;
}

.meta-badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  border-radius: var(--radius-full);
  font-size: 12px;
  font-weight: 700;
}

.meta-badge--verified {
  background: #dcfce7;
  border: 1px solid #86efac;
  color: #14532d;
}

.meta-badge--pending {
  background: #fef3c7;
  border: 1px solid #fcd34d;
  color: #78350f;
}

.meta-badge--neutral {
  background: #f1f5f9;
  border: 1px solid #cbd5e1;
  color: #334155;
}

.detail-title {
  margin: 0;
  font: 800 clamp(26px, 3vw, 36px) / 1.15 Manrope, sans-serif;
  letter-spacing: -0.03em;
  color: #0f2744;
  word-break: break-word;
}

.detail-description {
  margin: 0;
  color: #334155;
  font-size: 15px;
  line-height: 1.75;
  white-space: pre-wrap;
}

/* Private Verification Box */
.private-box {
  padding: 16px 18px;
  border-radius: var(--radius-xl);
  background: linear-gradient(135deg, rgba(255, 251, 235, 0.96), rgba(254, 243, 199, 0.78));
  border: 1px solid #fcd34d;
  color: #78350f;
}

.private-box__head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.private-box h2 {
  margin: 0;
  font: 800 14px Manrope, sans-serif;
  color: #78350f;
}

.private-box p {
  margin: 0 0 8px;
  font-size: 13.5px;
  line-height: 1.6;
  color: #451a03;
  white-space: pre-wrap;
}

.private-box small {
  font-size: 11.5px;
  color: #78350f;
  font-weight: 600;
}

/* Metadata Grid */
.meta-panel {
  padding: 20px;
  border-radius: var(--radius-xl);
  background: rgba(248, 250, 252, 0.92);
  border: 1px solid rgba(226, 232, 240, 0.95);
}

.meta-panel__title {
  margin: 0 0 14px;
  font: 700 11px 'DM Mono', monospace;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: #475569;
}

.meta-grid {
  margin: 0;
  display: grid;
  gap: 12px;
}

.meta-row {
  display: grid;
  grid-template-columns: 145px minmax(0, 1fr);
  gap: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e2e8f0;
  align-items: start;
}

.meta-row:last-child {
  padding-bottom: 0;
  border-bottom: 0;
}

.meta-row dt {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: #475569;
  font-size: 13px;
  font-weight: 600;
}

.meta-row dd {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
  color: #0f2744;
  font-size: 13.5px;
}

.meta-sub {
  color: #475569;
  font-size: 12px;
}

/* ── Animated Claim CTA Box ── */
.claim-cta-box {
  padding: 20px;
  border-radius: var(--radius-xl);
  background: linear-gradient(135deg, #eff6ff 0%, #f0fdf4 100%);
  border: 1px solid #bfdbfe;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.claim-cta-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.claim-cta-copy strong {
  font: 800 16px Manrope, sans-serif;
  color: #0f2744;
}

.claim-cta-copy span {
  font-size: 13px;
  color: #334155;
  line-height: 1.5;
}

.claim-cta-btn {
  position: relative;
  overflow: hidden;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  width: 100%;
  min-height: 52px;
  padding: 14px 24px;
  border: 0;
  border-radius: var(--radius-xl);
  background: linear-gradient(135deg, #15803d 0%, #0a468c 100%);
  background-size: 180% 180%;
  color: #ffffff;
  font: 800 15.5px Manrope, sans-serif;
  letter-spacing: -0.01em;
  text-decoration: none;
  cursor: pointer;
  box-shadow: 0 10px 26px rgba(10, 70, 140, 0.28);
  animation: ctaGlow 3.2s ease-in-out infinite;
  transition: transform var(--transition-base), box-shadow var(--transition-base), background-position var(--transition-slow);
}

.claim-cta-btn::before {
  content: '';
  position: absolute;
  top: 0;
  left: -100%;
  width: 65%;
  height: 100%;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.34), transparent);
  transform: skewX(-20deg);
  transition: left 0.65s var(--ease-out);
}

.claim-cta-btn:hover {
  transform: translateY(-3px);
  background-position: 100% 50%;
  box-shadow: 0 14px 32px rgba(21, 128, 61, 0.34);
}

.claim-cta-btn:hover::before {
  left: 140%;
}

.claim-cta-btn:active {
  transform: translateY(-1px);
}

.cta-arrow {
  transition: transform var(--transition-fast);
}

.claim-cta-btn:hover .cta-arrow {
  transform: translateX(5px);
}

@keyframes ctaGlow {
  0%, 100% { box-shadow: 0 10px 24px rgba(10, 70, 140, 0.26); }
  50% { box-shadow: 0 12px 32px rgba(21, 128, 61, 0.38); }
}

/* Action Buttons */
.action-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 11px 18px;
  border-radius: var(--radius-lg);
  font-size: 13.5px;
  font-weight: 700;
  text-decoration: none;
  cursor: pointer;
  border: 1px solid transparent;
  transition: transform var(--transition-fast), box-shadow var(--transition-fast), background var(--transition-fast), border-color var(--transition-fast);
}

.action-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.action-btn:disabled {
  opacity: 0.65;
  cursor: wait;
}

.action-btn--primary {
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
  color: #ffffff;
}

.action-btn--navy {
  background: linear-gradient(135deg, #0a468c 0%, #062d5c 100%);
  color: #ffffff;
}

.action-btn--green {
  background: linear-gradient(135deg, #15803d 0%, #14532d 100%);
  color: #ffffff;
}

.action-btn--ghost {
  background: rgba(255, 255, 255, 0.9);
  border-color: #cbd5e1;
  color: #0f2744;
}

.action-btn--ghost:hover:not(:disabled) {
  background: #ffffff;
  border-color: var(--color-primary-400);
}

/* Alerts */
.inline-alert {
  display: flex;
  align-items: flex-start;
  gap: 11px;
  padding: 14px 16px;
  border-radius: var(--radius-lg);
  font-size: 13.5px;
  line-height: 1.55;
  margin: 0;
}

.inline-alert p {
  margin: 0;
}

.inline-alert--success {
  background: #f0fdf4;
  border: 1px solid #86efac;
  color: #14532d;
}

.inline-alert--error {
  background: #fef2f2;
  border: 1px solid #fca5a5;
  color: #991b1b;
}

.inline-alert--info {
  background: #f1f5f9;
  border: 1px solid #cbd5e1;
  color: #334155;
}

.alert-link {
  display: inline-block;
  margin-top: 6px;
  color: #14532d;
  font-weight: 800;
  text-decoration: underline;
  text-underline-offset: 2px;
}

/* Integrated Claim Form Skin */
.claim-form-shell :deep(.claim-form) {
  max-width: none;
  padding: 22px;
  border-radius: var(--radius-xl);
  border: 1px solid #bfdbfe;
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.96), rgba(239, 246, 255, 0.72));
  box-shadow: var(--shadow-md);
}

.claim-form-shell :deep(.claim-form__item) {
  display: none;
}

.claim-form-shell :deep(.claim-form button[type='submit']) {
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
  border-radius: var(--radius-lg);
  padding: 11px 18px;
}

.claim-form-shell :deep(.claim-form button[type='button']) {
  border-radius: var(--radius-lg);
  padding: 11px 16px;
}

.claim-reveal-enter-active,
.claim-reveal-leave-active {
  transition: opacity 0.3s var(--ease-out), transform 0.3s var(--ease-out);
}

.claim-reveal-enter-from,
.claim-reveal-leave-to {
  opacity: 0;
  transform: translateY(-10px);
}

/* Trust Assurance Note */
.trust-note {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  padding-top: 16px;
  border-top: 1px solid #e2e8f0;
  color: #475569;
  font-size: 12.5px;
  line-height: 1.55;
}

/* Possible Matches */
.matches-card {
  margin-top: 28px;
  padding: 26px;
  border-radius: var(--radius-2xl);
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(226, 232, 240, 0.9);
  box-shadow: var(--shadow-lg);
}

.matches-head h2 {
  margin: 0 0 6px;
  font: 800 20px Manrope, sans-serif;
  color: #0f2744;
}

.matches-head p {
  margin: 0 0 16px;
  color: #475569;
  font-size: 13.5px;
}

.matches-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 10px;
}

.match-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 16px;
  border-radius: var(--radius-lg);
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  color: #0f2744;
  font-size: 13.5px;
  font-weight: 600;
}

.match-score {
  padding: 4px 10px;
  border-radius: var(--radius-full);
  background: linear-gradient(135deg, #2563eb 0%, #1e40af 100%);
  color: #ffffff;
  font: 700 12px 'DM Mono', monospace;
}

/* Loading Skeletons */
.skeleton-gallery {
  height: 472px;
  border-radius: var(--radius-2xl);
}

.skeleton-stack {
  display: grid;
  gap: 16px;
  padding: 28px;
  border-radius: var(--radius-2xl);
  background: rgba(255, 255, 255, 0.85);
}

.skeleton-badge { width: 180px; height: 28px; border-radius: var(--radius-full); }
.skeleton-title { width: 78%; height: 38px; }
.skeleton-text { width: 100%; height: 18px; }
.skeleton-text--short { width: 65%; }
.skeleton-card { width: 100%; height: 160px; border-radius: var(--radius-xl); }
.skeleton-button { width: 100%; height: 52px; border-radius: var(--radius-xl); }

/* Error State Card */
.state-card {
  max-width: 560px;
  margin: 40px auto;
  padding: 44px 32px;
  border-radius: var(--radius-2xl);
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(16px);
  border: 1px solid rgba(226, 232, 240, 0.9);
  box-shadow: var(--shadow-xl);
  text-align: center;
}

.state-icon {
  width: 64px;
  height: 64px;
  margin: 0 auto 18px;
  border-radius: var(--radius-xl);
  display: grid;
  place-items: center;
}

.state-icon--error {
  background: #fef2f2;
  color: #b91c1c;
  border: 1px solid #fecaca;
}

.state-card h1 {
  margin: 0 0 10px;
  font: 800 26px Manrope, sans-serif;
  color: #0f2744;
}

.state-card p {
  margin: 0 0 24px;
  color: #475569;
  font-size: 14.5px;
  line-height: 1.65;
}

.state-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
}

/* Spinner */
.btn-spinner {
  display: inline-block;
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.35);
  border-top-color: #ffffff;
  border-radius: 50%;
  animation: spin 0.7s linear infinite;
}

.btn-spinner--dark {
  width: 28px;
  height: 28px;
  border-color: rgba(15, 39, 68, 0.2);
  border-top-color: #1e40af;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* ── Modern Fullscreen Lightbox ── */
.lightbox-backdrop {
  position: fixed;
  inset: 0;
  z-index: 2000;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 20px;
  background: rgba(6, 18, 36, 0.88);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
}

.lightbox-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  color: #ffffff;
}

.lightbox-counter {
  font: 700 13px 'DM Mono', monospace;
  padding: 6px 12px;
  border-radius: var(--radius-full);
  background: rgba(255, 255, 255, 0.14);
}

.lightbox-caption {
  font-size: 14px;
  font-weight: 600;
  color: #e2e8f0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.lightbox-controls {
  display: flex;
  gap: 8px;
}

.lightbox-btn {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.28);
  background: rgba(255, 255, 255, 0.12);
  color: #ffffff;
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: background var(--transition-fast), transform var(--transition-fast);
}

.lightbox-btn:hover {
  background: rgba(255, 255, 255, 0.25);
  transform: scale(1.06);
}

.lightbox-stage {
  position: relative;
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px 64px;
  overflow: auto;
}

.lightbox-img {
  max-width: 100%;
  max-height: 76vh;
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-2xl);
  cursor: zoom-in;
  transition: transform 0.3s var(--ease-out);
}

.lightbox-img--zoomed {
  max-width: none;
  max-height: none;
  transform: scale(1.35);
  cursor: zoom-out;
}

.lightbox-arrow {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 48px;
  height: 48px;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.3);
  background: rgba(15, 23, 42, 0.72);
  color: #ffffff;
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: background var(--transition-fast), transform var(--transition-fast);
}

.lightbox-arrow:hover {
  background: rgba(37, 99, 235, 0.85);
  transform: translateY(-50%) scale(1.08);
}

.lightbox-arrow--prev { left: 10px; }
.lightbox-arrow--next { right: 10px; }

.lightbox-thumbs {
  display: flex;
  justify-content: center;
  gap: 10px;
  padding-top: 10px;
  overflow-x: auto;
}

.lightbox-thumb {
  flex: 0 0 64px;
  height: 48px;
  padding: 0;
  border: 2px solid transparent;
  border-radius: var(--radius-md);
  overflow: hidden;
  opacity: 0.6;
  cursor: pointer;
  transition: opacity var(--transition-fast), border-color var(--transition-fast);
}

.lightbox-thumb--active {
  border-color: #f5bc1c;
  opacity: 1;
}

.lightbox-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.lightbox-fade-enter-active,
.lightbox-fade-leave-active {
  transition: opacity 0.22s var(--ease-out);
}

.lightbox-fade-enter-from,
.lightbox-fade-leave-to {
  opacity: 0;
}

/* Focus Accessibility */
.back-pill:focus-visible,
.copy-pill:focus-visible,
.gallery-trigger:focus-visible,
.stage-nav:focus-visible,
.thumb-btn:focus-visible,
.gallery-open-btn:focus-visible,
.claim-cta-btn:focus-visible,
.action-btn:focus-visible,
.channel-chip:focus-visible,
.lightbox-btn:focus-visible,
.lightbox-arrow:focus-visible,
.lightbox-thumb:focus-visible {
  outline: 3px solid var(--bdu-gold, #f5bc1c);
  outline-offset: 2px;
}

/* ── Responsive Breakpoints ── */
@media (max-width: 960px) {
  .stat-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }

  .gallery-stage {
    height: 360px;
  }
}

@media (max-width: 540px) {
  .detail-shell {
    padding: 24px 14px 64px;
  }

  .stat-strip {
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  .summary-tile {
    padding: 14px 14px;
  }

  .summary-tile__value {
    font-size: 14.5px;
  }

  .gallery-card {
    padding: 12px;
    border-radius: var(--radius-xl);
  }

  .gallery-stage {
    height: 270px;
    border-radius: var(--radius-lg);
  }

  .info-body {
    padding: 22px 18px;
    gap: 16px;
  }

  .contact-card {
    padding: 20px 18px;
  }

  .meta-row {
    grid-template-columns: 1fr;
    gap: 4px;
  }

  .contact-card__actions {
    flex-direction: column;
  }

  .contact-card__actions .action-btn {
    width: 100%;
  }

  .lightbox-backdrop {
    padding: 14px;
  }

  .lightbox-stage {
    padding: 12px 0;
  }

  .lightbox-arrow {
    width: 40px;
    height: 40px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .detail-bg-orb,
  .anim-1,
  .anim-2,
  .anim-3,
  .anim-4,
  .anim-5,
  .anim-6,
  .info-accent::after,
  .status-dot,
  .claim-cta-btn {
    animation: none !important;
  }

  .claim-cta-btn::before {
    display: none;
  }
}
</style>
