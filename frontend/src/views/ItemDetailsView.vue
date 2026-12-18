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

const reportId = computed(() => item.value?.reportId ?? item.value?.id)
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
  () => reportType.value === 'FOUND' && !['CLAIMED', 'RETURNED', 'CLOSED'].includes(itemStatus.value),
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
    try {
      const matchRes = await itemService.getMatches(route.params.id)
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
    await claimService.create(payload)
    claimSuccess.value = 'Your claim has been submitted as PENDING for officer review.'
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
            <span class="eyebrow">{{ reportType }} REPORT · #{{ reportId }}</span>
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
            This item currently has status <strong>{{ itemStatus }}</strong> and is not accepting new claims.
          </p>

          <ClaimForm
            v-if="showClaim"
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
          <li v-for="match in matches" :key="match.matchId ?? match.id">
            <span>Match #{{ match.matchId ?? match.id }} · {{ match.matchStatus || 'SUGGESTED' }}</span>
            <strong v-if="match.matchScore != null">Score: {{ match.matchScore }}%</strong>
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
  color: #315f4d;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}
.detail-state {
  margin-top: 35px;
  padding: 35px;
  border: 1px dashed #d8ddd0;
  border-radius: 7px;
  text-align: center;
  color: #77817b;
}
.detail-state--error h1 {
  color: #a44337;
}
.detail-state button {
  border: 0;
  background: none;
  color: #315f4d;
  cursor: pointer;
}
.detail-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 40px;
  margin-top: 26px;
}
.detail-photo {
  height: 430px;
  overflow: hidden;
  border-radius: 8px;
  background: #eef0e8;
}
.detail-badges {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.eyebrow {
  color: #829064;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
  text-transform: uppercase;
}
.detail-info h1 {
  margin: 10px 0;
  color: #20332d;
  font: 700 34px Manrope, sans-serif;
}
.detail-category {
  color: #819064;
  font-size: 12px;
  font-weight: 700;
}
.detail-description {
  margin: 20px 0;
  color: #65716a;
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
  border-bottom: 1px solid #e8e9e2;
}
.detail-info dt {
  color: #89918b;
  font-size: 11px;
}
.detail-info dd {
  margin: 0;
  color: #34453b;
  font-size: 12px;
}
.detail-success {
  padding: 12px;
  border-radius: 6px;
  background: #e7f3e9;
  color: #315f4d;
  font-size: 12px;
}
.detail-closed {
  color: #6c7970;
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
  margin-top: 40px;
  padding: 22px;
  border: 1px solid #e7e7df;
  border-radius: 8px;
  background: #fff;
}
.matches-section h2 {
  margin: 0 0 6px;
  font: 700 18px Manrope, sans-serif;
  color: #20332d;
}
.matches-note {
  margin: 0 0 14px;
  color: #77817b;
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
  justify-content: space-between;
  padding: 10px 12px;
  border-radius: 6px;
  background: #f6f7f3;
  font-size: 12px;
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
