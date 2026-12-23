<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import ClaimList from '../components/claims/ClaimList.vue'
import ClaimStatus from '../components/claims/ClaimStatus.vue'
import claimService from '../services/claimService'

const claims = ref([])
const loading = ref(true)
const error = ref('')
const selectedClaim = ref(null)
const additionalInformation = ref('')
const responding = ref(false)
const responseError = ref('')

onMounted(loadClaims)

async function loadClaims() {
  loading.value = true
  error.value = ''
  try {
    const result = await claimService.listMine()
    claims.value = Array.isArray(result) ? result : result?.content || result?.claims || []
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

async function respondToRequest() {
  if (!selectedClaim.value || !additionalInformation.value.trim()) return
  responding.value = true
  responseError.value = ''
  try {
    const updated = await claimService.respondToAdditionalInformation(
      selectedClaim.value.publicId,
      additionalInformation.value.trim(),
    )
    selectedClaim.value = updated
    additionalInformation.value = ''
    const index = claims.value.findIndex((claim) => claim.publicId === updated.publicId)
    if (index !== -1) claims.value[index] = updated
  } catch (requestError) {
    responseError.value = requestError.message
  } finally {
    responding.value = false
  }
}
</script>

<template>
  <section class="claims-page section">
    <p class="eyebrow">YOUR ACTIVITY</p>
    <h1>My claims</h1>
    <p class="claims-page__intro">
      Track your ownership claims, verification notes from officers, and approval status.
    </p>

    <ClaimList
      :claims="claims"
      :loading="loading"
      :error="error"
      empty-title="No claims yet"
      empty-message="When you submit a claim for a found item, it will appear here."
      @view="selectedClaim = $event; additionalInformation = ''; responseError = ''"
    />

    <RouterLink v-if="!loading && claims.length === 0" class="retry-link" to="/found-items">
      Browse found items ↗
    </RouterLink>

    <div v-if="selectedClaim" class="modal-backdrop" @click.self="selectedClaim = null">
      <section class="claim-dialog" role="dialog" aria-modal="true" aria-labelledby="my-claim-title">
        <button class="close" type="button" aria-label="Close" @click="selectedClaim = null">×</button>
      <p class="eyebrow">CLAIM · {{ selectedClaim.publicId || '—' }}</p>
        <h2 id="my-claim-title">
          {{ selectedClaim.itemName || selectedClaim.report?.itemName || `Report #${selectedClaim.reportId || '—'}` }}
        </h2>
        <ClaimStatus :status="selectedClaim.claimStatus || selectedClaim.status" />

        <dl>
          <div>
            <dt>Verification answer</dt>
            <dd>{{ selectedClaim.verificationAnswer || '—' }}</dd>
          </div>
          <div v-if="selectedClaim.reviewNote">
            <dt>Officer note</dt>
            <dd>{{ selectedClaim.reviewNote }}</dd>
          </div>
          <div v-if="selectedClaim.reviewedAt">
            <dt>Reviewed at</dt>
            <dd>{{ new Date(selectedClaim.reviewedAt).toLocaleString() }}</dd>
          </div>
        </dl>

        <form v-if="selectedClaim.status === 'ADDITIONAL_INFORMATION_REQUIRED'" class="additional-form" @submit.prevent="respondToRequest">
          <label for="additional-information">Respond to the officer’s request</label>
          <textarea id="additional-information" v-model.trim="additionalInformation" required maxlength="1000" rows="3" />
          <p v-if="responseError" class="response-error" role="alert">{{ responseError }}</p>
          <button type="submit" :disabled="responding">{{ responding ? 'Sending…' : 'Send information' }}</button>
        </form>
      </section>
    </div>
  </section>
</template>

<style scoped>
.claims-page {
  min-height: 65vh;
  padding-top: 58px;
  padding-bottom: 90px;
}
.eyebrow {
  color: #1672c6;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
.claims-page h1 {
  margin: 10px 0;
  color: #0f2744;
  font: 700 38px Manrope, sans-serif;
}
.claims-page__intro {
  margin-bottom: 25px;
  color: #5a6e85;
  font-size: 13px;
}
.additional-form { display:grid; gap:9px; margin-top:20px; }
.additional-form label { color:#1a3555; font-size:12px; font-weight:700; }
.additional-form textarea { width:100%; padding:10px; border:1px solid #dbe4f0; border-radius:5px; font:400 13px 'DM Sans',sans-serif; }
.additional-form button { justify-self:end; padding:9px 12px; border:0; border-radius:5px; background:#0a468c; color:white; font-weight:700; cursor:pointer; }
.additional-form button:disabled { opacity:.6; cursor:wait; }
.response-error { margin:0; color:#a44337; font-size:12px; }
.retry-link {
  display: inline-block;
  margin-top: 16px;
  color: #0a468c;
  font-size: 12px;
  font-weight: 700;
}
.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 30;
  display: grid;
  place-items: center;
  padding: 18px;
  background: #15221dcc;
}
.claim-dialog {
  position: relative;
  width: min(100%, 520px);
  padding: 26px;
  border-radius: 9px;
  background: #f1f5fb;
  box-shadow: 0 18px 60px #0003;
}
.claim-dialog h2 {
  margin: 8px 0 12px;
  color: #0f2744;
  font: 700 22px Manrope, sans-serif;
}
.claim-dialog dl {
  display: grid;
  gap: 14px;
  margin: 22px 0 0;
}
.claim-dialog dl div {
  display: grid;
  grid-template-columns: 135px 1fr;
  gap: 12px;
}
.claim-dialog dt {
  color: #64788e;
  font-size: 12px;
}
.claim-dialog dd {
  margin: 0;
  color: #1a3555;
  font-size: 12px;
  overflow-wrap: anywhere;
}
.close {
  position: absolute;
  right: 15px;
  top: 12px;
  border: 0;
  background: transparent;
  color: #5a6e85;
  font-size: 26px;
  cursor: pointer;
}
</style>
