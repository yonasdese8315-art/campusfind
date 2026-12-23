<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import ItemList from '../components/items/ItemList.vue'
import conversationService from '../services/conversationService'
import itemService from '../services/itemService'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const items = ref([])
const pendingReview = ref([])
const awaitingReceipt = ref([])
const loading = ref(true)
const error = ref('')
const typeFilter = ref('ALL')
const statusFilter = ref('ALL')
const query = ref('')
const messagingReportPublicId = ref('')
const messageError = ref('')

onMounted(loadItems)

async function loadItems() {
  loading.value = true
  error.value = ''
  try {
    const requests = [itemService.list()]
    if (auth.isOfficer.value) {
      requests.push(itemService.listFoundReportsPendingReview(), itemService.listFoundReportsAwaitingReceipt())
    }
    const [itemResult, reviewResult, receiptResult] = await Promise.allSettled(requests)
    if (itemResult.status === 'fulfilled') {
      items.value = Array.isArray(itemResult.value) ? itemResult.value : itemResult.value?.content || itemResult.value?.items || []
    } else throw itemResult.reason
    if (reviewResult?.status === 'fulfilled') pendingReview.value = Array.isArray(reviewResult.value) ? reviewResult.value : reviewResult.value?.items || []
    if (receiptResult?.status === 'fulfilled') awaitingReceipt.value = Array.isArray(receiptResult.value) ? receiptResult.value : receiptResult.value?.items || []
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

const filteredItems = computed(() =>
  items.value.filter((item) => {
    const type = String(item.reportType || item.type || '').toUpperCase()
    const status = String(item.status || '').toUpperCase()
    if (typeFilter.value !== 'ALL' && type !== typeFilter.value) return false
    if (statusFilter.value !== 'ALL' && status !== statusFilter.value) return false
    if (query.value) {
      const hay = `${item.itemName || item.name || ''} ${item.description || ''}`.toLowerCase()
      if (!hay.includes(query.value.toLowerCase())) return false
    }
    return true
  }),
)

function viewItem(item) {
  router.push({ name: 'ItemDetails', params: { id: item.reportId ?? item.id } })
}

async function reviewReport(report, decision) {
  let reason = ''
  if (decision === 'REJECTED') {
    reason = window.prompt('Enter a reason for rejecting this found report:') || ''
    if (!reason.trim()) return
  }
  try {
    await itemService.reviewFoundReport(report.publicId, decision, reason)
    await loadItems()
  } catch (requestError) {
    error.value = requestError.message
  }
}

async function messageFinder(report) {
  if (!report.publicId || messagingReportPublicId.value) return
  messagingReportPublicId.value = report.publicId
  messageError.value = ''
  const itemName = report.itemName || 'the found item'
  const caseStatus = report.reviewStatus || report.status || 'UNKNOWN'
  try {
    const conversation = await conversationService.create({
      itemReportId: report.publicId,
      message: `Case item: ${itemName.replace(/[\r\n]+/g, ' ').trim()}\nCase status: ${caseStatus}\nCase type: FOUND REPORT\n\nI’m contacting you about this found-item report. Please reply here if you have any questions.`,
    })
    await router.push({
      name: 'Messages',
      query: {
        conversation: conversation.publicId,
        caseItemName: itemName,
        caseStatus,
        caseType: 'FOUND_REPORT',
      },
    })
  } catch (requestError) {
    messageError.value = requestError.message
  } finally {
    messagingReportPublicId.value = ''
  }
}
</script>

<template>
  <section class="management-page">
    <p class="eyebrow">{{ auth.isOfficer.value ? 'OFFICER WORKSPACE' : 'ADMIN OVERSIGHT' }}</p>
    <h1>Item reports</h1>
    <p class="intro">{{ auth.isOfficer.value ? 'Review submitted found reports, record receipt, and inspect item status.' : 'Review operational item records and current custody status.' }}</p>
    <p v-if="messageError" class="message-error" role="alert">{{ messageError }}</p>

    <div v-if="auth.isOfficer.value" class="task-queues">
      <section class="task-card">
        <h2>Found reports awaiting review <span>{{ pendingReview.length }}</span></h2>
        <p v-if="!pendingReview.length" class="empty-note">No reports need review.</p>
        <ul v-else>
          <li v-for="report in pendingReview" :key="report.publicId">
            <strong>{{ report.itemName }}</strong>
            <small>{{ report.reporterName || 'Reporter' }} · {{ report.createdAt || '' }}</small>
            <RouterLink :to="{ name: 'ItemDetails', params: { id: report.reportId } }">View private details and photo →</RouterLink>
            <div class="task-actions">
              <button type="button" @click="reviewReport(report, 'REJECTED')">Reject</button>
              <button type="button" @click="reviewReport(report, 'APPROVED')">Approve</button>
            </div>
          </li>
        </ul>
      </section>
      <section class="task-card">
        <h2>Approved reports awaiting receipt <span>{{ awaitingReceipt.length }}</span></h2>
        <p v-if="!awaitingReceipt.length" class="empty-note">No items need receipt.</p>
        <ul v-else>
          <li v-for="report in awaitingReceipt" :key="report.publicId">
            <strong>{{ report.itemName }}</strong>
            <small>{{ report.buildingName || 'Location not provided' }} · {{ report.reporterName || 'Reporter' }}</small>
            <div class="receipt-actions">
              <RouterLink :to="{ name: 'ItemDetails', params: { id: report.reportId } }">View report →</RouterLink>
              <RouterLink :to="{ name: 'HandoverManagement', query: { reportPublicId: report.publicId } }">Record office receipt →</RouterLink>
            </div>
          </li>
        </ul>
      </section>
    </div>

    <div class="toolbar">
      <div class="filters">
        <input v-model.trim="query" type="search" placeholder="Filter by item name or description" />
        <select v-model="typeFilter" aria-label="Filter by report type">
          <option value="ALL">All types</option>
          <option value="LOST">LOST</option>
          <option value="FOUND">FOUND</option>
        </select>
        <select v-model="statusFilter" aria-label="Filter by status">
          <option value="ALL">All statuses</option>
          <option value="LOST">LOST</option>
          <option value="FOUND">FOUND</option>
          <option value="CLAIMED">CLAIMED</option>
          <option value="RETURNED">RETURNED</option>
          <option value="CLOSED">CLOSED</option>
        </select>
      </div>
      <div class="meta">
        <span>{{ filteredItems.length }} reports</span>
        <button type="button" @click="loadItems">Refresh</button>
      </div>
    </div>

    <ItemList
      :items="filteredItems"
      :allow-claim="false"
      :allow-message-finder="auth.isOfficer.value && !auth.isAdmin.value"
      :message-pending="messagingReportPublicId"
      :loading="loading"
      :error="error"
      empty-title="No item reports match"
      empty-message="Submitted lost and found reports will appear here."
      @view="viewItem"
      @message-finder="messageFinder"
    />
  </section>
</template>

<style scoped>
.task-queues { display:grid; grid-template-columns:repeat(auto-fit,minmax(260px,1fr)); gap:12px; margin:20px 0; }
.task-card { padding:16px; border:1px solid #dbe4f0; border-radius:8px; background:#fff; }
.task-card h2 { display:flex; justify-content:space-between; margin:0 0 12px; color:#0f2744; font-size:14px; }
.task-card h2 span { color:#1672c6; }
.task-card ul { display:grid; gap:10px; margin:0; padding:0; list-style:none; }
.task-card li { display:grid; gap:4px; padding-bottom:9px; border-bottom:1px solid #eef3fa; color:#1a3555; font-size:12px; }
.task-card li:last-child { border:0; padding-bottom:0; }
.task-card small,.empty-note { color:#64788e; font-size:11px; }
.task-card a { color:#0a468c; font-size:11px; font-weight:700; }
.task-actions { display:flex; gap:7px; flex-wrap:wrap; }
.task-actions button { padding:6px 9px; border:1px solid #dbe4f0; border-radius:4px; background:#fff; color:#0a468c; cursor:pointer; }
.task-actions button:first-child { color:#a44337; }
.receipt-actions { display:flex; align-items:center; flex-wrap:wrap; gap:12px; }
.task-actions button:disabled { opacity:.6; cursor:wait; }
.message-error { margin:12px 0; padding:10px 12px; border:1px solid #f1d1cc; border-radius:5px; background:#fff3f1; color:#9d3329; font-size:12px; }
.eyebrow {
  color: #1672c6;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
.management-page h1 {
  margin: 8px 0;
  color: #0f2744;
  font: 700 30px Manrope, sans-serif;
}
.intro {
  color: #5a6e85;
  font-size: 13px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin: 22px 0 18px;
}
.filters {
  display: flex;
  gap: 8px;
  flex: 1;
  flex-wrap: wrap;
}
.filters input,
.filters select {
  height: 38px;
  padding: 0 11px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  background: #fff;
  font-size: 12px;
}
.filters input {
  min-width: 220px;
  flex: 1;
}
.meta {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #5a6e85;
  font-size: 11px;
}
.meta button {
  padding: 8px 12px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  background: #fff;
  color: #0a468c;
  font-weight: 700;
  cursor: pointer;
}
</style>
