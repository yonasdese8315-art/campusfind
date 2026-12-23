<script setup>
import { reactive, watch } from 'vue'

const props = defineProps({
  categories: { type: Array, default: () => [] },
  locations: { type: Array, default: () => [] },
  modelValue: {
    type: Object,
    default: () => ({ search: '', categoryId: '', locationId: '', status: '', sort: 'newest', fromDate: '', toDate: '' }),
  },
})

const emit = defineEmits(['update:modelValue', 'change', 'reset'])

const filters = reactive({
  search: '',
  categoryId: '',
  locationId: '',
  status: '',
  sort: 'newest',
  fromDate: '',
  toDate: '',
  ...props.modelValue,
})

watch(
  () => props.modelValue,
  (value) => {
    Object.assign(filters, {
      search: '',
      categoryId: '',
      locationId: '',
      status: '',
      sort: 'newest',
      fromDate: '',
      toDate: '',
      ...value,
    })
  },
  { deep: true },
)

function updateFilters() {
  const value = { ...filters }
  emit('update:modelValue', value)
  emit('change', value)
}

function resetFilters() {
  Object.assign(filters, {
    search: '',
    categoryId: '',
    locationId: '',
    status: '',
    sort: 'newest',
    fromDate: '',
    toDate: '',
  })
  emit('reset')
  updateFilters()
}
</script>

<template>
  <form class="item-filter" @submit.prevent="updateFilters">
    <label class="item-filter__search">
      <span aria-hidden="true">⌕</span>
      <input
        v-model.trim="filters.search"
        type="search"
        placeholder="Search by item name or description"
        aria-label="Search items"
        @input="updateFilters"
      />
    </label>

    <label class="item-filter__select">
      <span class="sr-only">Category</span>
      <select
        v-model="filters.categoryId"
        aria-label="Filter by category"
        @change="updateFilters"
      >
        <option value="">All categories</option>
        <option
          v-for="category in categories"
          :key="category.categoryId ?? category.id"
          :value="category.categoryId ?? category.id"
        >
          {{ category.categoryName || category.name }}
        </option>
      </select>
    </label>

    <label v-if="locations.length" class="item-filter__select">
      <span class="sr-only">Location</span>
      <select
        v-model="filters.locationId"
        aria-label="Filter by campus location"
        @change="updateFilters"
      >
        <option value="">All locations</option>
        <option
          v-for="loc in locations"
          :key="loc.locationId ?? loc.id"
          :value="loc.locationId ?? loc.id"
        >
          {{ loc.buildingName }}{{ loc.roomNumber ? ` (${loc.roomNumber})` : '' }}
        </option>
      </select>
    </label>

    <label class="item-filter__select">
      <span class="sr-only">Status</span>
      <select
        v-model="filters.status"
        aria-label="Filter by status"
        @change="updateFilters"
      >
        <option value="">All statuses</option>
        <option value="LOST">Lost</option>
        <option value="FOUND">Found</option>
        <option value="IN_OFFICE">In office</option>
      </select>
    </label>

    <label class="item-filter__select">
      <span class="sr-only">Sort by</span>
      <select
        v-model="filters.sort"
        aria-label="Sort items"
        @change="updateFilters"
      >
        <option value="newest">Newest first</option>
        <option value="oldest">Oldest first</option>
      </select>
    </label>

    <label class="item-filter__select">
      <span class="sr-only">From date</span>
      <input v-model="filters.fromDate" type="date" aria-label="Items from date" @change="updateFilters" />
    </label>

    <label class="item-filter__select">
      <span class="sr-only">To date</span>
      <input v-model="filters.toDate" type="date" aria-label="Items through date" @change="updateFilters" />
    </label>

    <button class="item-filter__reset" type="button" @click="resetFilters">
      Reset
    </button>
  </form>
</template>

<style scoped>
.item-filter {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.item-filter__search {
  display: flex;
  flex: 1 1 220px;
  align-items: center;
  gap: 9px;
  height: 44px;
  padding: 0 12px;
  border: 1px solid #e4e6dd;
  border-radius: 5px;
  background: #fff;
  color: #1672c6;
}

.item-filter__search input {
  width: 100%;
  border: 0;
  outline: 0;
  font: inherit;
  font-size: 12px;
}

.item-filter__select select {
  height: 44px;
  min-width: 135px;
  padding: 0 10px;
  border: 1px solid #e4e6dd;
  border-radius: 5px;
  background: #fff;
  color: #526158;
  font: inherit;
  font-size: 12px;
}

.item-filter__reset {
  border: 0;
  background: transparent;
  color: #0a468c;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

@media (max-width: 650px) {
  .item-filter__search {
    flex-basis: 100%;
  }

  .item-filter__select {
    flex: 1 1 45%;
  }

  .item-filter__select select {
    width: 100%;
    min-width: 0;
  }
}
</style>
