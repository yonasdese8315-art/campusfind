<script setup>
import { onMounted, reactive, ref } from 'vue'
import itemService from '../services/itemService'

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

onMounted(loadCatalog)

async function loadCatalog() {
  loading.value = true
  error.value = ''
  const [catRes, locRes] = await Promise.allSettled([
    itemService.getCategories(),
    itemService.getLocations(),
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
    if (created) categories.value.push(created)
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
    if (created) locations.value.push(created)
    locForm.buildingName = ''
    locForm.roomNumber = ''
    locForm.description = ''
  } catch (requestError) {
    locError.value = requestError.message
  } finally {
    savingLoc.value = false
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
          <li v-for="cat in categories" :key="cat.categoryId ?? cat.id">
            <strong>{{ cat.categoryName || cat.name }}</strong>
            <small>{{ cat.description || 'No description' }}</small>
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
          <li v-for="loc in locations" :key="loc.locationId ?? loc.id">
            <strong>
              {{ loc.buildingName }}{{ loc.roomNumber ? ` — ${loc.roomNumber}` : '' }}
            </strong>
            <small>{{ loc.description || 'Campus location' }}</small>
          </li>
          <li v-if="!loading && locations.length === 0" class="empty">No locations loaded.</li>
        </ul>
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
  border: 1px solid #e5e8de;
  border-radius: 8px;
  background: #fff;
}
.card h2 {
  margin: 0 0 16px;
  color: #20332d;
  font: 700 18px Manrope, sans-serif;
}
.inline-form {
  display: grid;
  gap: 10px;
  margin-bottom: 18px;
}
.inline-form input {
  padding: 10px 11px;
  border: 1px solid #dfe3d9;
  border-radius: 5px;
  font-size: 12px;
}
.inline-form button {
  padding: 10px 14px;
  border: 0;
  border-radius: 5px;
  background: #315f4d;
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
  background: #f6f7f3;
  font-size: 12px;
}
.catalog-list small {
  color: #77817b;
}
.catalog-list .empty {
  color: #89918b;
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
