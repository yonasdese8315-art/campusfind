<script setup>
import { onBeforeUnmount, onMounted, watch } from 'vue'

const props = defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: 'Are you sure?' },
  message: {
    type: String,
    default: 'Please confirm that you want to continue.',
  },
  confirmText: { type: String, default: 'Confirm' },
  cancelText: { type: String, default: 'Cancel' },
  destructive: { type: Boolean, default: false },
  busy: { type: Boolean, default: false },
})

const emit = defineEmits(['confirm', 'cancel'])

function onKeydown(event) {
  if (event.key === 'Escape' && props.open) emit('cancel')
}

function onBackdrop(event) {
  if (event.target === event.currentTarget) emit('cancel')
}

watch(
    () => props.open,
    (isOpen) => document.body.classList.toggle('dialog-open', isOpen),
    { immediate: true },
)

onMounted(() => window.addEventListener('keydown', onKeydown))

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  document.body.classList.remove('dialog-open')
})
</script>

<template>
  <Teleport to="body">
    <div v-if="open" class="dialog-backdrop" @click="onBackdrop">
      <section
          class="confirm-dialog"
          role="alertdialog"
          aria-modal="true"
          aria-labelledby="confirm-title"
          aria-describedby="confirm-message"
      >
        <div
            class="confirm-dialog__icon"
            :class="{ 'confirm-dialog__icon--danger': destructive }"
            aria-hidden="true"
        >
          {{ destructive ? '!' : '?' }}
        </div>

        <h2 id="confirm-title">{{ title }}</h2>
        <p id="confirm-message">{{ message }}</p>

        <div class="confirm-dialog__actions">
          <button
              class="dialog-button dialog-button--cancel"
              type="button"
              :disabled="busy"
              @click="emit('cancel')"
          >
            {{ cancelText }}
          </button>

          <button
              class="dialog-button"
              :class="{ 'dialog-button--danger': destructive }"
              type="button"
              :disabled="busy"
              @click="emit('confirm')"
          >
            {{ confirmText }}
          </button>
        </div>
      </section>
    </div>
  </Teleport>
</template>

<style>
body.dialog-open {
  overflow: hidden;
}
</style>

<style scoped>
.dialog-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: grid;
  place-items: center;
  padding: 20px;
  background: #15221dcc;
}

.confirm-dialog {
  width: min(100%, 420px);
  padding: 26px;
  border: 1px solid #e7e7df;
  border-radius: 9px;
  background: #faf9f6;
  box-shadow: 0 18px 60px #0003;
}

.confirm-dialog__icon {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border-radius: 50%;
  background: #e9ecdf;
  color: #315f4d;
  font-size: 20px;
  font-weight: 700;
}

.confirm-dialog__icon--danger {
  background: #fbe9e6;
  color: #a44337;
}

.confirm-dialog h2 {
  margin: 18px 0 8px;
  color: #20332d;
  font: 700 20px Manrope, sans-serif;
}

.confirm-dialog p {
  margin: 0;
  color: #69766f;
  font-size: 13px;
  line-height: 1.6;
}

.confirm-dialog__actions {
  display: flex;
  justify-content: flex-end;
  gap: 9px;
  margin-top: 24px;
}

.dialog-button {
  padding: 10px 14px;
  border: 0;
  border-radius: 5px;
  background: #315f4d;
  color: #fff;
  font-weight: 700;
  cursor: pointer;
}

.dialog-button--cancel {
  border: 1px solid #e0e2d9;
  background: #fff;
  color: #415047;
}

.dialog-button--danger {
  background: #a44337;
}

.dialog-button:focus-visible {
  outline: 3px solid #315f4d55;
  outline-offset: 2px;
}
</style>
