<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import handoverService from '../services/handoverService'
import itemService from '../services/itemService'
import claimService from '../services/claimService'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const auth = useAuthStore()
const isOfficer = auth.isOfficer.value
const locations = ref([])
const claims = ref([])
const receiptQueue = ref([])
const handovers = ref([])
const loading = ref(true)
const submitting = ref(false)
const error = ref('')
const success = ref('')

const form = reactive({
  handoverType: route.query.reportPublicId ? 'RECEIVED' : 'RELEASED',
  reportPublicId: String(route.query.reportPublicId || ''),
  claimPublicId: String(route.query.claimPublicId || ''),
  officeId: '',
  giverName: '',
  recipientName: '',
  identityVerified: false,
  notes: '',
})

const selectedClaim = computed(() => claims.value.find((claim) => claim.publicId === form.claimPublicId))
const selectedReport = computed(() => receiptQueue.value.find((report) => report.publicId === form.reportPublicId))
const officerName = computed(() => auth.user.value?.fullName || auth.user.value?.name || '')

function list(result, key) {
  if (Array.isArray(result)) return result
  return result?.[key] || result?.content || []
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const locationRequest = itemService.getLocations()
    const handoverRequest = isOfficer ? handoverService.listMine() : handoverService.listAll()
    const [locationResult, handoverResult] = await Promise.all([locationRequest, handoverRequest])
    locations.value = list(locationResult, 'locations')
    handovers.value = list(handoverResult, 'handovers')
    if (isOfficer) {
      const [claimResult, reportResult] = await Promise.all([
        claimService.listApprovedAwaitingCollection(),
        itemService.listFoundReportsAwaitingReceipt(),
      ])
      claims.value = list(claimResult, 'claims')
      receiptQueue.value = list(reportResult, 'items')
      if (form.claimPublicId) selectClaim(form.claimPublicId)
      if (form.reportPublicId) selectReport(form.reportPublicId)
    }
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

onMounted(load)

function selectClaim(publicId) {
  form.claimPublicId = publicId
  const claim = claims.value.find((entry) => entry.publicId === publicId)
  if (!claim) return
  form.reportPublicId = claim.reportPublicId
  form.giverName = officerName.value
  form.recipientName = claim.claimantName || ''
}

function selectReport(publicId) {
  form.reportPublicId = publicId
  const report = receiptQueue.value.find((entry) => entry.publicId === publicId)
  if (!report) return
  form.claimPublicId = ''
  form.giverName = report.reporterName || ''
  form.recipientName = officerName.value
}

async function recordHandover() {
  if (!isOfficer) return
  submitting.value = true
  error.value = ''
  success.value = ''
  try {
    await handoverService.create(form)
    success.value = form.handoverType === 'RELEASED'
      ? 'Physical release recorded. The report is now marked returned.'
      : 'Item received into office custody and made available for claims.'
    form.claimPublicId = ''
    form.reportPublicId = ''
    form.giverName = ''
    form.recipientName = ''
    form.identityVerified = false
    form.notes = ''
    await load()
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="handover-page">
    <p class="eyebrow">{{ isOfficer ? 'OFFICER WORKSPACE' : 'ADMIN OVERSIGHT' }}</p>
    <h1>Physical item handovers</h1>
    <p class="intro">
      Record receipt into office custody or the verified release of an approved claim. Every transition is stored in the item history.
    </p>

    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <p v-if="success" class="success" role="status">{{ success }}</p>
    <p v-if="loading" role="status">Loading handover records…</p>

    <form v-if="isOfficer" class="card" @submit.prevent="recordHandover">
      <h2>Record an item transfer</h2>
      <label>
        Transfer type <span>*</span>
        <select v-model="form.handoverType" required @change="form.reportPublicId = ''; form.claimPublicId = ''">
          <option value="RECEIVED">Receive found item into office</option>
          <option value="RELEASED">Release approved claim to claimant</option>
        </select>
      </label>

      <label v-if="form.handoverType === 'RECEIVED'">
        Found report awaiting receipt <span>*</span>
        <select v-model="form.reportPublicId" required @change="selectReport(form.reportPublicId)">
          <option value="">Select report</option>
          <option v-for="report in receiptQueue" :key="report.publicId" :value="report.publicId">
            {{ report.itemName }} · {{ report.publicId }}
          </option>
        </select>
      </label>

      <label v-else>
        Approved claim awaiting collection <span>*</span>
        <select v-model="form.claimPublicId" required @change="selectClaim(form.claimPublicId)">
          <option value="">Select approved claim</option>
          <option v-for="claim in claims" :key="claim.publicId" :value="claim.publicId">
            {{ claim.itemName }} · {{ claim.claimantName }}
          </option>
        </select>
      </label>

      <p v-if="selectedClaim || selectedReport" class="selected-item">
        Report UUID: {{ form.reportPublicId }}
        <span v-if="selectedClaim"> · Claimant: {{ selectedClaim.claimantName }}</span>
        <span v-else> · {{ selectedReport?.itemName }}</span>
      </p>

      <label>
        Campus office location <span>*</span>
        <select v-model="form.officeId" required>
          <option value="">Select location</option>
          <option v-for="location in locations" :key="location.locationId" :value="location.locationId">
            {{ location.buildingName }}{{ location.roomNumber ? ` — ${location.roomNumber}` : '' }}
          </option>
        </select>
      </label>

      <div class="name-fields">
        <label>Item giver <span>*</span><input v-model.trim="form.giverName" required maxlength="120" /></label>
        <label>Item recipient <span>*</span><input v-model.trim="form.recipientName" required maxlength="120" /></label>
      </div>

      <label v-if="form.handoverType === 'RELEASED'" class="check-row">
        <input v-model="form.identityVerified" type="checkbox" required />
        Claimant identity has been checked in person
      </label>
      <label>Handover notes<textarea v-model.trim="form.notes" rows="3" maxlength="1000" /></label>
      <button class="button" type="submit" :disabled="submitting">
        {{ submitting ? 'Recording…' : 'Record transfer' }}
      </button>
    </form>

    <p v-else class="read-only">Administrative view only. Physical item transfers can be recorded by an officer.</p>

    <section class="card records">
      <h2>{{ isOfficer ? 'My recent transfers' : 'All item transfers' }}</h2>
      <p v-if="!loading && handovers.length === 0" class="empty">No handovers recorded.</p>
      <ul v-else>
        <li v-for="handover in handovers" :key="handover.publicId">
          <strong>{{ handover.handoverType }} · {{ handover.itemName }}</strong>
          <span>{{ handover.officeName || 'Location not recorded' }} · {{ handover.handoverDate || 'Date unavailable' }}</span>
          <small>{{ handover.officerName }} · {{ handover.giverName }} → {{ handover.recipientName }}</small>
          <small v-if="handover.notes">{{ handover.notes }}</small>
        </li>
      </ul>
    </section>
  </section>
</template>

<style scoped>
.handover-page { display:grid; gap:14px; }
.eyebrow { margin:0; color:#1672c6; font:10px 'DM Mono',monospace; letter-spacing:1px; }
h1 { margin:0; color:#0f2744; font:700 30px Manrope,sans-serif; }
.intro { margin:0 0 8px; color:#5a6e85; font-size:13px; }
.card { display:grid; gap:13px; padding:20px; border:1px solid #dbe4f0; border-radius:9px; background:#fff; }
.card h2 { margin:0; color:#0f2744; font:700 17px Manrope,sans-serif; }
label { display:grid; gap:6px; color:#1a3555; font-size:12px; font-weight:700; }
label > span { color:#a44337; }
input,select,textarea { width:100%; padding:10px; border:1px solid #dbe4f0; border-radius:5px; background:#fff; font:400 13px 'DM Sans',sans-serif; }
textarea { resize:vertical; }
.name-fields { display:grid; grid-template-columns:1fr 1fr; gap:12px; }
.check-row { display:flex; align-items:center; gap:8px; }
.check-row input { width:auto; }
.button { justify-self:start; padding:10px 14px; border:0; border-radius:5px; background:#0a468c; color:#fff; font-weight:700; cursor:pointer; }
.button:disabled { opacity:.6; cursor:wait; }
.selected-item,.read-only,.empty { margin:0; color:#5a6e85; font-size:12px; }
.error { color:#a44337; }
.success { color:#0a468c; }
.records ul { display:grid; gap:10px; margin:0; padding:0; list-style:none; }
.records li { display:grid; gap:4px; padding-bottom:10px; border-bottom:1px solid #eef3fa; color:#5a6e85; font-size:12px; }
.records li:last-child { padding-bottom:0; border:0; }
.records li strong { color:#1a3555; }
.records li small { color:#64788e; }
@media(max-width:600px) { .name-fields { grid-template-columns:1fr; } }
</style>
