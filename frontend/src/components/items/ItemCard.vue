<script setup>
import { computed } from 'vue'
import ItemImage from './ItemImage.vue'
import BduIcon from '../common/BduIcon.vue'

const props = defineProps({
  item: { type: Object, required: true },
})

defineEmits(['view', 'claim'])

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
const imageSrc = computed(
  () =>
    props.item.imageUrl ||
    props.item.imagePath ||
    props.item.images?.[0]?.imagePath ||
    props.item.images?.[0]?.imageUrl ||
    props.item.image ||
    props.item.photoUrl ||
    '',
)
const canClaim = computed(
  () => reportType.value === 'FOUND'
    && !props.item.ownReport
    && !['CLAIMED', 'RETURNED', 'CLOSED'].includes(itemStatus.value),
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
        <BduIcon name="pin" :size="13" /> {{ locationLabel }}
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
          v-if="canClaim"
          class="item-card__claim"
          type="button"
          @click="$emit('claim', item)"
        >
          Claim
        </button>
      </div>
    </div>
  </article>
</template>

<style scoped>
.item-card {
  position: relative;
  display: flex;
  min-width: 0;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
  isolation: isolate;
  color: var(--ink);
  transition: transform .24s ease, box-shadow .24s ease, border-color .24s ease;
}

.item-card::before {
  position: absolute;
  z-index: 2;
  inset: 0 0 auto;
  height: 3px;
  content: '';
  background: linear-gradient(90deg, var(--bdu-blue), var(--bdu-gold));
  transform: scaleX(0);
  transform-origin: left;
  transition: transform .24s ease;
}

.item-card:hover {
  transform: translateY(-5px);
  border-color: color-mix(in srgb, var(--bdu-blue) 45%, var(--line));
  box-shadow: var(--shadow-md);
}

.item-card:hover::before {
  transform: scaleX(1);
}

.item-card__photo {
  position: relative;
  display: block;
  width: 100%;
  height: clamp(165px, 18vw, 215px);
  flex: 0 0 auto;
  padding: 0;
  border: 0;
  background: linear-gradient(135deg, #e7f0f8 0%, #f7f3e7 100%);
  cursor: pointer;
  overflow: hidden;
}

.item-card__photo :deep(.item-image) {
  background: linear-gradient(135deg, #e7f0f8 0%, #f7f3e7 100%);
}

.item-card__photo :deep(img) {
  transition: transform .45s cubic-bezier(.2,.7,.2,1);
}

.item-card__photo:hover :deep(img) {
  transform: scale(1.045);
}

.item-card__photo :deep(.item-image__empty) {
  background: linear-gradient(135deg, #e7f0f8 0%, #f7f3e7 100%);
  color: var(--bdu-blue);
}

.item-card__type,
.item-card__status {
  position: absolute;
  z-index: 1;
  top: 12px;
  padding: 6px 10px;
  border: 1px solid rgba(255,255,255,.72);
  border-radius: 999px;
  backdrop-filter: blur(10px);
  box-shadow: 0 4px 14px rgba(7,31,58,.14);
  font: 800 9px 'DM Mono',monospace;
  letter-spacing: .09em;
  text-transform: uppercase;
}

.item-card__type {
  left: 12px;
  background: rgba(232,242,249,.95);
  color: var(--bdu-blue);
}

.item-card__type--lost {
  background: rgba(255,244,215,.96);
  color: #765400;
}

.item-card__status {
  right: 12px;
  background: rgba(9,39,72,.93);
  color: #fff;
}

.item-card__status--returned {
  background: rgba(38,112,77,.95);
}

.item-card__status--claimed {
  background: rgba(76,93,108,.95);
}

.item-card__status--closed {
  background: rgba(79,83,91,.95);
}

.item-card__body {
  display: flex;
  min-height: 220px;
  flex: 1;
  flex-direction: column;
  padding: 18px;
}

.item-card__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
  color: var(--muted);
  font-size: 10px;
  font-weight: 700;
}

.item-card__meta span:first-child {
  overflow: hidden;
  max-width: 65%;
  color: var(--bdu-blue);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-card h2 {
  margin: 0 0 7px;
  color: var(--ink);
  font: 800 16px Manrope,sans-serif;
  line-height: 1.3;
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.item-card__description {
  display: -webkit-box;
  overflow: hidden;
  min-height: 34px;
  margin: 0 0 11px;
  color: var(--muted);
  font-size: 11px;
  line-height: 1.65;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.item-card__location {
  display: flex;
  align-items: center;
  gap: 4px;
  max-width: 100%;
  width: fit-content;
  margin: 0 0 12px;
  padding: 6px 9px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: var(--surface-soft);
  color: var(--muted);
  font-size: 10px;
  line-height: 1.4;
  text-overflow: ellipsis;
}

.item-card__location span {
  color: var(--bdu-blue);
  font-size: 13px;
  font-weight: 800;
}

.item-card__actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid var(--line);
}

.item-card__actions button {
  border: 0;
  background: transparent;
  color: var(--bdu-blue);
  font-size: 10px;
  font-weight: 800;
  cursor: pointer;
  transition: color .18s, transform .18s, background .18s;
  padding: 7px 9px;
  border-radius: 6px;
}

.item-card__view:hover {
  transform: translateX(2px);
  background: var(--surface-soft);
}

.item-card__claim {
  padding: 9px 15px !important;
  border-radius: 7px !important;
  background: var(--bdu-blue) !important;
  color: white !important;
  box-shadow: 0 4px 12px rgba(0,61,122,.2);
}

.item-card__claim:hover {
  transform: translateY(-2px);
  background: #075398 !important;
  box-shadow: 0 7px 16px rgba(0,61,122,.28);
}

 .item-card button:focus-visible {
  outline: 3px solid var(--bdu-gold);
  outline-offset: 2px;
}

@media (max-width: 600px) {
  .item-card__photo { height: 190px; }
  .item-card__body { min-height: 210px; padding: 15px; }
}

@media (prefers-reduced-motion: reduce) {
  .item-card,.item-card::before,.item-card__photo :deep(img),.item-card__actions button { transition: none; }
}
</style>
