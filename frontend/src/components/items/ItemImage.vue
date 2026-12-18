<script setup>
import { ref, watch } from 'vue'
import BduIcon from '../common/BduIcon.vue'

const props = defineProps({
  src: { type: String, default: '' },
  alt: { type: String, default: 'Item photo' },
})

const failed = ref(false)

watch(
    () => props.src,
    () => {
      failed.value = false
    },
)
</script>

<template>
  <div class="item-image">
    <img
        v-if="src && !failed"
        :src="src"
        :alt="alt"
        loading="lazy"
        @error="failed = true"
    />

    <div
        v-else
        class="item-image__empty"
        role="img"
        :aria-label="`${alt}; no photo available`"
    >
      <BduIcon name="camera" :size="28" />
      <small>No photo</small>
    </div>
  </div>
</template>

<style scoped>
.item-image {
  width: 100%;
  height: 100%;
  min-height: 130px;
  overflow: hidden;
  background: #eef0e8;
}

.item-image img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.item-image__empty {
  display: flex;
  width: 100%;
  height: 100%;
  min-height: 130px;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  gap: 6px;
  color: #82916e;
}

.item-image__empty span {
  font-size: 30px;
}

.item-image__empty small {
  font-size: 10px;
}
</style>