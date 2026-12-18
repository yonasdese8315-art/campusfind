
<script setup>
defineProps({
  label: { type: String, default: 'Loading' },
  size: {
    type: String,
    default: 'medium',
    validator: (value) => ['small', 'medium', 'large'].includes(value),
  },
})
</script>

<template>
  <div class="loading-state" role="status" aria-live="polite">
    <span
        class="loading-spinner"
        :class="`loading-spinner--${size}`"
        aria-hidden="true"
    ></span>
    <span class="loading-label">{{ label }}</span>
  </div>
</template>

<style scoped>
.loading-state {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: #718074;
  font-size: 13px;
}

.loading-spinner {
  display: inline-block;
  width: 24px;
  height: 24px;
  border: 3px solid #e1e6da;
  border-top-color: #315f4d;
  border-radius: 50%;
  animation: spin 0.75s linear infinite;
}

.loading-spinner--small {
  width: 16px;
  height: 16px;
  border-width: 2px;
}

.loading-spinner--large {
  width: 36px;
  height: 36px;
  border-width: 4px;
}

.loading-label:empty {
  display: none;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (prefers-reduced-motion: reduce) {
  .loading-spinner {
    animation-duration: 1.8s;
  }
}
</style>