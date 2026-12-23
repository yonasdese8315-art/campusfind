<script setup>
import { computed, onMounted, ref } from 'vue'
import supportMessageService from '../services/supportMessageService'

const messages = ref([])
const loading = ref(true)
const loadError = ref('')
const actionError = ref('')
const updatingId = ref('')
const filter = ref('ALL')

const filteredMessages = computed(() => filter.value === 'ALL'
  ? messages.value
  : messages.value.filter(message => message.status === filter.value))

async function loadInbox() {
  loading.value = true
  loadError.value = ''
  try {
    messages.value = await supportMessageService.listInbox()
  } catch (error) {
    loadError.value = error.message || 'Could not load the support inbox.'
  } finally {
    loading.value = false
  }
}

async function setStatus(message, status) {
  updatingId.value = message.publicId
  actionError.value = ''
  try {
    const updated = await supportMessageService.updateStatus(message.publicId, status)
    const index = messages.value.findIndex(item => item.publicId === message.publicId)
    if (index >= 0) messages.value[index] = updated
  } catch (error) {
    actionError.value = error.message || 'Could not update this message.'
  } finally {
    updatingId.value = ''
  }
}

function formatDate(value) {
  if (!value) return 'Date unavailable'
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
}

function replyLink(message) {
  const subject = encodeURIComponent(`Re: ${message.subject}`)
  return `mailto:${encodeURIComponent(message.senderEmail)}?subject=${subject}`
}

onMounted(loadInbox)
</script>

<template>
  <section class="support-inbox">
    <header class="support-inbox__header">
      <div>
        <p class="support-inbox__eyebrow">CAMPUSFIND SUPPORT</p>
        <h1>Support inbox</h1>
        <p>Messages from visitors and users. Only authorized staff can view this inbox.</p>
      </div>
      <button class="support-inbox__refresh" type="button" :disabled="loading" @click="loadInbox">
        {{ loading ? 'Refreshing…' : 'Refresh' }}
      </button>
    </header>

    <div class="support-inbox__toolbar">
      <label for="support-filter">Show</label>
      <select id="support-filter" v-model="filter">
        <option value="ALL">All messages</option>
        <option value="NEW">New</option>
        <option value="IN_PROGRESS">In progress</option>
        <option value="RESOLVED">Resolved</option>
      </select>
      <span>{{ filteredMessages.length }} shown</span>
    </div>

    <p v-if="loadError" class="support-inbox__error" role="alert">{{ loadError }}</p>
    <p v-if="actionError" class="support-inbox__error" role="alert">{{ actionError }}</p>
    <div v-if="loading && !messages.length" class="support-inbox__state" role="status">Loading support messages…</div>
    <div v-else-if="!loadError && !filteredMessages.length" class="support-inbox__state">
      {{ messages.length ? 'No messages match this filter.' : 'No support messages yet.' }}
    </div>

    <div v-else class="support-inbox__list">
      <article v-for="message in filteredMessages" :key="message.publicId" class="support-message">
        <div class="support-message__top">
          <div>
            <p class="support-message__date">{{ formatDate(message.submittedAt) }}</p>
            <h2>{{ message.subject }}</h2>
          </div>
          <span class="support-message__status" :class="`support-message__status--${message.status.toLowerCase()}`">
            {{ message.status.replace('_', ' ') }}
          </span>
        </div>

        <p class="support-message__sender">
          {{ message.senderName }} · <a :href="`mailto:${message.senderEmail}`">{{ message.senderEmail }}</a>
        </p>
        <p v-if="message.caseReference" class="support-message__reference">
          Case reference: <strong>{{ message.caseReference }}</strong>
        </p>
        <p class="support-message__body">{{ message.message }}</p>

        <footer class="support-message__actions">
          <a class="support-message__reply" :href="replyLink(message)">Reply by email</a>
          <span v-if="message.handledByName" class="support-message__handled">
            {{ message.status === 'RESOLVED' ? 'Resolved' : 'In progress' }} by {{ message.handledByName }}
          </span>
          <button
            v-if="message.status === 'NEW'"
            type="button"
            :disabled="updatingId === message.publicId"
            @click="setStatus(message, 'IN_PROGRESS')"
          >
            Start review
          </button>
          <button
            v-if="message.status !== 'RESOLVED'"
            type="button"
            class="support-message__resolve"
            :disabled="updatingId === message.publicId"
            @click="setStatus(message, 'RESOLVED')"
          >
            Resolve
          </button>
          <button
            v-else
            type="button"
            :disabled="updatingId === message.publicId"
            @click="setStatus(message, 'NEW')"
          >
            Reopen
          </button>
        </footer>
      </article>
    </div>
  </section>
</template>

<style scoped>
.support-inbox { display: grid; gap: 18px; color: var(--ink); }
.support-inbox__header { display: flex; align-items: flex-start; justify-content: space-between; gap: 20px; }
.support-inbox__eyebrow { margin: 0 0 7px; color: var(--bdu-sky); font: 700 10px 'DM Mono', monospace; letter-spacing: .12em; }
.support-inbox__header h1 { margin: 0; color: var(--ink); font: 800 30px Manrope, sans-serif; }
.support-inbox__header p:last-child { margin: 7px 0 0; color: var(--muted); font-size: 13px; }
.support-inbox__refresh { min-height: 38px; padding: 8px 13px; border: 1px solid var(--line); border-radius: 7px; background: #fff; color: var(--bdu-blue); font-size: 12px; font-weight: 700; cursor: pointer; }
.support-inbox__refresh:disabled { opacity: .6; cursor: wait; }
.support-inbox__toolbar { display: flex; align-items: center; gap: 9px; color: var(--muted); font-size: 12px; }
.support-inbox__toolbar select { min-height: 36px; padding: 6px 9px; border: 1px solid var(--line); border-radius: 6px; background: #fff; color: var(--ink); }
.support-inbox__toolbar span { margin-left: auto; }
.support-inbox__state { padding: 30px 20px; border: 1px dashed var(--line); border-radius: 9px; color: var(--muted); text-align: center; font-size: 13px; }
.support-inbox__error { margin: 0; padding: 11px 13px; border-radius: 7px; background: #fff3f1; color: #9d3329; font-size: 12px; }
.support-inbox__list { display: grid; gap: 12px; }
.support-message { padding: 17px; border: 1px solid var(--line); border-radius: 10px; background: #fff; box-shadow: var(--shadow-sm); }
.support-message__top { display: flex; justify-content: space-between; align-items: flex-start; gap: 15px; }
.support-message__date { margin: 0 0 5px; color: var(--muted); font-size: 11px; }
.support-message h2 { margin: 0; color: var(--ink); font: 700 17px Manrope, sans-serif; }
.support-message__status { flex: 0 0 auto; padding: 5px 9px; border-radius: 999px; background: #fff4d6; color: #7d5500; font-size: 10px; font-weight: 800; }
.support-message__status--in_progress { background: #eaf2fc; color: var(--bdu-blue); }
.support-message__status--resolved { background: #e7f3e9; color: #167044; }
.support-message__sender { margin: 10px 0 0; color: var(--muted); font-size: 12px; }
.support-message__sender a { color: var(--bdu-blue); font-weight: 700; text-decoration: none; }
.support-message__reference { margin: 7px 0 0; color: var(--muted); font-size: 11px; }
.support-message__body { margin: 13px 0; color: var(--ink); font-size: 13px; line-height: 1.6; white-space: pre-wrap; overflow-wrap: anywhere; }
.support-message__actions { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; padding-top: 12px; border-top: 1px solid var(--line); }
.support-message__reply, .support-message__actions button { min-height: 34px; display: inline-flex; align-items: center; justify-content: center; padding: 7px 10px; border: 1px solid var(--line); border-radius: 6px; background: #fff; color: var(--bdu-blue); font-size: 11px; font-weight: 800; text-decoration: none; cursor: pointer; }
.support-message__actions button:disabled { opacity: .6; cursor: wait; }
.support-message__actions .support-message__resolve { border-color: var(--bdu-blue); background: var(--bdu-blue); color: #fff; }
.support-message__handled { margin-left: auto; color: var(--muted); font-size: 10px; }
@media (max-width: 600px) {
  .support-inbox__header { flex-direction: column; }
  .support-message__top { flex-direction: column-reverse; }
  .support-message__handled { width: 100%; margin-left: 0; }
}
</style>
