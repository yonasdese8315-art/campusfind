<script setup>
import { ref, watch } from 'vue'
import claimService from '../../services/claimService'

const props = defineProps({
  claimPublicId: { type: String, required: true },
})

const files = ref([])
const loading = ref(false)
const error = ref('')
const downloadingId = ref(null)
let loadSequence = 0

watch(() => props.claimPublicId, loadEvidence, { immediate: true })

async function loadEvidence() {
  const sequence = ++loadSequence
  files.value = []
  error.value = ''
  if (!props.claimPublicId) return

  loading.value = true
  try {
    const result = await claimService.listEvidence(props.claimPublicId)
    if (sequence === loadSequence) files.value = Array.isArray(result) ? result : []
  } catch (requestError) {
    if (sequence === loadSequence) error.value = requestError.message
  } finally {
    if (sequence === loadSequence) loading.value = false
  }
}

async function download(file) {
  downloadingId.value = file.evidenceId
  error.value = ''
  try {
    const result = await claimService.downloadEvidence(props.claimPublicId, file.evidenceId)
    const extension = file.fileType === 'application/pdf' ? 'pdf'
      : file.fileType === 'image/png' ? 'png' : 'jpg'
    const dispositionName = result.contentDisposition.match(/filename\*?=(?:UTF-8''|\")?([^\";]+)/i)?.[1]
    const filename = dispositionName ? decodeURIComponent(dispositionName.replace(/\"/g, ''))
      : `claim-evidence-${file.evidenceId}.${extension}`
    const objectUrl = URL.createObjectURL(result.blob)
    const link = document.createElement('a')
    link.href = objectUrl
    link.download = filename
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(objectUrl)
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    downloadingId.value = null
  }
}
</script>

<template>
  <section class="claim-evidence" aria-label="Claim evidence files">
    <h3>Supporting evidence</h3>
    <p v-if="loading" role="status">Loading evidence files…</p>
    <p v-else-if="error" class="claim-evidence__error" role="alert">{{ error }}</p>
    <p v-else-if="files.length === 0" class="claim-evidence__empty">No files attached to this claim.</p>
    <ul v-else>
      <li v-for="file in files" :key="file.evidenceId">
        <span>{{ file.fileType }} · {{ new Date(file.uploadedAt).toLocaleString() }}</span>
        <button type="button" :disabled="downloadingId === file.evidenceId" @click="download(file)">
          {{ downloadingId === file.evidenceId ? 'Downloading…' : 'Download' }}
        </button>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.claim-evidence { margin-top: 18px; }
.claim-evidence h3 { margin: 0 0 8px; color: #1a3555; font-size: 13px; }
.claim-evidence p { color: #5a6e85; font-size: 12px; }
.claim-evidence__error { color: #a44337 !important; }
.claim-evidence ul { display: grid; gap: 8px; margin: 0; padding: 0; list-style: none; }
.claim-evidence li { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding: 9px 10px; border-radius: 5px; background: #f2f4ee; color: #526158; font-size: 11px; }
.claim-evidence button { flex-shrink: 0; border: 0; border-radius: 4px; padding: 7px 9px; background: #0a468c; color: #fff; font-size: 11px; font-weight: 700; cursor: pointer; }
.claim-evidence button:disabled { opacity: .6; cursor: wait; }
@media (max-width: 480px) { .claim-evidence li { align-items: flex-start; flex-direction: column; } }
</style>
