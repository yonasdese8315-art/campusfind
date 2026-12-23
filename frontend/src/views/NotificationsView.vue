<script setup>
import { computed, onMounted, ref } from 'vue'
import LoadingSpinner from '../components/common/LoadingSpinner.vue'
import notificationService from '../services/notificationService'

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
    return notifications.value.filter((n) => !n.isRead && !n.read)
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
    window.dispatchEvent(new Event('campusfind:notifications-changed'))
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
        :class="{ 'notify-card--unread': !item.isRead && !item.read }"
      >
        <div class="notify-card__body">
          <div class="notify-card__meta">
            <span>{{ item.notificationType || 'SYSTEM' }}</span>
            <small v-if="item.createdAt">{{ new Date(item.createdAt).toLocaleString() }}</small>
          </div>
          <h2>{{ item.title }}</h2>
          <p>{{ item.message }}</p>
        </div>

        <button
          v-if="!item.isRead && !item.read"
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
  color: #1672c6;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
h1 {
  margin: 8px 0;
  color: #0f2744;
  font: 700 36px Manrope, sans-serif;
}
.intro {
  margin: 0;
  color: #5a6e85;
  font-size: 13px;
}
.controls {
  display: flex;
  gap: 8px;
}
.controls button {
  padding: 8px 12px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  background: #fff;
  color: #526158;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.controls button.active {
  background: #0a468c;
  border-color: #0a468c;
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
  border: 1px solid #dbe4f0;
  border-radius: 8px;
  background: #fff;
}
.notify-card--unread {
  border-left: 4px solid #0a468c;
  background: #fcfdf9;
}
.notify-card__meta {
  display: flex;
  gap: 12px;
  align-items: center;
  color: #1672c6;
  font: 10px 'DM Mono', monospace;
}
.notify-card__meta small {
  color: #64788e;
}
.notify-card h2 {
  margin: 6px 0 4px;
  color: #0f2744;
  font: 700 16px Manrope, sans-serif;
}
.notify-card p {
  margin: 0;
  color: #5a6e85;
  font-size: 13px;
}
.notify-card button {
  padding: 8px 12px;
  border: 1px solid #d7e0cb;
  border-radius: 5px;
  background: #e8f1fb;
  color: #0a468c;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  white-space: nowrap;
}
.read-label {
  color: #64788e;
  font-size: 11px;
}
.empty-box,
.error-box {
  padding: 36px;
  border: 1px dashed #dbe4f0;
  border-radius: 8px;
  background: #f1f5fb;
  text-align: center;
  color: #5a6e85;
}
.error-box {
  color: #a44337;
}
</style>
