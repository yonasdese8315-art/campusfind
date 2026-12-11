<script setup>
import { computed } from 'vue'

const props = defineProps({
  status: {
    type: String,
    default: 'PENDING',
  },
})

const normalized = computed(() => String(props.status || 'PENDING').toLowerCase())
const statusText = computed(() => normalized.value.charAt(0).toUpperCase() + normalized.value.slice(1))
</script>

<template>
  <span class="claim-status" :class="`claim-status--${normalized}`">
    {{ statusText }}
  </span>
</template>

<style scoped>
.claim-status {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  background: #f1f2ed;
  color: #59655e;
  font-size: 11px;
  font-weight: 700;
}
.claim-status--pending { background: #fff5d9; color: #85630a; }
.claim-status--approved,
.claim-status--returned,
.claim-status--active { background: #e7f3e9; color: #315f4d; }
.claim-status--rejected,
.claim-status--suspended { background: #fbe9e6; color: #a44337; }
</style>
