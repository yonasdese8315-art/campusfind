<script setup>
import { computed, reactive, ref } from 'vue'
import { useAuthStore } from '../../stores/auth'

const props = defineProps({
  item: { type: Object, default: null },
  submitting: { type: Boolean, default: false },
  error: { type: String, default: '' },
})

const emit = defineEmits(['submit', 'cancel'])
const auth = useAuthStore()
const proofFile = ref(null)

const form = reactive({
  proofDescription: '',
})

const user = computed(() => auth.user.value)
const needsExtraVerificationNote = computed(() =>
  ['GUEST', 'EXTERNAL'].includes(String(user.value?.userType || '').toUpperCase()),
)

function chooseProofFile(event) {
  proofFile.value = event.target.files?.[0] || null
}

function submitClaim() {
  emit('submit', {
    reportId: props.item?.reportId ?? props.item?.id ?? null,
    proofDescription: form.proofDescription.trim(),
    proofFile: proofFile.value,
  })
}
</script>

<template>
  <form class="claim-form" @submit.prevent="submitClaim">
    <h2>Submit ownership claim</h2>
    <p v-if="item" class="claim-form__item">
      Item: <strong>{{ item.itemName || item.name || 'Found item' }}</strong>
    </p>

    <div v-if="user" class="claim-form__claimant">
      <div>
        <small>Claimant</small>
        <strong>{{ user.fullName || user.name }}</strong>
      </div>
      <div>
        <small>Affiliation</small>
        <strong>{{ user.userType || 'USER' }}</strong>
      </div>
      <div>
        <small>Contact</small>
        <strong>{{ user.email }}{{ user.phone ? ` · ${user.phone}` : '' }}</strong>
      </div>
    </div>

    <p v-if="needsExtraVerificationNote" class="claim-form__policy">
      As a {{ user?.userType }} account, please ensure your contact details are accurate and provide clear ownership evidence. An officer will verify your claim before handover.
    </p>

    <label>
      Ownership proof description <span>*</span>
      <textarea
        v-model.trim="form.proofDescription"
        required
        minlength="10"
        maxlength="1000"
        rows="4"
        placeholder="Describe unique identifiers, contents, serial number, stickers, or where/when you lost it."
      />
    </label>

    <label>
      Supporting evidence file <span class="optional">(optional — receipt, photo, ID)</span>
      <input
        type="file"
        accept="image/png,image/jpeg,image/webp,application/pdf"
        @change="chooseProofFile"
      />
    </label>

    <p v-if="error" class="claim-form__error" role="alert">{{ error }}</p>

    <div class="claim-form__actions">
      <button type="button" :disabled="submitting" @click="emit('cancel')">
        Cancel
      </button>
      <button type="submit" :disabled="submitting">
        {{ submitting ? 'Submitting…' : 'Submit claim' }}
      </button>
    </div>
  </form>
</template>

<style scoped>
.claim-form {
  display: grid;
  gap: 16px;
  max-width: 560px;
  padding: 24px;
  border: 1px solid #e7e7df;
  border-radius: 8px;
  background: #fff;
}
.claim-form h2 { margin: 0; font-size: 20px; color: #20332d; }
.claim-form__item { margin: 0; color: #59655e; font-size: 13px; }
.claim-form__claimant {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 10px;
  padding: 12px;
  border-radius: 6px;
  background: #f6f7f3;
}
.claim-form__claimant small { display: block; color: #7c877e; font-size: 10px; }
.claim-form__claimant strong { font-size: 12px; color: #20332d; }
.claim-form__policy {
  margin: 0;
  padding: 10px 12px;
  border-radius: 6px;
  background: #fff5d9;
  color: #705209;
  font-size: 12px;
  line-height: 1.5;
}
.claim-form label { display: grid; gap: 7px; font-size: 12px; font-weight: 700; color: #34453b; }
.claim-form label > span { color: #a44337; }
.claim-form label .optional { color: #89918b; font-weight: 400; }
.claim-form input,
.claim-form textarea {
  width: 100%;
  padding: 11px;
  border: 1px solid #dfe2d9;
  border-radius: 5px;
  font: 400 13px 'DM Sans', sans-serif;
}
.claim-form textarea { resize: vertical; }
.claim-form__error { margin: 0; color: #a44337; font-size: 12px; }
.claim-form__actions { display: flex; justify-content: flex-end; gap: 10px; }
.claim-form button {
  padding: 10px 14px;
  border: 0;
  border-radius: 5px;
  background: #315f4d;
  color: #fff;
  font-weight: 700;
  cursor: pointer;
}
.claim-form button[type='button'] { background: #eef0e9; color: #314239; }
.claim-form button:disabled { cursor: wait; opacity: .65; }
</style>
