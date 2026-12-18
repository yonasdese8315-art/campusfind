<script setup>
import { ref, watch } from 'vue'
import BduIcon from './BduIcon.vue'

const props = defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: 'Search items…' },
  label: { type: String, default: 'Search items' },
})

const emit = defineEmits(['update:modelValue', 'search', 'clear'])
const query = ref(props.modelValue)

watch(
    () => props.modelValue,
    (value) => {
      query.value = value
    },
)

function submitSearch() {
  const value = query.value.trim()
  emit('update:modelValue', value)
  emit('search', value)
}

function clearSearch() {
  query.value = ''
  emit('update:modelValue', '')
  emit('clear')
  emit('search', '')
}
</script>

<template>
  <form class="search-bar" role="search" @submit.prevent="submitSearch">
    <span class="search-bar__icon" aria-hidden="true"><BduIcon name="search" :size="15" /></span>

    <input
        v-model="query"
        type="search"
        :placeholder="placeholder"
        :aria-label="label"
    />

    <button
        v-if="query"
        class="search-bar__clear"
        type="button"
        aria-label="Clear search"
        @click="clearSearch"
    >
      ×
    </button>

    <button class="search-bar__submit" type="submit">Search</button>
  </form>
</template>

<style scoped>
.search-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 48px;
  padding: 5px 6px 5px 14px;
  border: 1px solid #e4e6dd;
  border-radius: 6px;
  background: #fff;
}

.search-bar:focus-within {
  border-color: #91a374;
  box-shadow: 0 0 0 3px #315f4d18;
}

.search-bar__icon {
  color: #819064;
  font-size: 22px;
  line-height: 1;
}

.search-bar input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: #20332d;
  font: inherit;
  font-size: 13px;
}

.search-bar input::placeholder {
  color: #9aa39b;
}

.search-bar__clear {
  border: 0;
  background: transparent;
  color: #78837b;
  font-size: 20px;
  cursor: pointer;
}

.search-bar__submit {
  padding: 10px 15px;
  border: 0;
  border-radius: 4px;
  background: #315f4d;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.search-bar__submit:hover {
  background: #264b3b;
}

.search-bar button:focus-visible {
  outline: 2px solid #315f4d;
  outline-offset: 2px;
}
</style>
