<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import userService from '../services/userService'

const logs = ref([])
const loading = ref(true)
const error = ref('')
const filters = reactive({
  action: '',
  actorUserId: '',
  fromDate: '',
  toDate: '',
})

const visibleLogs = computed(() => logs.value.filter((log) => {
  const date = String(log.createdAt || '').slice(0, 10)
  if (filters.fromDate && date < filters.fromDate) return false
  if (filters.toDate && date > filters.toDate) return false
  return true
}))

onMounted(loadLogs)

async function loadLogs() {
  loading.value = true
  error.value = ''
  try {
    const result = await userService.getAuditLogs({
      action: filters.action || undefined,
      actorUserId: filters.actorUserId || undefined,
    })
    logs.value = Array.isArray(result) ? result : result?.content || result?.logs || []
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section class="audit-page">
    <p class="eyebrow">ADMINISTRATION</p>
    <h1>Audit logs</h1>
    <p class="intro">
      Administrative and security activity records stored in AUDIT_LOGS.
    </p>

    <form class="audit-toolbar" @submit.prevent="loadLogs">
      <input
        v-model.trim="filters.action"
        type="text"
        placeholder="Filter by action (e.g. UPDATE_USER_ROLES)"
      />
      <input
        v-model.trim="filters.actorUserId"
        type="number"
        min="1"
        placeholder="Actor user ID"
      />
      <input v-model="filters.fromDate" type="date" aria-label="Activity from date" />
      <input v-model="filters.toDate" type="date" aria-label="Activity through date" />
      <button type="submit">Filter</button>
      <button
        type="button"
        class="secondary"
        @click="filters.action = ''; filters.actorUserId = ''; filters.fromDate = ''; filters.toDate = ''; loadLogs()"
      >
        Reset
      </button>
    </form>

    <p v-if="error" class="error" role="alert">{{ error }}</p>

    <div v-if="loading" class="table-state" role="status">Loading audit logs…</div>
    <div v-else-if="visibleLogs.length === 0" class="table-state">No audit records match.</div>

    <div v-else class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>ID</th>
            <th>Timestamp</th>
            <th>Action</th>
            <th>Actor</th>
            <th>Target user</th>
            <th>Report ID</th>
            <th>Details</th>
          </tr>
        </thead>
        <tbody>
            <tr v-for="log in visibleLogs" :key="log.publicId ?? log.logId ?? log.id">
            <td>#{{ log.logId ?? log.id }}</td>
            <td>{{ log.createdAt ? new Date(log.createdAt).toLocaleString() : '—' }}</td>
            <td><span class="action-pill">{{ log.action }}</span></td>
            <td>{{ log.actorEmail || (log.actorUserId ? `User #${log.actorUserId}` : '—') }}</td>
            <td>{{ log.targetEmail || (log.targetUserId ? `User #${log.targetUserId}` : '—') }}</td>
            <td>{{ log.reportId ? `#${log.reportId}` : '—' }}</td>
            <td>{{ log.details || '—' }}</td>
          </tr>
        </tbody>
      </table>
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
.audit-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 22px 0 16px;
}
.audit-toolbar input {
  flex: 1 1 200px;
  height: 40px;
  padding: 0 12px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  background: #fff;
  font-size: 12px;
}
.audit-toolbar button {
  height: 40px;
  padding: 0 14px;
  border: 0;
  border-radius: 5px;
  background: #0a468c;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.audit-toolbar button.secondary {
  border: 1px solid #dbe4f0;
  background: #fff;
  color: #0a468c;
}
.table-wrap {
  overflow: auto;
  border: 1px solid #dbe4f0;
  border-radius: 7px;
  background: #fff;
}
table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}
th,
td {
  padding: 12px 14px;
  border-bottom: 1px solid #eef3fa;
  font-size: 12px;
}
th {
  background: #f1f5fb;
  color: #5a6e85;
  font-size: 10px;
  text-transform: uppercase;
}
.action-pill {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 4px;
  background: #e8f1fb;
  color: #0a468c;
  font: 700 10px 'DM Mono', monospace;
}
.table-state {
  padding: 40px;
  border: 1px dashed #dbe4f0;
  border-radius: 7px;
  color: #5a6e85;
  text-align: center;
}
.error {
  color: #a44337;
  font-size: 12px;
}
</style>
