<script setup>
import { computed, onMounted, ref } from 'vue'
import LoadingSpinner from '../components/common/LoadingSpinner.vue'
import notificationService from '../services/notificationService'
import { RouterLink } from 'vue-router'

const notifications = ref([])
const loading = ref(true)
const error = ref('')
const filterMode = ref('ALL')

onMounted(loadNotifications)

async function loadNotifications() {
  loading.value = true
  error.value = ''
  try {
    const result = await notificationService.list()
    notifications.value = Array.isArray(result)
      ? result
      : result?.content || result?.notifications || []
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

const filtered = computed(() => {
  if (filterMode.value === 'UNREAD') {
    return notifications.value.filter((n) => !(n.read ?? n.isRead ?? false))
  }
  return notifications.value
})

async function markRead(item) {
  const id = item.notificationId ?? item.id
  if (!id) return
  try {
    await notificationService.markAsRead(id)
    item.isRead = true
    item.read = true
  } catch (requestError) {
    error.value = requestError.message
  }
}

async function markAllRead() {
  try {
    await notificationService.markAllAsRead()
    notifications.value.forEach((item) => { item.read = true; item.isRead = true })
  } catch (requestError) {
    error.value = requestError.message
  }
}
</script>

<template>
  <section class="notifications-page section">
    <div class="notifications-head">
      <div>
        <p class="eyebrow">ACTIVITY ALERTS</p>
        <h1>Notifications</h1>
        <p class="intro">Stay updated on claim decisions, item status updates, and potential matches.</p>
      </div>
      <div class="controls">
        <button
          type="button"
          :class="{ active: filterMode === 'ALL' }"
          @click="filterMode = 'ALL'"
        >
          All
        </button>
        <button
          type="button"
          :class="{ active: filterMode === 'UNREAD' }"
          @click="filterMode = 'UNREAD'"
        >
          Unread
        </button>
        <button type="button" @click="loadNotifications">Refresh</button>
        <button type="button" @click="markAllRead">Mark all read</button>
      </div>
    </div>

    <LoadingSpinner v-if="loading" label="Loading notifications…" />
    <p v-else-if="error" class="error-box" role="alert">{{ error }}</p>

    <div v-else-if="filtered.length === 0" class="empty-box">
      <strong>No notifications</strong>
      <p>You’re all caught up.</p>
    </div>

    <ul v-else class="notify-list">
      <li
        v-for="item in filtered"
        :key="item.notificationId ?? item.id"
        class="notify-card"
        :class="{ 'notify-card--unread': !(item.read ?? item.isRead ?? false) }"
      >
        <div class="notify-card__body">
          <div class="notify-card__meta">
            <span>{{ item.notificationType || 'SYSTEM' }}</span>
            <small v-if="item.createdAt">{{ new Date(item.createdAt).toLocaleString() }}</small>
          </div>
          <h2>{{ item.title }}</h2>
          <p>{{ item.message }}</p>
        <RouterLink
          v-if="item.reportPublicId"
          class="notify-open"
          :to="`/items/${item.reportPublicId}`"
        >Open related item →</RouterLink>
        </div>

        <button
          v-if="!(item.read ?? item.isRead ?? false)"
          type="button"
          @click="markRead(item)"
        >
          Mark as read
        </button>
        <span v-else class="read-label">Read</span>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.notifications-page {
  min-height: 65vh;
  padding-top: 56px;
  padding-bottom: 90px;
}
.notifications-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}
.eyebrow {
  color: var(--bdu-sky);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
h1 {
  margin: 8px 0;
  color: var(--ink);
  font: 800 34px Manrope, sans-serif;
}
.intro {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
}
.controls {
  display: flex;
  gap: 8px;
}
.controls button {
  padding: 8px 13px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--muted);
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.controls button.active {
  background: var(--bdu-navy);
  border-color: var(--bdu-navy);
  color: #fff;
}
.notify-list {
  display: grid;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.notify-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 18px 20px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
}
.notify-card--unread {
  border-left: 4px solid var(--bdu-blue);
  background: var(--surface);
}
.notify-card__meta {
  display: flex;
  gap: 12px;
  align-items: center;
  color: var(--bdu-sky);
  font: 700 10px 'DM Mono', monospace;
}
.notify-card__meta small {
  color: var(--muted);
}
.notify-card h2 {
  margin: 6px 0 4px;
  color: var(--ink);
  font: 800 16px Manrope, sans-serif;
}
.notify-card p {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
}
.notify-open { display: inline-block; margin-top: 10px; color: var(--bdu-blue); font-size: 12px; font-weight: 700; text-decoration: none; }
.notify-card button {
  padding: 8px 13px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #e8f1fb;
  color: var(--bdu-navy);
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  white-space: nowrap;
}
.read-label {
  color: #89918b;
  font-size: 11px;
}
.empty-box,
.error-box {
  padding: 36px;
  border: 1px dashed #d8ddd0;
  border-radius: 8px;
  background: #f6f6f1;
  text-align: center;
  color: #77817b;
}
.error-box {
  color: #a44337;
}
</style>
