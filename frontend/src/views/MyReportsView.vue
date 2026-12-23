<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import ItemForm from '../components/items/ItemForm.vue'
import ItemImage from '../components/items/ItemImage.vue'
import itemService from '../services/itemService'

const reports = ref([])
const categories = ref([])
const locations = ref([])
const editing = ref(null)
const loading = ref(true)
const saving = ref(false)
const error = ref('')
const imageObjectUrls = new Set()

function clearImageObjectUrls() {
  imageObjectUrls.forEach((url) => URL.revokeObjectURL(url))
  imageObjectUrls.clear()
}

async function addOwnerImage(report) {
  if (!report.reportId) return report
  try {
    const blob = await itemService.getFirstReportImageBlob(report.reportId)
    if (!blob) return report
    const ownerImageUrl = URL.createObjectURL(blob)
    imageObjectUrls.add(ownerImageUrl)
    return { ...report, ownerImageUrl }
  } catch {
    return report
  }
}

function rows(result, key) {
  if (Array.isArray(result)) return result
  return result?.[key] || result?.content || []
}

async function loadReports() {
  loading.value = true
  error.value = ''
  try {
    const result = await itemService.listMine()
    clearImageObjectUrls()
    reports.value = await Promise.all(rows(result, 'items').map(addOwnerImage))
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

onBeforeUnmount(clearImageObjectUrls)

onMounted(async () => {
  const [categoryResult, locationResult] = await Promise.allSettled([
    itemService.getCategories(),
    itemService.getLocations(),
  ])
  if (categoryResult.status === 'fulfilled') categories.value = rows(categoryResult.value, 'categories')
  if (locationResult.status === 'fulfilled') locations.value = rows(locationResult.value, 'locations')
  await loadReports()
})

async function saveReport(payload) {
  saving.value = true
  error.value = ''
  try {
    await itemService.update(editing.value.reportId, payload)
    editing.value = null
    await loadReports()
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    saving.value = false
  }
}

async function archiveReport(report) {
  if (!window.confirm(`Archive your report for “${report.itemName}”?`)) return
  error.value = ''
  try {
    await itemService.remove(report.reportId)
    await loadReports()
  } catch (requestError) {
    error.value = requestError.message
  }
}

function editable(report) {
  return !['CLAIMED', 'RETURNED', 'CLOSED'].includes(String(report.status || '').toUpperCase())
}
</script>

<template>
  <section class="my-reports section">
    <p class="eyebrow">YOUR ACTIVITY</p>
    <h1>My reports</h1>
    <p class="intro">Track the reports you submitted, update eligible reports, and follow review and custody status.</p>

    <p v-if="error" class="error" role="alert">{{ error }}</p>

    <ItemForm
      v-if="editing"
      :item="editing"
      :categories="categories"
      :locations="locations"
      :submitting="saving"
      :error="error"
      @submit="saveReport"
      @cancel="editing = null"
    />

    <p v-else-if="loading" role="status">Loading your reports…</p>
    <div v-else-if="reports.length === 0" class="empty">
      <strong>You have not reported an item yet.</strong>
      <RouterLink class="button" to="/report-item">Create a report</RouterLink>
    </div>

    <div v-else class="report-list">
      <article v-for="report in reports" :key="report.reportId" class="report-card">
        <div v-if="report.ownerImageUrl" class="report-photo">
          <ItemImage :src="report.ownerImageUrl" :alt="report.itemName || 'Your item report'" />
        </div>
        <div class="report-main">
          <p class="report-type">{{ report.reportType }} · {{ report.status }}</p>
          <h2>{{ report.itemName }}</h2>
          <p>{{ report.categoryName || 'Uncategorized' }}<span v-if="report.buildingName"> · {{ report.buildingName }}</span></p>
          <p class="review">Review: {{ report.reviewStatus || '—' }}<span v-if="report.custodyStatus"> · Custody: {{ report.custodyStatus }}</span></p>
          <small>Submitted {{ report.createdAt ? new Date(report.createdAt).toLocaleDateString() : '—' }}</small>
        </div>
        <div class="actions">
          <RouterLink :to="{ name: 'ItemDetails', params: { id: report.reportId } }">View</RouterLink>
          <button v-if="editable(report)" type="button" @click="editing = report">Edit</button>
          <button v-if="editable(report)" class="archive" type="button" @click="archiveReport(report)">Archive</button>
        </div>
      </article>
    </div>
  </section>
</template>

<style scoped>
.my-reports { min-height:65vh; padding-top:58px; padding-bottom:90px; }
.eyebrow { color:#1672c6; font:10px 'DM Mono',monospace; letter-spacing:1px; }
h1 { margin:10px 0; color:#0f2744; font:700 38px Manrope,sans-serif; }
.intro { margin-bottom:25px; color:#5a6e85; font-size:13px; }
.report-list { display:grid; gap:12px; }
.report-card { display:flex; align-items:center; justify-content:space-between; gap:18px; padding:18px; border:1px solid #dbe4f0; border-radius:8px; background:#fff; }
.report-photo { flex:0 0 112px; width:112px; height:88px; overflow:hidden; border-radius:6px; }
.report-main h2 { margin:5px 0; color:#0f2744; font-size:17px; }
.report-main p { margin:3px 0; color:#68766d; font-size:12px; }
.report-main .report-type { color:#1672c6; font:10px 'DM Mono',monospace; }
.report-main small { display:block; margin-top:8px; color:#64788e; }
.review { font-weight:600; }
.actions { display:flex; flex-wrap:wrap; gap:8px; }
.actions a,.actions button,.button { padding:8px 11px; border:1px solid #dbe4f0; border-radius:5px; background:#fff; color:#0a468c; font-size:12px; font-weight:700; text-decoration:none; cursor:pointer; }
.actions .archive { color:#a44337; }
.empty { display:grid; justify-items:start; gap:14px; padding:28px; border:1px dashed #dbe4f0; border-radius:8px; color:#5a6e85; }
.error { color:#a44337; }
@media(max-width:600px) { .report-card { align-items:flex-start; flex-direction:column; } .report-photo { flex:0 0 150px; width:100%; height:150px; } }
</style>
