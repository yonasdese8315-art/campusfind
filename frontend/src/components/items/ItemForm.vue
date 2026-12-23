<script setup>
import { reactive, ref, watch } from 'vue'

const props = defineProps({
  item: { type: Object, default: null },
  categories: { type: Array, default: () => [] },
  locations: { type: Array, default: () => [] },
  reportType: { type: String, default: 'LOST' },
  submitting: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const emit = defineEmits(['submit', 'cancel', 'update:reportType'])
const formElement = ref(null)
const imageFile = ref(null)

const form = reactive({
  reportType: String(props.item?.reportType || props.reportType || 'LOST').toUpperCase(),
  itemName: props.item?.itemName || props.item?.name || '',
  description: props.item?.description || '',
  verificationDetails: props.item?.verificationDetails || '',
  categoryId: props.item?.categoryId || props.item?.category?.categoryId || props.item?.category?.id || '',
  locationId: props.item?.locationId || props.item?.location?.locationId || props.item?.location?.id || '',
  incidentDate: props.item?.incidentDate || props.item?.date || new Date().toISOString().slice(0, 10),
})

watch(
  () => props.reportType,
  (val) => {
    if (!props.item && val) {
      form.reportType = String(val).toUpperCase()
    }
  },
)

function setType(type) {
  form.reportType = type
  emit('update:reportType', type)
}

function chooseImage(event) {
  imageFile.value = event.target.files?.[0] || null
}

function submit() {
  if (!formElement.value?.reportValidity() || props.submitting) return

  emit('submit', {
    itemName: form.itemName,
    description: form.description,
    verificationDetails: form.verificationDetails,
    categoryId: form.categoryId,
    locationId: form.locationId || null,
    reportType: form.reportType,
    incidentDate: form.incidentDate,
    image: imageFile.value,
  })
}
</script>

<template>
  <form ref="formElement" class="item-form" @submit.prevent="submit">
    <header class="item-form__header">
      <p class="eyebrow">{{ item ? 'UPDATE REPORT' : 'CAMPUS COMMUNITY BOARD' }}</p>
      <h2>{{ item ? 'Edit item report' : `Report a ${form.reportType.toLowerCase()} item` }}</h2>
      <p>
        Share clear details, category, and campus location so the item can be matched and returned.
      </p>
    </header>

    <div v-if="!item" class="type-switch" role="group" aria-label="Report type">
      <button
        type="button"
        :class="{ 'type-switch__active': form.reportType === 'LOST' }"
        @click="setType('LOST')"
      >
        I lost an item
      </button>
      <button
        type="button"
        :class="{ 'type-switch__active': form.reportType === 'FOUND' }"
        @click="setType('FOUND')"
      >
        I found an item
      </button>
    </div>

    <div class="item-form__grid">
      <label class="item-form__field item-form__field--wide">
        Item name <span>*</span>
        <input
          v-model.trim="form.itemName"
          required
          minlength="2"
          maxlength="120"
          placeholder="e.g. Black Dell laptop charger, Blue student ID"
        />
      </label>

      <label class="item-form__field">
        Category <span>*</span>
        <select v-model="form.categoryId" required>
          <option value="" disabled>Select a category</option>
          <option
            v-for="category in categories"
            :key="category.categoryId ?? category.id"
            :value="category.categoryId ?? category.id"
          >
            {{ category.categoryName || category.name }}
          </option>
        </select>
      </label>

      <label class="item-form__field">
        Campus location <span class="optional">(optional)</span>
        <select v-model="form.locationId">
          <option value="">Select campus location (if known)</option>
          <option
            v-for="loc in locations"
            :key="loc.locationId ?? loc.id"
            :value="loc.locationId ?? loc.id"
          >
            {{ loc.buildingName }}{{ loc.roomNumber ? ` — ${loc.roomNumber}` : '' }}
          </option>
        </select>
      </label>

      <label class="item-form__field">
        {{ form.reportType === 'LOST' ? 'Incident date (lost)' : 'Incident date (found)' }}
        <span>*</span>
        <input v-model="form.incidentDate" type="date" required />
      </label>

      <label class="item-form__field item-form__field--wide">
        Public description <span>*</span>
        <textarea
          v-model.trim="form.description"
          required
          minlength="10"
          maxlength="1000"
          rows="4"
          placeholder="Give general details that help people recognize the report. Keep unique proof private below."
        />
      </label>

      <label class="item-form__field item-form__field--wide">
        Private verification details <span class="optional">(optional)</span>
        <textarea
          v-model.trim="form.verificationDetails"
          maxlength="1000"
          rows="3"
          placeholder="Unique marks, contents, serial number, exact place found, or another detail only the owner can confirm."
        />
        <small>Only you, officers, and admins can see this. An officer can compare it with a claimant’s answer and evidence.</small>
      </label>

      <label class="item-form__field item-form__field--wide">
        Photo <span class="optional">(optional)</span>
        <input
          type="file"
          accept="image/png,image/jpeg,image/webp"
          @change="chooseImage"
        />
        <small>Your photo is private to you, officers, and admins. Avoid uploading passwords or unnecessary personal data.</small>
      </label>
    </div>

    <p v-if="error" class="item-form__error" role="alert">{{ error }}</p>

    <footer class="item-form__actions">
      <button
        type="button"
        class="item-form__cancel"
        :disabled="submitting"
        @click="emit('cancel')"
      >
        Cancel
      </button>
      <button type="submit" :disabled="submitting">
        {{ submitting ? 'Saving…' : item ? 'Save changes' : 'Submit report' }}
      </button>
    </footer>
  </form>
</template>

<style scoped>
.item-form {
  max-width: 760px;
  padding: 28px;
  border: 1px solid #dbe4f0;
  border-radius: 8px;
  background: white;
}

.item-form__header {
  margin-bottom: 20px;
}

.eyebrow {
  margin: 0 0 8px;
  color: #1672c6;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}

.item-form h2 {
  margin: 0;
  color: #0f2744;
  font: 700 25px Manrope, sans-serif;
}

.item-form__header > p:last-child {
  margin: 8px 0 0;
  color: #5a6e85;
  font-size: 13px;
}

.type-switch {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-bottom: 20px;
  padding: 5px;
  border: 1px solid #dbe4f0;
  border-radius: 6px;
  background: #f1f5fb;
}

.type-switch button {
  padding: 10px 12px;
  border: 0;
  border-radius: 4px;
  background: transparent;
  color: #5a6e85;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
}

.type-switch button.type-switch__active {
  background: #0a468c;
  color: #fff;
}

.item-form__grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.item-form__field {
  display: grid;
  gap: 7px;
  color: #1a3555;
  font-size: 12px;
  font-weight: 700;
}

.item-form__field > span {
  color: #a44337;
}

.item-form__field .optional {
  color: #64788e;
  font-weight: 400;
}

.item-form__field--wide {
  grid-column: 1 / -1;
}

.item-form input,
.item-form select,
.item-form textarea {
  width: 100%;
  padding: 11px;
  border: 1px solid #dbe4f0;
  border-radius: 5px;
  background: #fff;
  font: 400 13px 'DM Sans', sans-serif;
}

.item-form small {
  color: #64788e;
  font-weight: 400;
  font-size: 11px;
}

.item-form__error {
  margin: 14px 0 0;
  color: #a44337;
  font-size: 12px;
}

.item-form__actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}

.item-form__actions button {
  padding: 11px 16px;
  border: 0;
  border-radius: 5px;
  background: #0a468c;
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
}

.item-form__actions .item-form__cancel {
  background: #eef3fa;
  color: #173b63;
}

@media (max-width: 650px) {
  .item-form__grid {
    grid-template-columns: 1fr;
  }
}
</style>
