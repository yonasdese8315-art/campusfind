<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import ClaimList from '../components/claims/ClaimList.vue'
import ClaimStatus from '../components/claims/ClaimStatus.vue'
import ClaimEvidenceList from '../components/claims/ClaimEvidenceList.vue'
import ItemImage from '../components/items/ItemImage.vue'
import claimService from '../services/claimService'
import conversationService from '../services/conversationService'
import itemService from '../services/itemService'
import userService from '../services/userService'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const claims = ref([])
const loading = ref(true)
const error = ref('')
const selectedClaim = ref(null)
const selectedReport = ref(null)
const selectedReportImageUrl = ref('')
const reportLoadError = ref('')
const verificationNote = ref('')
const updating = ref(false)
const actionError = ref('')
const officers = ref([])
const selectedOfficer = ref('')
const reassignmentReason = ref('')
const messagingClaim = ref(false)
let reportRequestVersion = 0

onMounted(loadClaims)

async function loadClaims() {
  loading.value = true
  error.value = ''
  try {
    if (auth.isAdmin.value) {
      const [result, users] = await Promise.all([claimService.listAllForAdmin(), userService.list()])
      claims.value = Array.isArray(result) ? result : result?.content || result?.claims || []
      const userRows = Array.isArray(users) ? users : users?.content || []
      officers.value = userRows.filter((user) =>
        user.accountStatus === 'ACTIVE' && Array.isArray(user.roles) && user.roles.includes('OFFICER'))
    } else {
      const [pending, assigned] = await Promise.all([
        claimService.listPending(),
        claimService.listAssigned(),
      ])
      const pendingRows = Array.isArray(pending) ? pending : pending?.content || []
      const assignedRows = Array.isArray(assigned) ? assigned : assigned?.content || []
      claims.value = [...pendingRows, ...assignedRows]
    }
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

function clearReportImage() {
  if (selectedReportImageUrl.value) URL.revokeObjectURL(selectedReportImageUrl.value)
  selectedReportImageUrl.value = ''
}

async function openClaim(claim) {
  const requestVersion = ++reportRequestVersion
  selectedClaim.value = claim
  selectedReport.value = null
  clearReportImage()
  reportLoadError.value = ''
  verificationNote.value = claim.reviewNote || ''
  selectedOfficer.value = claim.assignedOfficerPublicId || ''
  reassignmentReason.value = ''
  actionError.value = ''
  messagingClaim.value = false
  try {
    if (!claim.reportId) throw new Error('This claim has no linked item report.')
    const report = await itemService.getById(claim.reportId)
    if (requestVersion !== reportRequestVersion) return
    selectedReport.value = report
    const blob = await itemService.getFirstReportImageBlob(claim.reportId)
    if (blob && requestVersion === reportRequestVersion) {
      selectedReportImageUrl.value = URL.createObjectURL(blob)
    }
  } catch (requestError) {
    if (requestVersion === reportRequestVersion) reportLoadError.value = requestError.message
  }
}

onBeforeUnmount(() => {
  reportRequestVersion += 1
  clearReportImage()
})

function replaceClaim(updated) {
  selectedClaim.value = updated
  const index = claims.value.findIndex((claim) => claim.publicId === updated.publicId)
  if (index !== -1) claims.value[index] = updated
}

async function runAction(action) {
  if (!selectedClaim.value) return
  updating.value = true
  actionError.value = ''
  try {
    const updated = await action(selectedClaim.value.publicId)
    replaceClaim(updated)
  } catch (requestError) {
    actionError.value = requestError.message
  } finally {
    updating.value = false
  }
}

const takeClaim = () => runAction((id) => claimService.takeResponsibility(id))
const startReview = () => runAction((id) => claimService.startReview(id))
const approveClaim = () => runAction((id) => claimService.decide(id, {
  decision: 'APPROVED', verificationNote: verificationNote.value,
}))
const rejectClaim = () => runAction((id) => claimService.decide(id, {
  decision: 'REJECTED', verificationNote: verificationNote.value,
}))
const requestInformation = () => runAction((id) => claimService.requestAdditionalInformation(id, verificationNote.value))
const reassignClaim = () => runAction((id) => claimService.reassign(
  id,
  selectedOfficer.value,
  reassignmentReason.value,
))
const canReassign = (claim) => !['APPROVED', 'REJECTED', 'CANCELLED'].includes(claim.status)

async function messageClaimant() {
  if (!selectedClaim.value || messagingClaim.value) return
  messagingClaim.value = true
  actionError.value = ''
  const itemName = selectedClaim.value.itemName || selectedClaim.value.report?.itemName || 'the reported item'
  const caseStatus = selectedClaim.value.status || 'UNKNOWN'
  try {
    const conversation = await conversationService.create({
      claimId: selectedClaim.value.publicId,
      message: `Case item: ${itemName.replace(/[\r\n]+/g, ' ').trim()}\nCase status: ${caseStatus}\nCase type: CLAIM\n\nI’m contacting you about this claim. Please reply here if you have any questions.`,
    })
    await router.push({
      name: 'Messages',
      query: {
        conversation: conversation.publicId,
        caseItemName: itemName,
        caseStatus,
        caseType: 'CLAIM',
      },
    })
  } catch (requestError) {
    actionError.value = requestError.message
  } finally {
    messagingClaim.value = false
  }
}
</script>

<template>
  <section class="claims-admin">
    <p class="eyebrow">{{ auth.isAdmin.value ? 'ADMIN OVERSIGHT' : 'OFFICER WORKSPACE' }}</p>
    <h1>{{ auth.isAdmin.value ? 'Claims overview' : 'Claim review queue' }}</h1>
    <p class="intro">
      {{ auth.isAdmin.value ? 'Review claim status and officer assignment history.' : 'Take responsibility for a claim, inspect evidence, and record a reasoned decision.' }}
    </p>

    <div class="toolbar">
      <span>{{ claims.length }} claims</span>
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
          <p class="eyebrow">CLAIM · {{ selectedClaim.publicId }}</p>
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
            <dt>Assigned officer</dt>
            <dd>{{ selectedClaim.assignedOfficerName || 'Unassigned' }}</dd>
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
            <dt>Verification answer</dt>
            <dd>{{ selectedClaim.verificationAnswer || 'No verification answer provided.' }}</dd>
          </div>
        </dl>

        <section class="report-verification">
          <h3>Found report details</h3>
          <div v-if="reportLoadError" class="report-load-error">
            <p class="action-error" role="alert">{{ reportLoadError }}</p>
            <button type="button" @click="openClaim(selectedClaim)">Retry loading report details</button>
          </div>
          <template v-else-if="selectedReport">
            <p>{{ selectedReport.description }}</p>
            <div v-if="selectedReport.verificationDetails" class="private-details">
              <strong>Private verification clues</strong>
              <p>{{ selectedReport.verificationDetails }}</p>
            </div>
            <div v-if="selectedReportImageUrl" class="report-photo">
              <ItemImage :src="selectedReportImageUrl" :alt="selectedReport.itemName || 'Found item report'" />
            </div>
          </template>
          <p v-else role="status">Loading report verification details…</p>
        </section>

        <ClaimEvidenceList v-if="selectedClaim.publicId" :key="`${selectedClaim.publicId}-${selectedClaim.status}`" :claim-public-id="selectedClaim.publicId" />

        <label v-if="auth.isOfficer.value && selectedClaim.status === 'UNDER_REVIEW'" class="note-field">
          Verification note
          <textarea
            v-model.trim="verificationNote"
            rows="3"
            maxlength="500"
            placeholder="Explain the decision or what additional evidence is needed."
          />
        </label>

        <p v-if="actionError" class="action-error" role="alert">{{ actionError }}</p>

        <form v-if="auth.isAdmin.value && canReassign(selectedClaim)" class="reassignment-form" @submit.prevent="reassignClaim">
          <label>
            Assign or reassign officer
            <select v-model="selectedOfficer" required>
              <option value="">Select an active officer</option>
              <option v-for="officer in officers" :key="officer.publicId" :value="officer.publicId">
                {{ officer.fullName }}
              </option>
            </select>
          </label>
          <label>Reason<textarea v-model.trim="reassignmentReason" required maxlength="1000" rows="2" /></label>
          <button type="submit" :disabled="updating">{{ updating ? 'Saving…' : 'Save assignment' }}</button>
        </form>

        <div v-if="auth.isOfficer.value" class="claim-actions">
          <button
            v-if="!auth.isAdmin.value && !['REJECTED', 'CANCELLED'].includes(selectedClaim.status)"
            class="message-claimant"
            type="button"
            :disabled="messagingClaim"
            @click="messageClaimant"
          >
            {{ messagingClaim ? 'Opening…' : 'Message claimant' }}
          </button>
          <button v-if="selectedClaim.status === 'PENDING'" type="button" :disabled="updating" @click="takeClaim">
            {{ updating ? 'Assigning…' : 'Take responsibility' }}
          </button>
          <button v-if="selectedClaim.status === 'ASSIGNED'" type="button" :disabled="updating" @click="startReview">
            {{ updating ? 'Starting…' : 'Start review' }}
          </button>
          <RouterLink
            v-if="selectedClaim.status === 'APPROVED'"
            class="handover-link"
            :to="{ name: 'HandoverManagement', query: { claimPublicId: selectedClaim.publicId } }"
          >
            Record physical handover →
          </RouterLink>
          <template v-if="selectedClaim.status === 'UNDER_REVIEW'">
            <button type="button" :disabled="updating || !verificationNote.trim()" @click="rejectClaim">Reject claim</button>
            <button type="button" :disabled="updating || !verificationNote.trim()" @click="requestInformation">Request information</button>
            <button type="button" :disabled="updating || !selectedReport || !!reportLoadError" @click="approveClaim">
              {{ updating ? 'Saving…' : 'Approve claim' }}
            </button>
          </template>
        </div>
        <p v-else class="read-only-note">Administrative view only. Officer actions are disabled here.</p>
      </section>
    </div>
  </section>
</template>

<style scoped>
.eyebrow {
  color: #1672c6;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
.claims-admin h1 {
  margin: 8px 0;
  color: #0f2744;
  font: 700 30px Manrope, sans-serif;
}
.intro {
  color: #5a6e85;
  font-size: 13px;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 24px 0 14px;
  color: #5a6e85;
  font-size: 11px;
}
.toolbar button {
  padding: 8px 12px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  background: #fff;
  color: #0a468c;
  font-weight: 700;
  cursor: pointer;
}
.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 20;
  display: grid;
  place-items: start center;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 18px;
  background: #15221dcc;
}
.claim-dialog {
  position: relative;
  width: min(100%, 560px);
  max-height: calc(100vh - 36px);
  max-height: calc(100dvh - 36px);
  overflow-y: auto;
  overscroll-behavior: contain;
  margin: auto 0;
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
  gap: 12px;
  margin: 20px 0;
}
.claim-dialog dl div {
  display: grid;
  grid-template-columns: 140px 1fr;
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
.report-verification {
  display: grid;
  gap: 8px;
  margin: 18px 0;
  padding: 13px;
  border: 1px solid #eadfbd;
  border-radius: 6px;
  background: #fbf8ed;
}
.report-verification h3 { margin: 0; color: #4d5139; font-size: 13px; }
.report-verification > p, .private-details p { margin: 0; color: #526158; font-size: 12px; line-height: 1.6; white-space: pre-wrap; }
.private-details { display: grid; gap: 4px; padding-top: 8px; border-top: 1px solid #e8dfc6; }
.private-details strong { color: #4d5139; font-size: 11px; }
.report-load-error button { border: 0; padding: 0; background: transparent; color: #0a468c; font-size: 11px; font-weight: 700; cursor: pointer; }
.report-photo { height: 180px; overflow: hidden; border-radius: 5px; }
.note-field {
  display: grid;
  gap: 6px;
  margin-bottom: 16px;
  color: #1a3555;
  font-size: 12px;
  font-weight: 700;
}
.note-field textarea {
  width: 100%;
  padding: 10px;
  border: 1px solid #dbe4f0;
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
  color: #5a6e85;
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
  background: #0a468c;
  color: white;
  font-weight: 700;
  cursor: pointer;
}
.claim-actions button:nth-of-type(1) {
  background: #fbe9e6;
  color: #a44337;
}
.claim-actions button.message-claimant {
  background: #0a468c;
  color: #fff;
}
.claim-actions button:disabled {
  opacity: 0.6;
  cursor: wait;
}
.handover-link {
  margin-right: auto;
  color: #0a468c;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}
.action-error {
  color: #a44337;
  font-size: 12px;
}
.reassignment-form { display:grid; gap:10px; margin:14px 0; padding:14px; border:1px solid #dbe4f0; border-radius:7px; background:#fff; }
.reassignment-form label { display:grid; gap:6px; color:#1a3555; font-size:12px; font-weight:700; }
.reassignment-form select,.reassignment-form textarea { width:100%; padding:9px; border:1px solid #dbe4f0; border-radius:5px; font:400 13px 'DM Sans',sans-serif; }
.reassignment-form button { justify-self:end; padding:9px 12px; border:0; border-radius:5px; background:#0a468c; color:#fff; font-weight:700; cursor:pointer; }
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
