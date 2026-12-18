<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import ItemList from '../components/items/ItemList.vue'
import itemService from '../services/itemService'

const router = useRouter()
const items = ref([])
const loading = ref(true)
const error = ref('')
const typeFilter = ref('ALL')
const statusFilter = ref('ALL')
const query = ref('')

onMounted(loadItems)

async function loadItems() {
  loading.value = true
  error.value = ''
  try {
    const result = await itemService.list()
    items.value = Array.isArray(result) ? result : result?.content || result?.items || []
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
</script>

<template>
  <section class="management-page">
    <p class="eyebrow">OFFICER &amp; ADMIN WORKSPACE</p>
    <h1>Item reports</h1>
    <p class="intro">Review lost and found item reports and inspect their status across campus.</p>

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
      :loading="loading"
      :error="error"
      empty-title="No item reports match"
      empty-message="Submitted lost and found reports will appear here."
      @view="viewItem"
    />
  </section>
</template>

<style scoped>
.eyebrow {
  color: var(--bdu-sky);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
.management-page h1 {
  margin: 8px 0;
  color: var(--ink);
  font: 800 30px Manrope, sans-serif;
}
.intro {
  color: var(--muted);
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
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--ink);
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
  color: var(--muted);
  font-size: 11px;
}
.meta button {
  padding: 8px 13px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--bdu-blue);
  font-weight: 700;
  cursor: pointer;
}
</style>
