<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import handoverService from '../services/handoverService'
import itemService from '../services/itemService'

const route = useRoute()

const locations = ref([])
const handovers = ref([])
const lookupId = ref('')
const lookupResult = ref(null)
const lookupError = ref('')

const submitting = ref(false)
const submitError = ref('')
const submitSuccess = ref('')

const form = reactive({
  claimId: route.query.claimId ? String(route.query.claimId) : '',
  locationId: '',
  handoverDate: new Date().toISOString().slice(0, 16),
  handoverNote: '',
})

onMounted(async () => {
  const [locRes, listRes] = await Promise.allSettled([
    itemService.getLocations(),
    handoverService.list(),
  ])
  if (locRes.status === 'fulfilled') {
    locations.value = Array.isArray(locRes.value)
      ? locRes.value
      : locRes.value?.content || locRes.value?.locations || []
  }
  if (listRes.status === 'fulfilled') {
    handovers.value = Array.isArray(listRes.value)
      ? listRes.value
      : listRes.value?.content || listRes.value?.handovers || []
  }
})

async function recordHandover() {
  submitting.value = true
  submitError.value = ''
  submitSuccess.value = ''
  try {
    const created = await handoverService.create({
      claimId: form.claimId,
      locationId: form.locationId || null,
      handoverDate: form.handoverDate || null,
      handoverNote: form.handoverNote,
    })
    submitSuccess.value = `Handover recorded successfully${created?.handoverId ? ` (ID #${created.handoverId})` : ''}. The item status is now RETURNED.`
    if (created) handovers.value.unshift(created)
    form.claimId = ''
    form.handoverNote = ''
  } catch (requestError) {
    submitError.value = requestError.message
  } finally {
    submitting.value = false
  }
}

async function searchHandover() {
  if (!lookupId.value) return
  lookupError.value = ''
  lookupResult.value = null
  try {
    lookupResult.value = await handoverService.getById(lookupId.value)
  } catch (requestError) {
    lookupError.value = requestError.message
  }
}
</script>

<template>
  <section class="handover-page">
    <p class="eyebrow">OFFICER &amp; ADMIN WORKSPACE</p>
    <h1>Physical item handovers</h1>
    <p class="intro">
      Record the physical return of an item for an <strong>APPROVED</strong> claim. Each approved claim can have at most one handover record, which transitions the report status to <strong>RETURNED</strong>.
    </p>

    <div class="handover-grid">
      <form class="card" @submit.prevent="recordHandover">
        <h2>Record handover</h2>

        <label>
          Approved Claim ID <span>*</span>
          <input
            v-model.trim="form.claimId"
            type="number"
            min="1"
            required
            placeholder="e.g. 12"
          />
        </label>

        <label>
          Handover location
          <select v-model="form.locationId">
            <option value="">Select campus location (optional)</option>
            <option
              v-for="loc in locations"
              :key="loc.locationId ?? loc.id"
              :value="loc.locationId ?? loc.id"
            >
              {{ loc.buildingName }}{{ loc.roomNumber ? ` — ${loc.roomNumber}` : '' }}
            </option>
          </select>
        </label>

        <label>
          Handover date &amp; time
          <input v-model="form.handoverDate" type="datetime-local" />
        </label>

        <label>
          Handover note
          <textarea
            v-model.trim="form.handoverNote"
            rows="3"
            maxlength="500"
            placeholder="e.g. Verified student ID card at Campus Security Office desk."
          />
        </label>

        <p v-if="submitError" class="error" role="alert">{{ submitError }}</p>
        <p v-if="submitSuccess" class="success" role="status">{{ submitSuccess }}</p>

        <button class="button" type="submit" :disabled="submitting">
          {{ submitting ? 'Recording…' : 'Record physical handover' }}
        </button>
      </form>

      <div class="side-column">
        <form class="card" @submit.prevent="searchHandover">
          <h2>Lookup handover record</h2>
          <div class="lookup-row">
            <input v-model.trim="lookupId" type="number" min="1" required placeholder="Handover ID" />
            <button type="submit">Lookup</button>
          </div>
          <p v-if="lookupError" class="error" role="alert">{{ lookupError }}</p>
          <dl v-if="lookupResult" class="lookup-details">
            <div><dt>Handover ID</dt><dd>#{{ lookupResult.handoverId ?? lookupResult.id }}</dd></div>
            <div><dt>Claim ID</dt><dd>#{{ lookupResult.claimId }}</dd></div>
            <div><dt>Officer</dt><dd>{{ lookupResult.officerName || lookupResult.officerUserId || '—' }}</dd></div>
            <div><dt>Date</dt><dd>{{ lookupResult.handoverDate || '—' }}</dd></div>
            <div><dt>Note</dt><dd>{{ lookupResult.handoverNote || '—' }}</dd></div>
          </dl>
        </form>

        <section v-if="handovers.length" class="card">
          <h2>Recent handovers</h2>
          <ul class="handover-list">
            <li v-for="h in handovers" :key="h.handoverId ?? h.id">
              <strong>Handover #{{ h.handoverId ?? h.id }} · Claim #{{ h.claimId }}</strong>
              <small>{{ h.handoverNote || 'Completed' }}</small>
            </li>
          </ul>
        </section>
      </div>
    </div>
  </section>
</template>

<style scoped>
.eyebrow {
  color: #829064;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
h1 {
  margin: 8px 0;
  color: #20332d;
  font: 700 30px Manrope, sans-serif;
}
.intro {
  color: #77817b;
  font-size: 13px;
  max-width: 680px;
  line-height: 1.6;
}
.handover-grid {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 20px;
  margin-top: 24px;
  align-items: start;
}
.side-column {
  display: grid;
  gap: 20px;
}
.card {
  padding: 24px;
  border: 1px solid #e5e8de;
  border-radius: 8px;
  background: #fff;
}
.card h2 {
  margin: 0 0 16px;
  color: #20332d;
  font: 700 18px Manrope, sans-serif;
}
.card label {
  display: grid;
  gap: 6px;
  margin-bottom: 14px;
  color: #34453b;
  font-size: 12px;
  font-weight: 700;
}
.card label span {
  color: #a44337;
}
.card input,
.card select,
.card textarea {
  width: 100%;
  padding: 10px 11px;
  border: 1px solid #dfe3d9;
  border-radius: 5px;
  background: #fff;
  font: 400 13px 'DM Sans', sans-serif;
}
.lookup-row {
  display: flex;
  gap: 8px;
}
.lookup-row button {
  padding: 0 14px;
  border: 0;
  border-radius: 5px;
  background: #315f4d;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.lookup-details {
  display: grid;
  gap: 8px;
  margin: 16px 0 0;
}
.lookup-details div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 6px;
  border-bottom: 1px solid #eef0ea;
  font-size: 12px;
}
.lookup-details dt {
  color: #77817b;
}
.lookup-details dd {
  margin: 0;
  color: #20332d;
  font-weight: 600;
}
.handover-list {
  display: grid;
  gap: 10px;
  list-style: none;
  margin: 0;
  padding: 0;
}
.handover-list li {
  display: grid;
  gap: 3px;
  padding: 10px;
  border-radius: 6px;
  background: #f6f7f3;
  font-size: 12px;
}
.handover-list small {
  color: #77817b;
}
.error {
  color: #a44337;
  font-size: 12px;
}
.success {
  color: #315f4d;
  font-size: 12px;
}
@media (max-width: 820px) {
  .handover-grid {
    grid-template-columns: 1fr;
  }
}
</style>
