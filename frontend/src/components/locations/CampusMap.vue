<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png'
import markerIcon from 'leaflet/dist/images/marker-icon.png'
import markerShadow from 'leaflet/dist/images/marker-shadow.png'

const props = defineProps({
  modelValue: { type: Object, default: null },
  locations: { type: Array, default: () => [] },
  editable: { type: Boolean, default: false },
})
const emit = defineEmits(['update:modelValue', 'select-location'])
const mapElement = ref(null)
const tileFailure = ref(false)

// This OSM-derived campus-area point is only the initial viewport. It is never
// copied into a Location record; an administrator must choose and verify a point.
const INITIAL_VIEW = [11.597268, 37.395785]
const TILE_URL = import.meta.env.VITE_OSM_TILE_URL || 'https://tile.openstreetmap.org/{z}/{x}/{y}.png'

let map
let tileLayer
let locationLayer
let selectedMarker
let pinIcon
let resizeObserver
const markerIconOptions = {
  iconRetinaUrl: markerIcon2x,
  iconUrl: markerIcon,
  shadowUrl: markerShadow,
  iconSize: [25, 41],
  iconAnchor: [12, 41],
}

function coordinateFromModel() {
  if (props.modelValue?.latitude === null || props.modelValue?.latitude === undefined
      || props.modelValue?.longitude === null || props.modelValue?.longitude === undefined
      || props.modelValue?.latitude === '' || props.modelValue?.longitude === '') return null
  const latitude = Number(props.modelValue?.latitude)
  const longitude = Number(props.modelValue?.longitude)
  if (!Number.isFinite(latitude) || !Number.isFinite(longitude)) return null
  return [latitude, longitude]
}

function addPopupText(marker, location) {
  const popup = document.createElement('div')
  const title = document.createElement('strong')
  title.textContent = location.buildingName || 'Campus location'
  popup.append(title)
  if (location.roomNumber) {
    const detail = document.createElement('div')
    detail.textContent = location.roomNumber
    popup.append(detail)
  }
  marker.bindPopup(popup)
}

function renderLocations() {
  if (!map || !locationLayer) return
  locationLayer.clearLayers()
  const visibleLocations = props.locations.filter((location) =>
    location.active && location.coordinatesVerified
      && Number.isFinite(Number(location.latitude)) && Number.isFinite(Number(location.longitude)),
  )
  visibleLocations.forEach((location) => {
    const marker = L.marker([Number(location.latitude), Number(location.longitude)], { icon: pinIcon })
    addPopupText(marker, location)
    marker.on('click', () => emit('select-location', location))
    marker.addTo(locationLayer)
  })
}

function renderSelectedPoint() {
  if (!map) return
  const point = coordinateFromModel()
  if (!point) {
    if (selectedMarker) selectedMarker.remove()
    selectedMarker = null
    return
  }
  if (!selectedMarker) selectedMarker = L.marker(point, { icon: pinIcon }).addTo(map)
  else selectedMarker.setLatLng(point)
  selectedMarker.bindPopup('Selected coordinate — verify it against a trusted source before saving.')
}

function onMapClick(event) {
  if (!props.editable) return
  emit('update:modelValue', {
    latitude: Number(event.latlng.lat.toFixed(6)),
    longitude: Number(event.latlng.lng.toFixed(6)),
  })
}

onMounted(async () => {
  await nextTick()
  if (!mapElement.value) return
  map = L.map(mapElement.value, { scrollWheelZoom: false })
  map.setView(coordinateFromModel() || INITIAL_VIEW, coordinateFromModel() ? 18 : 16)
  tileLayer = L.tileLayer(TILE_URL, {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap contributors</a>',
  }).addTo(map)
  tileLayer.on('tileerror', () => { tileFailure.value = true })
  locationLayer = L.layerGroup().addTo(map)
  pinIcon = L.icon(markerIconOptions)
  renderLocations()
  renderSelectedPoint()
  map.on('click', onMapClick)
  if (typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(() => map?.invalidateSize())
    resizeObserver.observe(mapElement.value)
  }
})

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  map?.off('click', onMapClick)
  map?.remove()
  map = null
})

watch(() => props.locations, renderLocations, { deep: true })
watch(() => [props.modelValue?.latitude, props.modelValue?.longitude], renderSelectedPoint)
</script>

<template>
  <div class="campus-map-wrap">
    <div ref="mapElement" class="campus-map" role="application" aria-label="OpenStreetMap campus location map" />
    <p v-if="tileFailure" class="campus-map-error" role="status">Map tiles could not load. Use the text location list, or enter coordinates manually.</p>
    <p class="campus-map-note">
      <template v-if="editable">Click the map to place an unverified point. Confirm coordinates and record the source before activating it.</template>
      <template v-else>Only active locations with verified coordinates appear here. Use the location list below for all other campus areas.</template>
    </p>
    <a class="campus-map-issue" href="https://www.openstreetmap.org/fixthemap" target="_blank" rel="noreferrer">Report a map issue</a>
  </div>
</template>

<style scoped>
.campus-map-wrap { display: grid; gap: 8px; }
.campus-map { min-height: 300px; width: 100%; border: 1px solid #dbe4f0; border-radius: 6px; z-index: 0; }
.campus-map-note { color: #69756d; font: 12px/1.5 'DM Sans', sans-serif; }
.campus-map-error { color: #a44337; font: 12px/1.5 'DM Sans', sans-serif; }
.campus-map-issue { width: fit-content; color: #0a468c; font-size: 11px; }
@media (max-width: 640px) { .campus-map { min-height: 250px; } }
</style>
