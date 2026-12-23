<script setup>
import { reactive, ref } from 'vue'
import supportMessageService from '../services/supportMessageService'

const form = reactive({
  senderName: '',
  senderEmail: '',
  subject: '',
  message: '',
  caseReference: '',
  website: '',
})
const sending = ref(false)
const error = ref('')
const success = ref('')

async function submitMessage() {
  sending.value = true
  error.value = ''
  success.value = ''
  try {
    const response = await supportMessageService.submit({ ...form })
    success.value = response?.message || 'Message received. Staff can reply using your email.'
    Object.assign(form, { senderName: '', senderEmail: '', subject: '', message: '', caseReference: '', website: '' })
  } catch (requestError) {
    error.value = requestError.message || 'Could not send your message. Please try again.'
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <section class="contact-page" aria-labelledby="contact-title">
    <div class="contact-card">
      <p class="contact-eyebrow">CAMPUSFIND SUPPORT</p>
      <h1 id="contact-title">Contact the Lost and Found Office</h1>
      <p class="contact-description">
        Contact CampusFind support by phone, WhatsApp, Telegram, or Gmail. Include your report
        or claim reference if you need help with a specific case.
      </p>

      <div class="contact-details">
        <a class="contact-method contact-method--primary" href="tel:+251976521278">
          <span>Phone</span>
          <strong>0976521278</strong>
        </a>
        <a class="contact-method" href="https://wa.me/251976521278" target="_blank" rel="noopener noreferrer">
          <span>WhatsApp</span>
          <strong>0976521278</strong>
        </a>
        <a class="contact-method" href="https://t.me/jo8315" target="_blank" rel="noopener noreferrer">
          <span>Telegram</span>
          <strong>@jo8315</strong>
        </a>
        <a class="contact-method" href="mailto:adisu@gmail.com">
          <span>Gmail</span>
          <strong>adisu@gmail.com</strong>
        </a>
      </div>

      <section class="contact-form-section" aria-labelledby="contact-form-title">
        <h2 id="contact-form-title">Send a message</h2>
        <p class="contact-form-intro">No account is needed. Staff can reply to the email you provide.</p>
        <form class="contact-form" @submit.prevent="submitMessage">
          <div class="contact-form__row">
            <label>
              Your name
              <input v-model.trim="form.senderName" required maxlength="100" autocomplete="name" />
            </label>
            <label>
              Email for reply
              <input v-model.trim="form.senderEmail" type="email" required maxlength="254" autocomplete="email" />
            </label>
          </div>
          <label>
            Subject
            <input v-model.trim="form.subject" required maxlength="150" />
          </label>
          <label>
            Report or claim reference <span class="contact-form__optional">(optional)</span>
            <input v-model.trim="form.caseReference" maxlength="80" />
          </label>
          <label>
            Message
            <textarea v-model.trim="form.message" required minlength="10" maxlength="4000" rows="5"></textarea>
          </label>
          <label class="contact-honeypot" aria-hidden="true" tabindex="-1">
            Leave this field empty
            <input v-model="form.website" tabindex="-1" autocomplete="off" />
          </label>
          <p v-if="error" class="contact-form__error" role="alert">{{ error }}</p>
          <p v-if="success" class="contact-form__success" role="status">{{ success }}</p>
          <button class="contact-form__submit" type="submit" :disabled="sending">
            {{ sending ? 'Sending…' : 'Send message' }}
          </button>
        </form>
      </section>

      <p class="contact-note">
        Messages are visible only to CampusFind staff. Share ownership evidence only through a private claim when an officer requests it.
      </p>
    </div>
  </section>
</template>

<style scoped>
.contact-page {
  min-height: 60vh;
  display: grid;
  place-items: center;
  padding: 56px 20px;
  background: var(--paper);
}

.contact-card {
  width: min(100%, 720px);
  padding: clamp(26px, 5vw, 48px);
  border: 1px solid var(--line);
  border-radius: 16px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
}

.contact-eyebrow {
  margin: 0 0 10px;
  color: var(--bdu-sky);
  font: 700 11px 'DM Mono', monospace;
  letter-spacing: .12em;
}

.contact-card h1 {
  margin: 0 0 14px;
  color: var(--ink);
  font: 800 clamp(26px, 4vw, 38px)/1.15 Manrope, sans-serif;
}

.contact-description,
.contact-note {
  color: var(--muted);
  font-size: 14px;
  line-height: 1.7;
}

.contact-details {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(175px, 1fr));
  gap: 12px;
  margin-top: 24px;
}

.contact-method {
  display: grid;
  gap: 6px;
  min-height: 82px;
  align-content: center;
  padding: 14px 16px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--paper);
  color: var(--ink);
  text-decoration: none;
}

.contact-method span {
  color: var(--muted);
  font-size: 13px;
}

.contact-method strong {
  color: var(--bdu-blue);
  font-size: 15px;
}

.contact-method--primary {
  border-color: var(--bdu-blue);
}

.contact-method:hover {
  border-color: var(--bdu-gold);
}

.contact-form-section {
  margin-top: 28px;
  padding-top: 22px;
  border-top: 1px solid var(--line);
}

.contact-form-section h2 {
  margin: 0;
  color: var(--ink);
  font: 800 20px Manrope, sans-serif;
}

.contact-form-intro {
  margin: 6px 0 18px;
  color: var(--muted);
  font-size: 13px;
}

.contact-form {
  display: grid;
  gap: 14px;
}

.contact-form__row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.contact-form label {
  display: grid;
  gap: 6px;
  color: var(--ink);
  font-size: 12px;
  font-weight: 700;
}

.contact-form input,
.contact-form textarea {
  width: 100%;
  padding: 11px 12px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #fff;
  color: var(--ink);
  font: 400 13px 'DM Sans', sans-serif;
}

.contact-form textarea {
  resize: vertical;
  min-height: 120px;
}

.contact-form__optional {
  color: var(--muted);
  font-weight: 400;
}

.contact-honeypot {
  position: absolute;
  left: -10000px;
  width: 1px;
  height: 1px;
  overflow: hidden;
}

.contact-form__submit {
  justify-self: start;
  min-height: 44px;
  padding: 10px 18px;
  border: 0;
  border-radius: 8px;
  background: var(--bdu-blue);
  color: #fff;
  font-size: 13px;
  font-weight: 800;
  cursor: pointer;
}

.contact-form__submit:hover { background: var(--bdu-navy); }
.contact-form__submit:disabled { opacity: .65; cursor: wait; }
.contact-form__error { margin: 0; color: #a44337; font-size: 13px; }
.contact-form__success { margin: 0; color: #167044; font-size: 13px; }

.contact-note {
  margin: 24px 0 0;
  padding-top: 16px;
  border-top: 1px solid var(--line);
  font-size: 12px;
}

@media (max-width: 560px) {
  .contact-form__row { grid-template-columns: 1fr; }
}
</style>
