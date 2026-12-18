<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import ItemImage from '../components/items/ItemImage.vue'
import ClaimForm from '../components/claims/ClaimForm.vue'
import ClaimStatus from '../components/claims/ClaimStatus.vue'
import itemService from '../services/itemService'
import claimService from '../services/claimService'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const auth = useAuthStore()

const item = ref(null)
const matches = ref([])
const loading = ref(true)
const error = ref('')
const showClaim = ref(false)
const claimLoading = ref(false)
const claimError = ref('')
const claimSuccess = ref('')

const itemTitle = computed(() => item.value?.itemName || item.value?.name || 'Item report')
const reportType = computed(() => String(item.value?.reportType || item.value?.type || 'FOUND').toUpperCase())
const itemStatus = computed(() => String(item.value?.status || reportType.value).toUpperCase())
const categoryLabel = computed(
  () => item.value?.categoryName || item.value?.category?.categoryName || item.value?.category?.name || 'Other',
)
const locationLabel = computed(() => {
  if (!item.value) return 'Not provided'
  if (item.value.locationName) return item.value.locationName
  const loc = item.value.location
  if (typeof loc === 'string') return loc
  if (loc?.buildingName) {
    return loc.roomNumber ? `${loc.buildingName} — ${loc.roomNumber}` : loc.buildingName
  }
  return 'Not provided'
})
const imageSrc = computed(
  () =>
    item.value?.imageUrl ||
    item.value?.imagePath ||
    item.value?.images?.[0]?.imagePath ||
    item.value?.images?.[0]?.imageUrl ||
    item.value?.image ||
    item.value?.photoUrl ||
    '',
)
const canClaim = computed(
  () => reportType.value === 'FOUND'
    && !item.value?.ownReport
    && !['CLAIMED', 'RETURNED', 'CLOSED'].includes(itemStatus.value),
)
const backRoute = computed(() => (reportType.value === 'LOST' ? '/lost-items' : '/found-items'))

onMounted(loadItem)
watch(() => route.params.id, loadItem)

async function loadItem() {
  loading.value = true
  error.value = ''
  showClaim.value = route.query.claim === '1'
  try {
    item.value = await itemService.getById(route.params.id)
    if (item.value.ownReport) showClaim.value = false
    try {
      const matchRes = await itemService.getMatches(item.value.publicId)
      matches.value = Array.isArray(matchRes) ? matchRes : matchRes?.content || matchRes?.matches || []
    } catch {
      matches.value = []
    }
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

async function submitClaim(payload) {
  claimLoading.value = true
  claimError.value = ''
  try {
    const result = await claimService.create(payload)
    claimSuccess.value = result.evidenceUploadFailed
      ? 'Your claim was submitted as PENDING, but the evidence file could not be uploaded. Contact an officer to provide it.'
      : 'Your claim has been submitted as PENDING for officer review.'
    showClaim.value = false
  } catch (requestError) {
    claimError.value = requestError.message
  } finally {
    claimLoading.value = false
  }
}
</script>

<template>
  <section class="detail-page section">
    <RouterLink class="back-link" :to="backRoute">
      ← Back to {{ reportType === 'LOST' ? 'lost' : 'found' }} items
    </RouterLink>

    <p v-if="loading" class="detail-state" role="status">Loading item…</p>
    <div v-else-if="error" class="detail-state detail-state--error" role="alert">
      <h1>Item couldn’t be loaded</h1>
      <p>{{ error }}</p>
      <button type="button" @click="loadItem">Try again</button>
    </div>

    <div v-else-if="item" class="detail-wrap">
      <div class="detail-grid">
        <div class="detail-photo">
          <ItemImage :src="imageSrc" :alt="itemTitle" />
        </div>

        <article class="detail-info">
          <div class="detail-badges">
            <span class="eyebrow">{{ reportType }} REPORT</span>
            <ClaimStatus :status="itemStatus" />
          </div>

          <h1>{{ itemTitle }}</h1>
          <p class="detail-category">{{ categoryLabel }}</p>
          <p class="detail-description">{{ item.description }}</p>

          <dl>
            <div>
              <dt>Campus location</dt>
              <dd>{{ locationLabel }}</dd>
            </div>
            <div>
              <dt>Incident date</dt>
              <dd>{{ item.incidentDate || item.date || item.createdAt || 'Not provided' }}</dd>
            </div>
            <div v-if="item.reporterName || item.user?.fullName">
              <dt>Reported by</dt>
              <dd>{{ item.reporterName || item.user?.fullName }}</dd>
            </div>
          </dl>

          <p v-if="claimSuccess" class="detail-success" role="status">{{ claimSuccess }}</p>

          <div v-if="canClaim && !showClaim">
            <RouterLink
              v-if="!auth.isAuthenticated.value"
              class="button"
              :to="{ name: 'Login', query: { redirect: route.fullPath } }"
            >
              Log in to claim <span>↗</span>
            </RouterLink>
            <button v-else class="button" type="button" @click="showClaim = true">
              Claim this item <span>↗</span>
            </button>
          </div>
          <p v-else-if="reportType === 'FOUND' && !canClaim" class="detail-closed">
            <template v-if="item.ownReport">You cannot claim a found item that you reported.</template>
            <template v-else>
            This item currently has status <strong>{{ itemStatus }}</strong> and is not accepting new claims.
            </template>
          </p>

          <ClaimForm
            v-if="showClaim && canClaim"
            :item="item"
            :submitting="claimLoading"
            :error="claimError"
            @submit="submitClaim"
            @cancel="showClaim = false"
          />
        </article>
      </div>

      <section v-if="matches.length" class="matches-section">
        <h2>Possible item matches</h2>
        <p class="matches-note">
          Matches are suggested connections between lost and found reports — they do not prove ownership or automatically approve claims.
        </p>
        <ul class="matches-list">
          <li v-for="match in matches" :key="match.publicId">
            <RouterLink :to="{ name: 'ItemDetails', params: { id: match.publicId } }">
              <strong>{{ match.itemName }}</strong>
              <span>{{ match.reportType }} · {{ match.locationName || 'Location not provided' }}</span>
            </RouterLink>
            <strong v-if="match.matchScore != null">{{ match.matchScore }}% match</strong>
          </li>
        </ul>
      </section>
    </div>
  </section>
</template>

<style scoped>
.detail-page {
  min-height: 65vh;
  padding-top: 40px;
  padding-bottom: 85px;
}
.back-link {
  color: var(--bdu-blue);
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}
.detail-state {
  margin-top: 35px;
  padding: 35px;
  border: 1px dashed var(--line);
  border-radius: 12px;
  background: var(--surface);
  text-align: center;
  color: var(--muted);
}
.detail-state--error h1 {
  color: #b42318;
}
.detail-state button {
  border: 0;
  background: none;
  color: var(--bdu-blue);
  cursor: pointer;
}
.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 36px;
  margin-top: 24px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 24px;
  box-shadow: var(--shadow-sm);
}
.detail-photo {
  height: 410px;
  overflow: hidden;
  border-radius: 10px;
  background: var(--surface-soft);
}
.detail-badges {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.eyebrow {
  color: var(--bdu-sky);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
  text-transform: uppercase;
}
.detail-info h1 {
  margin: 10px 0;
  color: var(--ink);
  font: 800 32px Manrope, sans-serif;
}
.detail-category {
  color: var(--bdu-blue);
  font-size: 12px;
  font-weight: 700;
}
.detail-description {
  margin: 18px 0;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.7;
}
.detail-info dl {
  display: grid;
  gap: 12px;
  margin: 22px 0;
}
.detail-info dl div {
  display: grid;
  grid-template-columns: 130px 1fr;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--line);
}
.detail-info dt {
  color: var(--muted);
  font-size: 11px;
}
.detail-info dd {
  margin: 0;
  color: var(--ink);
  font-size: 12.5px;
  font-weight: 600;
}
.detail-success {
  padding: 12px;
  border-radius: 8px;
  background: #e8f1fb;
  color: var(--bdu-navy);
  font-size: 12px;
}
.detail-closed {
  color: var(--muted);
  font-size: 12px;
}
.detail-info > .button,
.detail-info > div > .button {
  cursor: pointer;
}
.detail-info :deep(.claim-form) {
  margin-top: 20px;
}
.detail-info :deep(.claim-form__item) {
  display: none;
}
.matches-section {
  margin-top: 32px;
  padding: 22px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
}
.matches-section h2 {
  margin: 0 0 6px;
  font: 800 18px Manrope, sans-serif;
  color: var(--ink);
}
.matches-note {
  margin: 0 0 14px;
  color: var(--muted);
  font-size: 12px;
}
.matches-list {
  display: grid;
  gap: 8px;
  list-style: none;
  margin: 0;
  padding: 0;
}
.matches-list li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 11px 14px;
  border-radius: 8px;
  background: var(--surface-soft);
  font-size: 12px;
}
.matches-list a {
  display: grid;
  gap: 4px;
  color: var(--bdu-blue);
  text-decoration: none;
}
.matches-list a span {
  color: var(--muted);
}
@media (max-width: 700px) {
  .detail-grid {
    grid-template-columns: 1fr;
    gap: 22px;
  }
  .detail-photo {
    height: 300px;
  }
  .detail-info h1 {
    font-size: 28px;
  }
}
</style>
