<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import handoverService from '../services/handoverService'
import itemService from '../services/itemService'

const route = useRoute()
const locations = ref([])
const handovers = ref([])
const loading = ref(true)
const submitting = ref(false)
const error = ref('')
const success = ref('')

const form = reactive({
  claimPublicId: String(route.query.claimId || route.query.claimPublicId || ''),
  reportPublicId: String(route.query.reportPublicId || ''),
  officeId: '',
  giverName: '',
  recipientName: '',
  identityVerified: false,
  notes: '',
})

onMounted(async () => {
  const [locationResult, handoverResult] = await Promise.allSettled([
    itemService.getLocations(),
    handoverService.list(),
  ])
  if (locationResult.status === 'fulfilled') {
    const result = locationResult.value
    locations.value = Array.isArray(result) ? result : result?.locations || result?.content || []
  }
  if (handoverResult.status === 'fulfilled') {
    const result = handoverResult.value
    handovers.value = Array.isArray(result) ? result : result?.handovers || result?.content || []
  } else {
    error.value = handoverResult.reason?.message || 'Could not load handovers.'
  }
  loading.value = false
})

async function recordHandover() {
  submitting.value = true
  error.value = ''
  success.value = ''
  try {
    const result = await handoverService.create(form)
    handovers.value.unshift(result)
    success.value = 'Handover recorded. The item is now marked RETURNED, and notifications were sent.'
    form.claimPublicId = ''
    form.reportPublicId = ''
    form.giverName = ''
    form.recipientName = ''
    form.identityVerified = false
    form.notes = ''
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="handover-page">
    <p class="eyebrow">OFFICER WORKSPACE</p>
    <h1>Physical item handovers</h1>
    <p class="intro">Record a verified release for an approved claim. Completing the release marks the found item returned and notifies the claimant and reporter.</p>

    <div class="handover-grid">
      <form class="card" @submit.prevent="recordHandover">
        <h2>Record item release</h2>
        <label>Claim public ID <span>*</span><input v-model.trim="form.claimPublicId" required placeholder="Approved claim UUID" /></label>
        <label>Item report public ID <span>*</span><input v-model.trim="form.reportPublicId" required placeholder="Found item UUID" /></label>
        <label>Handover office <span>*</span>
          <select v-model="form.officeId" required>
            <option value="">Select campus location</option>
            <option v-for="location in locations" :key="location.locationId" :value="location.locationId">
              {{ location.buildingName }}{{ location.roomNumber ? ` — ${location.roomNumber}` : '' }}
            </option>
          </select>
        </label>
        <label>Item giver <span>*</span><input v-model.trim="form.giverName" required maxlength="120" /></label>
        <label>Recipient <span>*</span><input v-model.trim="form.recipientName" required maxlength="120" /></label>
        <label class="verify"><input v-model="form.identityVerified" type="checkbox" required /> I verified the claimant’s identity before release.</label>
        <label>Notes <textarea v-model.trim="form.notes" rows="3" maxlength="1000" /></label>
        <p v-if="error" class="error" role="alert">{{ error }}</p>
        <p v-if="success" class="success" role="status">{{ success }}</p>
        <button class="button" type="submit" :disabled="submitting">{{ submitting ? 'Recording…' : 'Record physical release' }}</button>
      </form>

      <section class="card recent">
        <h2>My recent handovers</h2>
        <p v-if="loading">Loading handovers…</p>
        <p v-else-if="!handovers.length" class="empty">No handovers recorded yet.</p>
        <ul v-else>
          <li v-for="handover in handovers" :key="handover.publicId">
            <strong>{{ handover.handoverType }} · {{ handover.officeName || 'Campus office' }}</strong>
            <span>Report {{ handover.reportPublicId }}</span>
            <span v-if="handover.claimPublicId">Claim {{ handover.claimPublicId }}</span>
            <small>{{ handover.handoverDate ? new Date(handover.handoverDate).toLocaleString() : '' }}</small>
            <p v-if="handover.notes">{{ handover.notes }}</p>
          </li>
        </ul>
      </section>
    </div>
  </section>
</template>

<style scoped>
.handover-page { padding: 20px 0 80px; }
.eyebrow { color: var(--bdu-sky); font: 700 10px 'DM Mono', monospace; letter-spacing: 1px; }
h1 { margin: 8px 0; color: var(--ink); font: 800 30px Manrope, sans-serif; }
.intro { max-width: 700px; color: var(--muted); font-size: 13px; line-height: 1.6; }
.handover-grid { display: grid; grid-template-columns: 1.1fr .9fr; gap: 20px; margin-top: 24px; align-items: start; }
.card { padding: 24px; border: 1px solid var(--line); border-top: 4px solid var(--bdu-blue); border-radius: 14px; background: var(--surface); box-shadow: var(--shadow-sm); }
.card h2 { margin: 0 0 16px; color: var(--ink); font: 800 18px Manrope, sans-serif; }
label { display: grid; gap: 6px; margin-bottom: 14px; color: var(--ink); font-size: 12px; font-weight: 700; }
label > span { color: #b42318; }
input, select, textarea { width: 100%; padding: 10px 11px; border: 1px solid var(--line); border-radius: 8px; background: var(--surface); color: var(--ink); font: 400 13px 'DM Sans', sans-serif; }
.verify { display: flex; align-items: center; gap: 9px; font-weight: 500; }
.verify input { width: auto; }
.button { padding: 11px 16px; border: 0; border-radius: 8px; background: var(--bdu-navy); color: #fff; font-weight: 700; cursor: pointer; }
.button:disabled { opacity: .6; cursor: wait; }
.recent ul { display: grid; gap: 10px; margin: 0; padding: 0; list-style: none; }
.recent li { display: grid; gap: 5px; padding: 12px; border-radius: 8px; background: var(--surface-soft); color: var(--muted); font-size: 12px; overflow-wrap: anywhere; }
.recent li strong { color: var(--ink); }
.recent li small, .empty { color: var(--muted); }
.error { color: #b42318; font-size: 12px; }
.success { color: var(--bdu-blue); font-size: 12px; }
@media (max-width: 820px) { .handover-grid { grid-template-columns: 1fr; } }
</style>
