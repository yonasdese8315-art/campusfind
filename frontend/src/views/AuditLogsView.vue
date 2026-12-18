<script setup>
import { onMounted, reactive, ref } from 'vue'
import userService from '../services/userService'

const logs = ref([])
const loading = ref(true)
const error = ref('')
const filters = reactive({
  action: '',
  actorUserId: '',
})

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
      <button type="submit">Filter</button>
      <button
        type="button"
        class="secondary"
        @click="filters.action = ''; filters.actorUserId = ''; loadLogs()"
      >
        Reset
      </button>
    </form>

    <p v-if="error" class="error" role="alert">{{ error }}</p>

    <div v-if="loading" class="table-state" role="status">Loading audit logs…</div>
    <div v-else-if="logs.length === 0" class="table-state">No audit records match.</div>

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
          <tr v-for="log in logs" :key="log.logId ?? log.id">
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
  color: var(--bdu-sky);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
h1 {
  margin: 8px 0;
  color: var(--ink);
  font: 800 30px Manrope, sans-serif;
}
.intro {
  color: var(--muted);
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
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--ink);
  font-size: 12px;
}
.audit-toolbar button {
  height: 40px;
  padding: 0 16px;
  border: 0;
  border-radius: 8px;
  background: var(--bdu-navy);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.audit-toolbar button.secondary {
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--bdu-blue);
}
.table-wrap {
  overflow: auto;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
}
table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}
th,
td {
  padding: 12px 14px;
  border-bottom: 1px solid var(--line);
  font-size: 12px;
}
th {
  background: var(--surface-soft);
  color: var(--muted);
  font-size: 10px;
  text-transform: uppercase;
}
.action-pill {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 4px;
  background: #e8f1fb;
  color: var(--bdu-navy);
  font: 700 10px 'DM Mono', monospace;
}
.table-state {
  padding: 40px;
  border: 1px dashed var(--line);
  border-radius: 12px;
  color: var(--muted);
  text-align: center;
}
.error {
  color: #b42318;
  font-size: 12px;
}
</style>
