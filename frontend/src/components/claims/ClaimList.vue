<script setup>
import ClaimCard from './ClaimCard.vue'

defineProps({
  claims: {
    type: Array,
    default: () => [],
  },
  loading: {
    type: Boolean,
    default: false,
  },
  error: {
    type: String,
    default: '',
  },
  emptyTitle: {
    type: String,
    default: 'No claims yet',
  },
  emptyMessage: {
    type: String,
    default: 'No claims to show yet.',
  },
})

defineEmits(['view'])
</script>

<template>
  <section class="claim-list" aria-label="Claims">
    <p v-if="loading" role="status">Loading claims…</p>
    <p v-else-if="error" class="claim-list__error" role="alert">{{ error }}</p>
    <div v-else-if="claims.length === 0" class="claim-list__empty">
      <strong>{{ emptyTitle }}</strong>
      <p>{{ emptyMessage }}</p>
    </div>

    <ul v-else>
      <li v-for="claim in claims" :key="claim.publicId ?? claim.claimId ?? claim.id">
        <ClaimCard :claim="claim" @view="$emit('view', $event)" />
      </li>
    </ul>
  </section>
</template>

<style scoped>
.claim-list ul {
  display: grid;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.claim-list > p,
.claim-list__empty {
  padding: 28px;
  border: 1px dashed #dbe4f0;
  border-radius: 8px;
  background: #f1f5fb;
  color: #5a6e85;
  text-align: center;
}
.claim-list__empty strong {
  display: block;
  margin-bottom: 6px;
  color: #33473c;
}
.claim-list__empty p {
  margin: 0;
  font-size: 12px;
}
.claim-list__error {
  color: #a44337;
}
</style>
