<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import itemService from '../services/itemService'
import CampusMap from '../components/locations/CampusMap.vue'

const categories = ref([])
const locations = ref([])
const loading = ref(true)
const error = ref('')

const catForm = reactive({ categoryName: '', description: '' })
const locForm = reactive({ buildingName: '', roomNumber: '', description: '' })
const savingCat = ref(false)
const savingLoc = ref(false)
const catError = ref('')
const locError = ref('')
const categoryStatusId = ref(null)
const locationStatusId = ref(null)
const verifyingLocationId = ref(null)
const verificationSaving = ref(false)
const verificationError = ref('')
const verificationForm = reactive({ latitude: '', longitude: '', coordinateSource: '', confirmed: false })
const verificationPoint = computed(() => {
  const latitudeText = String(verificationForm.latitude).trim()
  const longitudeText = String(verificationForm.longitude).trim()
  if (!latitudeText || !longitudeText) return null
  const latitude = Number(latitudeText)
  const longitude = Number(longitudeText)
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) return null
  return { latitude, longitude }
})

function upsertById(rows, record, idField) {
  if (!record) return rows
  const id = record[idField] ?? record.id
  if (id == null) return rows
  const index = rows.findIndex((row) => (row[idField] ?? row.id) === id)
  if (index < 0) return [...rows, record]
  return rows.map((row, rowIndex) => rowIndex === index ? record : row)
}

onMounted(loadCatalog)

async function loadCatalog() {
  loading.value = true
  error.value = ''
  const [catRes, locRes] = await Promise.allSettled([
    itemService.getAdminCategories(),
    itemService.getAdminLocations(),
  ])
  if (catRes.status === 'fulfilled') {
    categories.value = Array.isArray(catRes.value)
      ? catRes.value
      : catRes.value?.content || catRes.value?.categories || []
  }
  if (locRes.status === 'fulfilled') {
    locations.value = Array.isArray(locRes.value)
      ? locRes.value
      : locRes.value?.content || locRes.value?.locations || []
  }
  if (catRes.status === 'rejected' && locRes.status === 'rejected') {
    error.value = 'Could not load categories and locations from the backend.'
  }
  loading.value = false
}

async function addCategory() {
  savingCat.value = true
  catError.value = ''
  try {
    const created = await itemService.createCategory(catForm)
    categories.value = upsertById(categories.value, created, 'categoryId')
    catForm.categoryName = ''
    catForm.description = ''
  } catch (requestError) {
    catError.value = requestError.message
  } finally {
    savingCat.value = false
  }
}

async function addLocation() {
  savingLoc.value = true
  locError.value = ''
  try {
    const created = await itemService.createLocation(locForm)
    locations.value = upsertById(locations.value, created, 'locationId')
    locForm.buildingName = ''
    locForm.roomNumber = ''
    locForm.description = ''
  } catch (requestError) {
    locError.value = requestError.message
  } finally {
    savingLoc.value = false
  }
}

async function toggleCategoryStatus(category) {
  const id = category.categoryId ?? category.id
  if (id == null) return
  categoryStatusId.value = id
  catError.value = ''
  try {
    const updated = await itemService.updateCategoryStatus(id, !category.active)
    categories.value = upsertById(categories.value, updated, 'categoryId')
  } catch (requestError) {
    catError.value = requestError.message
  } finally {
    categoryStatusId.value = null
  }
}

async function toggleLocationStatus(location) {
  const id = location.locationId ?? location.id
  if (id == null || (location.draft && !location.active)) return
  locationStatusId.value = id
  locError.value = ''
  try {
    const updated = await itemService.updateLocationStatus(id, !location.active)
    locations.value = upsertById(locations.value, updated, 'locationId')
  } catch (requestError) {
    locError.value = requestError.message
  } finally {
    locationStatusId.value = null
  }
}

function openLocationVerification(location) {
  verifyingLocationId.value = location.locationId ?? location.id
  verificationError.value = ''
  verificationForm.latitude = location.latitude ?? ''
  verificationForm.longitude = location.longitude ?? ''
  verificationForm.coordinateSource = location.coordinateSource || ''
  verificationForm.confirmed = false
}

function setVerificationPoint(point) {
  if (!point) return
  verificationForm.latitude = String(point.latitude)
  verificationForm.longitude = String(point.longitude)
}

function cancelLocationVerification() {
  verifyingLocationId.value = null
  verificationError.value = ''
  verificationForm.confirmed = false
}

async function verifyAndActivateLocation(location) {
  const id = location.locationId ?? location.id
  const latitudeText = String(verificationForm.latitude).trim()
  const longitudeText = String(verificationForm.longitude).trim()
  const latitude = Number(latitudeText)
  const longitude = Number(longitudeText)
  const coordinateSource = verificationForm.coordinateSource.trim()

  if (!latitudeText || !longitudeText || !Number.isFinite(latitude) || !Number.isFinite(longitude)
      || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
    verificationError.value = 'Enter valid latitude and longitude coordinates.'
    return
  }
  if (!coordinateSource) {
    verificationError.value = 'Enter the trusted map or campus source used to verify these coordinates.'
    return
  }
  if (!verificationForm.confirmed) {
    verificationError.value = 'Confirm that you checked the coordinates against a trusted source.'
    return
  }

  verificationSaving.value = true
  verificationError.value = ''
  try {
    const updated = await itemService.updateLocation(id, {
      ...location,
      latitude,
      longitude,
      coordinatesVerified: true,
      coordinateSource,
      active: true,
    })
    locations.value = upsertById(locations.value, updated, 'locationId')
    verifyingLocationId.value = null
    verificationForm.confirmed = false
  } catch (requestError) {
    verificationError.value = requestError.message
  } finally {
    verificationSaving.value = false
  }
}
</script>

<template>
  <section class="catalog-page">
    <p class="eyebrow">ADMINISTRATION</p>
    <h1>Categories &amp; campus locations</h1>
    <p class="intro">
      Manage item categories and campus buildings/rooms used for reporting and item handovers.
    </p>

    <p v-if="error" class="error" role="alert">{{ error }}</p>

    <div class="catalog-grid">
      <div class="card">
        <h2>Item categories</h2>
        <form class="inline-form" @submit.prevent="addCategory">
          <input v-model.trim="catForm.categoryName" required maxlength="50" placeholder="Category name (e.g. Electronics)" />
          <input v-model.trim="catForm.description" maxlength="255" placeholder="Description (optional)" />
          <button type="submit" :disabled="savingCat">
            {{ savingCat ? 'Adding…' : 'Add category' }}
          </button>
        </form>
        <p v-if="catError" class="error" role="alert">{{ catError }}</p>

        <ul class="catalog-list">
          <li v-for="cat in categories" :key="cat.categoryId ?? cat.id" class="catalog-entry">
            <div class="catalog-copy">
              <strong>{{ cat.categoryName || cat.name }}</strong>
              <small>{{ cat.description || 'No description' }}</small>
              <span class="status-badge" :class="cat.active ? 'is-active' : 'is-inactive'">
                {{ cat.active ? 'Active' : 'Inactive' }}
              </span>
            </div>
            <button
              type="button"
              class="status-action"
              :disabled="categoryStatusId === (cat.categoryId ?? cat.id)"
              @click="toggleCategoryStatus(cat)"
            >
              {{ categoryStatusId === (cat.categoryId ?? cat.id) ? 'Saving…' : cat.active ? 'Deactivate' : 'Activate' }}
            </button>
          </li>
          <li v-if="!loading && categories.length === 0" class="empty">No categories loaded.</li>
        </ul>
      </div>

      <div class="card">
        <h2>Campus locations</h2>
        <form class="inline-form" @submit.prevent="addLocation">
          <input v-model.trim="locForm.buildingName" required maxlength="100" placeholder="Building name (e.g. Main Library)" />
          <input v-model.trim="locForm.roomNumber" maxlength="50" placeholder="Room / area (optional)" />
          <input v-model.trim="locForm.description" maxlength="255" placeholder="Description (optional)" />
          <button type="submit" :disabled="savingLoc">
            {{ savingLoc ? 'Adding…' : 'Add location' }}
          </button>
        </form>
        <p v-if="locError" class="error" role="alert">{{ locError }}</p>

        <ul class="catalog-list">
          <li v-for="loc in locations" :key="loc.locationId ?? loc.id" class="location-entry">
            <div class="catalog-entry-top">
              <div class="catalog-copy">
                <strong>
                  {{ loc.buildingName }}{{ loc.roomNumber ? ` — ${loc.roomNumber}` : '' }}
                </strong>
                <small>{{ loc.description || 'Campus location' }}</small>
                <span class="status-badge" :class="loc.active ? 'is-active' : 'is-inactive'">
                  {{ loc.draft ? 'Draft — verify coordinates to activate' : loc.active ? 'Active' : 'Inactive' }}
                </span>
              </div>
              <button
                v-if="loc.draft"
                type="button"
                class="status-action"
                :disabled="verificationSaving"
                @click="openLocationVerification(loc)"
              >
                Set coordinates
              </button>
              <button
                v-else
                type="button"
                class="status-action"
                :disabled="locationStatusId === (loc.locationId ?? loc.id)"
                @click="toggleLocationStatus(loc)"
              >
                {{ locationStatusId === (loc.locationId ?? loc.id) ? 'Saving…' : loc.active ? 'Deactivate' : 'Activate' }}
              </button>
            </div>

            <div v-if="verifyingLocationId === (loc.locationId ?? loc.id)" class="verification-panel">
              <p>Choose the location point and verify it against a trusted source before activation.</p>
              <CampusMap
                :model-value="verificationPoint"
                :locations="locations"
                editable
                @update:model-value="setVerificationPoint"
              />
              <div class="coordinate-fields">
                <label>
                  Latitude
                  <input v-model="verificationForm.latitude" type="number" min="-90" max="90" step="any" required />
                </label>
                <label>
                  Longitude
                  <input v-model="verificationForm.longitude" type="number" min="-180" max="180" step="any" required />
                </label>
              </div>
              <label class="source-field">
                Verification source
                <input v-model.trim="verificationForm.coordinateSource" maxlength="250" required placeholder="e.g. official campus map" />
              </label>
              <label class="verification-confirm">
                <input v-model="verificationForm.confirmed" type="checkbox" />
                I checked these coordinates against a trusted map or campus source.
              </label>
              <p v-if="verificationError" class="error" role="alert">{{ verificationError }}</p>
              <div class="verification-actions">
                <button type="button" :disabled="verificationSaving" @click="verifyAndActivateLocation(loc)">
                  {{ verificationSaving ? 'Verifying…' : 'Verify & activate' }}
                </button>
                <button type="button" class="secondary-action" :disabled="verificationSaving" @click="cancelLocationVerification">
                  Cancel
                </button>
              </div>
            </div>
          </li>
          <li v-if="!loading && locations.length === 0" class="empty">No locations loaded.</li>
        </ul>
      </div>
    </div>
  </section>
</template>

<style scoped>
.eyebrow {
  color: #1672c6;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
h1 {
  margin: 8px 0;
  color: #0f2744;
  font: 700 30px Manrope, sans-serif;
}
.intro {
  color: #5a6e85;
  font-size: 13px;
}
.catalog-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
  margin-top: 24px;
  align-items: start;
}
.card {
  padding: 24px;
  border: 1px solid #dbe4f0;
  border-radius: 8px;
  background: #fff;
}
.card h2 {
  margin: 0 0 16px;
  color: #0f2744;
  font: 700 18px Manrope, sans-serif;
}
.inline-form {
  display: grid;
  gap: 10px;
  margin-bottom: 18px;
}
.inline-form input {
  padding: 10px 11px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  font-size: 12px;
}
.inline-form button {
  padding: 10px 14px;
  border: 0;
  border-radius: 5px;
  background: #0a468c;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.catalog-list {
  display: grid;
  gap: 8px;
  list-style: none;
  margin: 0;
  padding: 0;
}
.catalog-list li {
  display: grid;
  gap: 3px;
  padding: 11px 12px;
  border-radius: 6px;
  background: #f1f5fb;
  font-size: 12px;
}
.catalog-list .catalog-entry {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.catalog-copy {
  display: grid;
  gap: 4px;
  min-width: 0;
  flex: 1;
}
.location-entry {
  display: grid !important;
  gap: 12px !important;
}
.catalog-entry-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.verification-panel {
  display: grid;
  gap: 10px;
  padding-top: 12px;
  border-top: 1px solid #dbe4f0;
}
.verification-panel > p:first-child {
  margin: 0;
  color: #69756d;
  font-size: 12px;
}
.coordinate-fields {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}
.coordinate-fields label,
.source-field {
  display: grid;
  gap: 5px;
  color: #536159;
  font-size: 11px;
  font-weight: 700;
}
.coordinate-fields input,
.source-field input {
  width: 100%;
  box-sizing: border-box;
  padding: 9px 10px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  font: 12px 'DM Sans', sans-serif;
}
.verification-confirm {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  color: #536159;
  font-size: 11px;
}
.verification-confirm input {
  margin-top: 2px;
}
.verification-actions {
  display: flex;
  gap: 8px;
}
.verification-actions button {
  padding: 8px 11px;
  border: 0;
  border-radius: 5px;
  background: #0a468c;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
}
.verification-actions .secondary-action {
  border: 1px solid #dbe4f0;
  background: #fff;
  color: #0a468c;
}
.catalog-list small {
  color: #5a6e85;
}
.status-badge {
  width: fit-content;
  padding: 3px 7px;
  border-radius: 999px;
  font-size: 10px;
}
.status-badge.is-active {
  background: #e5f1e9;
  color: #0a468c;
}
.status-badge.is-inactive {
  background: #f2eee6;
  color: #81623c;
}
.status-action {
  flex: 0 0 auto;
  padding: 7px 9px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  background: #fff;
  color: #0a468c;
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
}
.status-action:disabled {
  color: #64788e;
  cursor: not-allowed;
}
.catalog-list .empty {
  color: #64788e;
  text-align: center;
}
.error {
  color: #a44337;
  font-size: 12px;
}
@media (max-width: 820px) {
  .catalog-grid {
    grid-template-columns: 1fr;
  }
}
</style>
