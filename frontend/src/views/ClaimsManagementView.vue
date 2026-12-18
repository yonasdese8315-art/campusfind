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
const verificationNote = ref('')
const updating = ref(false)
const actionError = ref('')

onMounted(loadClaims)

async function loadClaims() {
  loading.value = true
  error.value = ''
  try {
    const result = await claimService.listPending()
    claims.value = Array.isArray(result) ? result : result?.content || result?.claims || []
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

function openClaim(claim) {
  selectedClaim.value = claim
  verificationNote.value = claim.verificationNote || ''
  actionError.value = ''
}

async function decideClaim(decision) {
  if (!selectedClaim.value) return
  updating.value = true
  actionError.value = ''
  const id = selectedClaim.value.claimId ?? selectedClaim.value.id
  try {
    const updated = await claimService.decide(id, {
      decision,
      verificationNote: verificationNote.value,
    })
    const merged = updated || {
      ...selectedClaim.value,
      claimStatus: decision,
      status: decision,
      verificationNote: verificationNote.value,
    }
    selectedClaim.value = merged
    const index = claims.value.findIndex((c) => (c.claimId ?? c.id) === id)
    if (index !== -1) claims.value[index] = merged
  } catch (requestError) {
    actionError.value = requestError.message
  } finally {
    updating.value = false
  }
}
</script>

<template>
  <section class="claims-admin">
    <p class="eyebrow">OFFICER &amp; ADMIN WORKSPACE</p>
    <h1>Pending claims review</h1>
    <p class="intro">
      Inspect ownership evidence submitted by claimants and approve or reject with a verification note.
    </p>

    <div class="toolbar">
      <span>{{ claims.length }} pending claims</span>
      <button type="button" @click="loadClaims">Refresh</button>
    </div>

    <ClaimList
      :claims="claims"
      :loading="loading"
      :error="error"
      empty-title="No pending claims"
      empty-message="All submitted claims have been reviewed."
      @view="openClaim"
    />

    <div v-if="selectedClaim" class="modal-backdrop" @click.self="selectedClaim = null">
      <section class="claim-dialog" role="dialog" aria-modal="true" aria-labelledby="claim-title">
        <button class="close" type="button" aria-label="Close claim details" @click="selectedClaim = null">×</button>
        <p class="eyebrow">CLAIM #{{ selectedClaim.claimId ?? selectedClaim.id }}</p>
        <h2 id="claim-title">
          {{ selectedClaim.itemName || selectedClaim.report?.itemName || `Report #${selectedClaim.reportId || '—'}` }}
        </h2>
        <ClaimStatus :status="selectedClaim.claimStatus || selectedClaim.status" />

        <dl>
          <div>
            <dt>Claimant</dt>
            <dd>{{ selectedClaim.claimantName || selectedClaim.claimant?.fullName || 'Unknown' }}</dd>
          </div>
          <div>
            <dt>Email / Type</dt>
            <dd>
              {{ selectedClaim.claimantEmail || selectedClaim.claimant?.email || 'Not provided' }}
              <span v-if="selectedClaim.claimantUserType || selectedClaim.claimant?.userType">
                ({{ selectedClaim.claimantUserType || selectedClaim.claimant?.userType }})
              </span>
            </dd>
          </div>
          <div>
            <dt>Proof description</dt>
            <dd>{{ selectedClaim.proofDescription || selectedClaim.proof || 'No proof description provided.' }}</dd>
          </div>
          <div v-if="selectedClaim.proofFilePath">
            <dt>Evidence file</dt>
            <dd>{{ selectedClaim.proofFilePath }}</dd>
          </div>
        </dl>

        <label class="note-field">
          Verification note
          <textarea
            v-model.trim="verificationNote"
            rows="3"
            maxlength="500"
            placeholder="Record verification remarks or reason for approval/rejection."
          />
        </label>

        <p v-if="actionError" class="action-error" role="alert">{{ actionError }}</p>

        <div class="claim-actions">
          <RouterLink
            v-if="String(selectedClaim.claimStatus || selectedClaim.status).toUpperCase() === 'APPROVED'"
            class="handover-link"
            :to="{ name: 'HandoverManagement', query: { claimId: selectedClaim.claimId ?? selectedClaim.id } }"
          >
            Record physical handover →
          </RouterLink>
          <button type="button" :disabled="updating" @click="decideClaim('REJECTED')">
            Reject claim
          </button>
          <button type="button" :disabled="updating" @click="decideClaim('APPROVED')">
            {{ updating ? 'Saving…' : 'Approve claim' }}
          </button>
        </div>
      </section>
    </div>
  </section>
</template>

<style scoped>
.eyebrow {
  color: #829064;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
.claims-admin h1 {
  margin: 8px 0;
  color: #20332d;
  font: 700 30px Manrope, sans-serif;
}
.intro {
  color: #77817b;
  font-size: 13px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 24px 0 14px;
  color: #77817b;
  font-size: 11px;
}
.toolbar button {
  padding: 8px 12px;
  border: 1px solid #dfe3d9;
  border-radius: 5px;
  background: #fff;
  color: #315f4d;
  font-weight: 700;
  cursor: pointer;
}
.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 20;
  display: grid;
  place-items: center;
  padding: 18px;
  background: #15221dcc;
}
.claim-dialog {
  position: relative;
  width: min(100%, 560px);
  padding: 26px;
  border-radius: 9px;
  background: #faf9f6;
  box-shadow: 0 18px 60px #0003;
}
.claim-dialog h2 {
  margin: 8px 0 12px;
  color: #20332d;
  font: 700 22px Manrope, sans-serif;
}
.claim-dialog dl {
  display: grid;
  gap: 12px;
  margin: 20px 0;
}
.claim-dialog dl div {
  display: grid;
  grid-template-columns: 140px 1fr;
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
.note-field {
  display: grid;
  gap: 6px;
  margin-bottom: 16px;
  color: #34453b;
  font-size: 12px;
  font-weight: 700;
}
.note-field textarea {
  width: 100%;
  padding: 10px;
  border: 1px solid #dfe2d9;
  border-radius: 5px;
  background: #fff;
  font: 400 13px 'DM Sans', sans-serif;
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
.claim-actions {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  flex-wrap: wrap;
  gap: 9px;
}
.claim-actions button {
  padding: 10px 14px;
  border: 0;
  border-radius: 5px;
  background: #315f4d;
  color: white;
  font-weight: 700;
  cursor: pointer;
}
.claim-actions button:nth-of-type(1) {
  background: #fbe9e6;
  color: #a44337;
}
.claim-actions button:disabled {
  opacity: 0.6;
  cursor: wait;
}
.handover-link {
  margin-right: auto;
  color: #315f4d;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}
.action-error {
  color: #a44337;
  font-size: 12px;
}
@media (max-width: 540px) {
  .claim-dialog {
    padding: 22px 18px;
  }
  .claim-dialog dl div {
    grid-template-columns: 1fr;
    gap: 4px;
  }
}
</style>
