<script setup>
import ItemCard from './ItemCard.vue'
import LoadingSpinner from '../common/LoadingSpinner.vue'

defineProps({
  items: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  allowClaim: { type: Boolean, default: true },
  allowMessageFinder: { type: Boolean, default: false },
  messagePending: { type: String, default: '' },
  emptyTitle: { type: String, default: 'No items found' },
  emptyMessage: {
    type: String,
    default: 'Try another search or check back later.',
  },
})

defineEmits(['view', 'claim', 'message-finder'])
</script>

<template>
  <div class="item-list" aria-live="polite">
    <LoadingSpinner v-if="loading" label="Loading items…" />

    <div
      v-else-if="error"
      class="item-list__state item-list__state--error"
      role="alert"
    >
      <h2>Items couldn’t be loaded</h2>
      <p>{{ error }}</p>
    </div>

    <div v-else-if="items.length === 0" class="item-list__state">
      <span aria-hidden="true">⌕</span>
      <h2>{{ emptyTitle }}</h2>
      <p>{{ emptyMessage }}</p>
    </div>

    <div v-else class="item-list__grid">
      <ItemCard
        v-for="item in items"
        :key="item.publicId ?? item.reportId ?? item.id"
        :item="item"
        :allow-claim="allowClaim"
        :allow-message-finder="allowMessageFinder"
        :message-pending="messagePending"
        @view="$emit('view', $event)"
        @claim="$emit('claim', $event)"
        @message-finder="$emit('message-finder', $event)"
      />
    </div>
  </div>
</template>

<style scoped>
.item-list__grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.item-list__state {
  display: grid;
  justify-items: center;
  gap: 8px;
  padding: 50px 20px;
  border: 1px dashed #dbe4f0;
  border-radius: 7px;
  background: #f1f5fb;
  color: #5a6e85;
  text-align: center;
}

.item-list__state > span {
  color: #1672c6;
  font-size: 30px;
}

.item-list__state h2 {
  margin: 0;
  color: #33473c;
  font-size: 17px;
}

.item-list__state p {
  margin: 0;
  font-size: 12px;
}

.item-list__state--error h2 {
  color: #a44337;
}

@media (max-width: 850px) {
  .item-list__grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .item-list__grid {
    grid-template-columns: 1fr;
  }
}
</style>
