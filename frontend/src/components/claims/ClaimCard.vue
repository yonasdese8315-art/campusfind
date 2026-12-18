<script setup>
import { computed } from 'vue'
import ClaimStatus from './ClaimStatus.vue'

const props = defineProps({
  claim: {
    type: Object,
    required: true,
  },
  showCancel: { type: Boolean, default: false },
})

defineEmits(['view', 'cancel'])

const itemTitle = computed(
  () => props.claim.itemName || props.claim.report?.itemName || props.claim.item?.itemName || props.claim.item?.name || `Report #${props.claim.reportId || '—'}`,
)
const claimantDisplay = computed(
  () => props.claim.claimantName || props.claim.claimant?.fullName || props.claim.user?.fullName || props.claim.user?.name || 'Claimant',
)
const claimStatus = computed(() => props.claim.claimStatus || props.claim.status || 'PENDING')
</script>

<template>
  <article class="claim-card">
    <div class="claim-card__details">
      <p class="claim-card__eyebrow">Claim #{{ claim.claimId ?? claim.id ?? '—' }}</p>
      <h2>{{ itemTitle }}</h2>
      <p>
        Submitted by {{ claimantDisplay }}
        <span v-if="claim.createdAt"> · {{ new Date(claim.createdAt).toLocaleDateString() }}</span>
      </p>
    </div>

    <ClaimStatus :status="claimStatus" />

    <div class="claim-card__actions">
      <button type="button" @click="$emit('view', claim)">
        View claim <span aria-hidden="true">→</span>
      </button>
      <button
        v-if="showCancel && claimStatus === 'PENDING'"
        class="claim-card__cancel"
        type="button"
        @click="$emit('cancel', claim)"
      >
        Cancel claim
      </button>
    </div>
  </article>
</template>

<style scoped>
.claim-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px;
  border: 1px solid #e7e7df;
  border-radius: 8px;
  background: #fff;
}
.claim-card__details { flex: 1; }
.claim-card__eyebrow {
  margin: 0 0 5px;
  color: #819064;
  font: 10px 'DM Mono', monospace;
  text-transform: uppercase;
}
.claim-card h2 { margin: 0 0 5px; font-size: 16px; color: #20332d; }
.claim-card p { margin: 0; color: #77817b; font-size: 12px; }
.claim-card button {
  padding: 9px 12px;
  border: 1px solid #e7e7df;
  border-radius: 5px;
  background: #faf9f6;
  color: #315f4d;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.claim-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.claim-card .claim-card__cancel {
  border-color: #ead9d5;
  background: #fff8f6;
  color: #9a493d;
}
@media (max-width: 560px) {
  .claim-card { align-items: flex-start; flex-direction: column; }
}
</style>
