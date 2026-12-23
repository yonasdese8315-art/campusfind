<script setup>
import { computed } from 'vue'
import ItemImage from './ItemImage.vue'

const props = defineProps({
  item: { type: Object, required: true },
  allowClaim: { type: Boolean, default: true },
  allowMessageFinder: { type: Boolean, default: false },
  messagePending: { type: String, default: '' },
})

defineEmits(['view', 'claim', 'message-finder'])

const itemTitle = computed(() => props.item.itemName || props.item.name || 'Untitled item')
const reportType = computed(() => String(props.item.reportType || props.item.type || 'FOUND').toUpperCase())
const itemStatus = computed(() => String(props.item.status || reportType.value).toUpperCase())
const categoryLabel = computed(
  () => props.item.categoryName || props.item.category?.categoryName || props.item.category?.name || 'Other',
)
const locationLabel = computed(() => {
  if (props.item.locationName) return props.item.locationName
  const loc = props.item.location
  if (typeof loc === 'string') return loc
  if (loc?.buildingName) {
    return loc.roomNumber ? `${loc.buildingName} — ${loc.roomNumber}` : loc.buildingName
  }
  return props.item.buildingName || ''
})
// Public listing cards never load report photos. Privileged screens use an
// authenticated blob URL under the separate privateImageUrl property.
const imageSrc = computed(() => props.item.privateImageUrl || '')
const canClaim = computed(
  () => reportType.value === 'FOUND'
    && !props.item.reportedByViewer
    && props.item.reviewStatus === 'APPROVED'
    && props.item.custodyStatus === 'RECEIVED_IN_OFFICE'
    && itemStatus.value === 'IN_OFFICE',
)
const canMessageFinder = computed(
  () => props.allowMessageFinder
    && reportType.value === 'FOUND'
    && Boolean(props.item.publicId)
    && String(props.item.reviewStatus || '').toUpperCase() !== 'REJECTED'
    && !['RETURNED', 'CLOSED'].includes(itemStatus.value),
)

function displayDate(value) {
  if (!value) return ''
  const date = new Date(value)
  return Number.isNaN(date.getTime())
    ? String(value)
    : new Intl.DateTimeFormat(undefined, { month: 'short', day: 'numeric', year: 'numeric' }).format(date)
}
</script>

<template>
  <article class="item-card">
    <button
      class="item-card__photo"
      type="button"
      :aria-label="`View ${itemTitle} details`"
      @click="$emit('view', item)"
    >
      <ItemImage :src="imageSrc" :alt="itemTitle" />
      <span
        class="item-card__type"
        :class="`item-card__type--${reportType.toLowerCase()}`"
      >
        {{ reportType }}
      </span>
      <span
        v-if="itemStatus !== reportType"
        class="item-card__status"
        :class="`item-card__status--${itemStatus.toLowerCase()}`"
      >
        {{ itemStatus }}
      </span>
    </button>

    <div class="item-card__body">
      <div class="item-card__meta">
        <span>{{ categoryLabel }}</span>
        <span v-if="item.incidentDate || item.date || item.createdAt">
          {{ displayDate(item.incidentDate || item.date || item.createdAt) }}
        </span>
      </div>

      <h2>{{ itemTitle }}</h2>
      <p class="item-card__description">
        {{ item.description || 'No description provided.' }}
      </p>

      <p v-if="locationLabel" class="item-card__location">
        <span aria-hidden="true">⌖</span> {{ locationLabel }}
      </p>

      <div class="item-card__actions">
        <button
          class="item-card__view"
          type="button"
          @click="$emit('view', item)"
        >
          View details <span aria-hidden="true">↗</span>
        </button>

        <button
          v-if="allowClaim && canClaim"
          class="item-card__claim"
          type="button"
          @click="$emit('claim', item)"
        >
          Claim
        </button>
        <button
          v-if="canMessageFinder"
          class="item-card__message-finder"
          type="button"
          :disabled="messagePending === item.publicId"
          @click="$emit('message-finder', item)"
        >
          {{ messagePending === item.publicId ? 'Opening…' : 'Message finder' }}
        </button>
      </div>
    </div>
  </article>
</template>

<style scoped>
.item-card {
  overflow: hidden;
  border: 1px solid #e9e9e2;
  border-radius: 7px;
  background: #fff;
  transition: transform 0.18s, box-shadow 0.18s;
}

.item-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 10px 25px #263c2912;
}

.item-card__photo {
  position: relative;
  display: block;
  width: 100%;
  height: 180px;
  padding: 0;
  border: 0;
  background: #eef3fa;
  cursor: pointer;
}

.item-card__type,
.item-card__status {
  position: absolute;
  top: 11px;
  padding: 5px 9px;
  border-radius: 30px;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.4px;
}

.item-card__type {
  left: 11px;
  background: #e8f1fb;
  color: #0a468c;
}

.item-card__type--lost {
  background: #fff1d5;
  color: #85630a;
}

.item-card__status {
  right: 11px;
  background: #0f2744;
  color: #fff;
}

.item-card__status--returned {
  background: #0a468c;
}

.item-card__status--claimed {
  background: #5a6e85;
}

.item-card__body {
  padding: 15px;
}

.item-card__meta {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  color: #839064;
  font-size: 10px;
}

.item-card h2 {
  margin: 8px 0 5px;
  color: #253a30;
  font: 700 16px Manrope, sans-serif;
}

.item-card__description {
  display: -webkit-box;
  overflow: hidden;
  min-height: 34px;
  margin: 0;
  color: #5a6e85;
  font-size: 12px;
  line-height: 1.5;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.item-card__location {
  margin: 10px 0;
  color: #6e7d70;
  font-size: 11px;
}

.item-card__actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
  padding-top: 11px;
  border-top: 1px solid #f0f0eb;
}

.item-card__actions button {
  border: 0;
  background: transparent;
  color: #0a468c;
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
}

.item-card__claim {
  padding: 7px 10px !important;
  border-radius: 4px !important;
  background: #0a468c !important;
  color: white !important;
}
.item-card__message-finder { padding:7px 10px !important; border:1px solid #dbe4f0 !important; border-radius:4px !important; }
.item-card__message-finder:disabled { opacity:.6; cursor:wait; }
</style>
