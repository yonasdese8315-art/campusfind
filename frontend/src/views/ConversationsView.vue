<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import conversationService from '../services/conversationService'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const conversations = ref([])
const active = ref(null)
const activeCase = ref(null)
const loading = ref(true)
const sending = ref(false)
const error = ref('')
const reply = ref('')

const otherMembers = computed(() => (conversation) =>
  (conversation?.members || []).filter((member) => member.userPublicId !== auth.user.value?.publicId),
)

onMounted(loadConversations)

async function loadConversations() {
  loading.value = true
  error.value = ''
  try {
    const result = await conversationService.list()
    conversations.value = Array.isArray(result) ? result : result?.content || result?.conversations || []
    const requestedId = queryValue(route.query.conversation)
    const firstId = conversations.value[0]?.publicId
    if (requestedId) await openConversation(requestedId, findSummary(requestedId))
    else if (firstId) await openConversation(firstId, conversations.value[0])
    else {
      active.value = null
      activeCase.value = null
    }
  } catch (requestError) {
    error.value = requestError?.message || 'Could not load conversations.'
  } finally {
    loading.value = false
  }
}

function queryValue(value) {
  return Array.isArray(value) ? value[0] : value
}

function findSummary(publicId) {
  return conversations.value.find((conversation) => conversation.publicId === publicId) || null
}

function contextFrom(conversation, summary, publicId) {
  const routeId = queryValue(route.query.conversation)
  if (routeId === publicId) {
    const routeName = queryValue(route.query.caseItemName)
    const routeStatus = queryValue(route.query.caseStatus)
    if (routeName || routeStatus) {
      return {
        itemName: routeName || 'Case details unavailable',
        status: routeStatus || 'Unavailable',
        type: queryValue(route.query.caseType) || 'CASE',
      }
    }
  }

  const openingMessage = conversation?.messages?.[0]?.body || summary?.lastMessage || ''
  const openingFields = Object.fromEntries(openingMessage.split('\n').slice(0, 3).map((line) => {
    const separator = line.indexOf(':')
    return separator === -1 ? ['', ''] : [line.slice(0, separator).trim(), line.slice(separator + 1).trim()]
  }))
  const itemReport = conversation?.itemReport || summary?.itemReport || {}
  const claim = conversation?.claim || summary?.claim || {}
  const itemName = conversation?.caseItemName || conversation?.itemName || claim.itemName
    || itemReport.itemName || summary?.caseItemName || summary?.itemName || openingFields['Case item']
  const status = conversation?.caseStatus || claim.status || itemReport.reviewStatus || itemReport.status
    || summary?.caseStatus || summary?.status || openingFields['Case status']
  if (!itemName && !status) return null
  return {
    itemName: itemName || 'Case details unavailable',
    status: status || 'Unavailable',
    type: conversation?.caseType || summary?.caseType || openingFields['Case type'] || (claim.status ? 'CLAIM' : 'FOUND REPORT'),
  }
}

async function openConversation(publicId, summary = null) {
  error.value = ''
  try {
    active.value = await conversationService.get(publicId)
    activeCase.value = contextFrom(active.value, summary, publicId)
    const query = { conversation: publicId }
    if (activeCase.value) {
      query.caseItemName = activeCase.value.itemName
      query.caseStatus = activeCase.value.status
      query.caseType = activeCase.value.type
    }
    if (queryValue(route.query.conversation) !== publicId) {
      await router.replace({ name: 'Messages', query })
    }
  } catch (requestError) {
    error.value = requestError?.message || 'Could not open this conversation.'
  }
}

async function sendMessage() {
  if (!active.value || !reply.value.trim() || sending.value) return
  sending.value = true
  error.value = ''
  try {
    active.value = await conversationService.send(active.value.publicId, reply.value.trim())
    reply.value = ''
    const result = await conversationService.list()
    conversations.value = Array.isArray(result) ? result : result?.content || result?.conversations || []
  } catch (requestError) {
    error.value = requestError?.message || 'Could not send your message.'
  } finally {
    sending.value = false
  }
}

function conversationTitle(conversation) {
  const others = otherMembers.value(conversation)
  return others.map((member) => member.fullName).join(', ') || 'Conversation'
}

function caseTypeLabel(value) {
  return value === 'FOUND_REPORT' ? 'FOUND REPORT' : value || 'CASE'
}

function dateLabel(value) {
  return value ? new Date(value).toLocaleString() : ''
}
</script>

<template>
  <section class="messages-page section">
    <header class="messages-heading">
      <div>
        <p class="eyebrow">PRIVATE MESSAGES</p>
        <h1>Conversations</h1>
        <p class="messages-intro">Your messages are saved with each sender’s role and the full conversation history.</p>
      </div>
    </header>

    <p v-if="error" class="messages-error" role="alert">{{ error }}</p>

    <p v-if="loading" class="messages-state" role="status">Loading conversations…</p>
    <div v-else class="conversation-layout">
      <aside class="conversation-list" aria-label="Conversation history">
        <p v-if="!conversations.length" class="messages-state">No saved conversations yet.</p>
        <button v-for="conversation in conversations" :key="conversation.publicId" type="button"
          class="conversation-item" :class="{ 'conversation-item--active': active?.publicId === conversation.publicId }"
          @click="openConversation(conversation.publicId, conversation)">
          <strong>{{ conversationTitle(conversation) }}</strong>
          <span>{{ conversation.lastMessage }}</span>
          <small>{{ dateLabel(conversation.lastMessageAt) }}</small>
        </button>
      </aside>

      <section v-if="active" class="conversation-panel" aria-label="Selected conversation">
        <header class="conversation-panel__header">
          <div>
            <p class="case-context">
              <span>{{ caseTypeLabel(activeCase?.type) }}</span>
              <strong>{{ activeCase?.itemName || 'Case details unavailable' }}</strong>
              <small>Status: {{ activeCase?.status || 'Unavailable' }}</small>
            </p>
            <h2>{{ conversationTitle(active) }}</h2>
            <p>
              <span v-for="member in active.members" :key="member.userPublicId" class="role-chip">
                {{ member.fullName }} · {{ member.roleSnapshot }}
              </span>
            </p>
          </div>
          <small>Started {{ dateLabel(active.createdAt) }}</small>
        </header>

        <ol class="message-history" aria-label="Messages">
          <li v-for="message in active.messages" :key="message.messageId"
            class="message-entry" :class="{ 'message-entry--mine': message.senderPublicId === auth.user.value?.publicId }">
            <div class="message-entry__meta">
              <strong>{{ message.senderName }}</strong>
              <span>{{ message.senderRoleSnapshot }}</span>
              <time :datetime="message.createdAt">{{ dateLabel(message.createdAt) }}</time>
            </div>
            <p>{{ message.body }}</p>
          </li>
        </ol>

        <form class="reply-form" @submit.prevent="sendMessage">
          <label class="sr-only" for="reply-message">Write a message</label>
          <textarea id="reply-message" v-model="reply" rows="2" maxlength="4000"
            placeholder="Write a message…" required />
          <button class="button" type="submit" :disabled="sending || !reply.trim()">
            {{ sending ? 'Sending…' : 'Send' }}
          </button>
        </form>
      </section>
      <section v-else class="conversation-panel conversation-panel--empty">
        <strong>Select a conversation to read and reply.</strong>
      </section>
    </div>
  </section>
</template>

<style scoped>
.messages-page { padding-top: 54px; padding-bottom: 80px; min-height: 70vh; }
.messages-heading { display:flex; align-items:flex-end; justify-content:space-between; gap:20px; margin-bottom:24px; }
.messages-heading h1 { color:var(--ink); font:700 36px Manrope,sans-serif; margin:10px 0; }
.messages-intro { color:var(--muted); font-size:13px; }
.reply-form textarea { width:100%; border:1px solid var(--line); border-radius:5px; padding:11px; resize:vertical; }
.reply-form .button { cursor:pointer; }
.messages-error { color:#9d3329; background:#fff3f1; border:1px solid #f1d1cc; border-radius:5px; padding:11px 14px; font-size:13px; }
.messages-state { color:var(--muted); padding:18px; }
.conversation-layout { display:grid; grid-template-columns:minmax(220px, 300px) minmax(0, 1fr); min-height:480px; background:#fff; border:1px solid var(--line); border-radius:8px; overflow:hidden; }
.conversation-list { border-right:1px solid var(--line); }
.conversation-item { width:100%; display:grid; gap:6px; padding:15px; border:0; border-bottom:1px solid var(--line); text-align:left; background:#fff; cursor:pointer; }
.conversation-item:hover, .conversation-item--active { background:#f1f3e9; }
.conversation-item strong { color:var(--ink); font-size:13px; }
.conversation-item span { color:var(--muted); font-size:12px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.conversation-item small { color:#929b94; font-size:10px; }
.conversation-panel { display:flex; flex-direction:column; min-width:0; }
.conversation-panel--empty { align-items:center; justify-content:center; color:var(--muted); }
.conversation-panel__header { padding:18px; border-bottom:1px solid var(--line); display:flex; justify-content:space-between; gap:12px; }
.conversation-panel__header h2 { margin:0 0 9px; color:var(--ink); font:700 18px Manrope,sans-serif; }
.conversation-panel__header p { display:flex; flex-wrap:wrap; gap:6px; margin:0; }
.conversation-panel__header small { color:var(--muted); font-size:10px; white-space:nowrap; }
.case-context { display:flex; align-items:center; flex-wrap:wrap; gap:8px; margin:0 0 12px !important; color:var(--muted); font-size:11px; }
.case-context span { color:#536842; font-size:9px; font-weight:700; letter-spacing:.6px; }
.case-context strong { color:var(--ink); font-size:13px; }
.case-context small { color:var(--muted); font-size:10px; }
.role-chip { background:#eef1e3; color:#536842; border-radius:999px; padding:5px 8px; font-size:10px; }
.message-history { list-style:none; margin:0; padding:18px; flex:1; overflow:auto; display:flex; flex-direction:column; gap:13px; max-height:56vh; }
.message-entry { align-self:flex-start; max-width:min(78%, 620px); background:#f3f4ed; padding:11px 13px; border-radius:8px 8px 8px 2px; }
.message-entry--mine { align-self:flex-end; background:#e5eee7; border-radius:8px 8px 2px 8px; }
.message-entry__meta { display:flex; flex-wrap:wrap; align-items:center; gap:8px; font-size:10px; color:var(--muted); }
.message-entry__meta strong { color:var(--ink); }
.message-entry__meta time { color:#929b94; }
.message-entry p { margin:7px 0 0; color:#34443a; font-size:13px; line-height:1.5; white-space:pre-wrap; overflow-wrap:anywhere; }
.reply-form { display:grid; grid-template-columns:1fr auto; gap:10px; padding:14px; border-top:1px solid var(--line); align-items:end; }
.reply-form .button:disabled { opacity:.55; cursor:default; }
.sr-only { position:absolute; width:1px; height:1px; padding:0; margin:-1px; overflow:hidden; clip:rect(0,0,0,0); white-space:nowrap; border:0; }
@media(max-width:700px) {
  .messages-heading { align-items:flex-start; flex-direction:column; }
  .conversation-layout { grid-template-columns:1fr; }
  .conversation-list { border-right:0; border-bottom:1px solid var(--line); max-height:200px; overflow:auto; }
  .conversation-panel { min-height:420px; }
  .message-history { max-height:50vh; }
  .message-entry { max-width:92%; }
  .conversation-panel__header { flex-direction:column; }
  .reply-form { grid-template-columns:1fr; }
  .reply-form .button { justify-self:end; }
}
</style>
