<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import ConfirmDialog from '../components/common/ConfirmDialog.vue'
import ClaimList from '../components/claims/ClaimList.vue'
import ClaimStatus from '../components/claims/ClaimStatus.vue'
import claimService from '../services/claimService'

const claims = ref([])
const loading = ref(true)
const error = ref('')
const selectedClaim = ref(null)
const cancelTarget = ref(null)
const canceling = ref(false)
const actionError = ref('')
const actionNotice = ref('')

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

async function confirmCancel() {
  const claim = cancelTarget.value
  if (!claim) return
  const publicId = claim.publicId
  if (!publicId) {
    actionError.value = 'This claim is missing its public ID. Refresh the page and try again.'
    cancelTarget.value = null
    return
  }

  canceling.value = true
  actionError.value = ''
  actionNotice.value = ''
  try {
    await claimService.cancel(publicId)
    cancelTarget.value = null
    actionNotice.value = 'Your pending claim was cancelled.'
    await loadClaims()
  } catch (requestError) {
    actionError.value = requestError.message
  } finally {
    canceling.value = false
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
      :show-cancel="true"
      empty-title="No claims yet"
      empty-message="When you submit a claim for a found item, it will appear here."
      @view="selectedClaim = $event"
      @cancel="cancelTarget = $event"
    />

    <p v-if="actionError" class="action-error" role="alert">{{ actionError }}</p>
    <p v-if="actionNotice" class="action-notice" role="status">{{ actionNotice }}</p>

    <RouterLink v-if="!loading && claims.length === 0" class="retry-link" to="/found-items">
      Browse found items ↗
    </RouterLink>

    <div v-if="selectedClaim" class="modal-backdrop" @click.self="selectedClaim = null">
      <section class="claim-dialog" role="dialog" aria-modal="true" aria-labelledby="my-claim-title">
        <button class="close" type="button" aria-label="Close" @click="selectedClaim = null">×</button>
        <p class="eyebrow">CLAIM {{ selectedClaim.publicId ?? selectedClaim.claimId ?? selectedClaim.id }}</p>
        <h2 id="my-claim-title">
          {{ selectedClaim.itemName || selectedClaim.report?.itemName || `Report #${selectedClaim.reportId || '—'}` }}
        </h2>
        <ClaimStatus :status="selectedClaim.status || selectedClaim.claimStatus" />

        <dl>
          <div>
            <dt>Proof description</dt>
            <dd>{{ selectedClaim.verificationAnswer || selectedClaim.proofDescription || selectedClaim.proof || '—' }}</dd>
          </div>
          <div v-if="selectedClaim.reviewNote || selectedClaim.verificationNote">
            <dt>Officer note</dt>
            <dd>{{ selectedClaim.reviewNote || selectedClaim.verificationNote }}</dd>
          </div>
          <div v-if="selectedClaim.reviewedAt">
            <dt>Reviewed at</dt>
            <dd>{{ new Date(selectedClaim.reviewedAt).toLocaleString() }}</dd>
          </div>
        </dl>
      </section>
    </div>

    <ConfirmDialog
      :open="Boolean(cancelTarget)"
      title="Cancel this claim?"
      message="Only a pending claim can be cancelled. You can submit a new claim later if needed."
      confirm-text="Cancel claim"
      cancel-text="Keep claim"
      :destructive="true"
      :busy="canceling"
      @confirm="confirmCancel"
      @cancel="cancelTarget = null"
    />
  </section>
</template>

<style scoped>
.claims-page {
  min-height: 65vh;
  padding-top: 58px;
  padding-bottom: 90px;
}
.eyebrow {
  color: var(--bdu-sky);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
.claims-page h1 {
  margin: 10px 0;
  color: var(--ink);
  font: 800 34px Manrope, sans-serif;
}
.claims-page__intro {
  margin-bottom: 25px;
  color: var(--muted);
  font-size: 13px;
}
.action-error,
.action-notice {
  margin-top: 14px;
  font-size: 12px;
}
.action-error { color: #b42318; }
.action-notice { color: var(--bdu-blue); }
.retry-link {
  display: inline-block;
  margin-top: 16px;
  color: var(--bdu-blue);
  font-size: 12px;
  font-weight: 700;
}
.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: grid;
  place-items: center;
  padding: 18px;
  background: rgba(6, 28, 56, 0.72);
}
.claim-dialog {
  position: relative;
  width: min(100%, 520px);
  padding: 26px;
  border-radius: 14px;
  border-top: 4px solid var(--bdu-blue);
  background: var(--surface);
  box-shadow: var(--shadow-md);
}
.claim-dialog h2 {
  margin: 8px 0 12px;
  color: var(--ink);
  font: 800 22px Manrope, sans-serif;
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
  color: #89918b;
  font-size: 12px;
}
.claim-dialog dd {
  margin: 0;
  color: #34453b;
  font-size: 12px;
  overflow-wrap: anywhere;
}
.close {
  position: absolute;
  right: 15px;
  top: 12px;
  border: 0;
  background: transparent;
  color: #77817b;
  font-size: 26px;
  cursor: pointer;
}
</style>
