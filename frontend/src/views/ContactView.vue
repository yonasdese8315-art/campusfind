<script setup>
import { reactive, ref } from 'vue'
import BduIcon from '../components/common/BduIcon.vue'

const form = reactive({
  fullName: '',
  email: '',
  role: '',
  subject: '',
  message: '',
})

const sent = ref(false)
const error = ref('')

const channels = [
  {
    icon: 'phone',
    title: 'Phone',
    primary: '+251906321377',
    sub: 'Mon – Fri: 8:30 AM – 5:00 PM',
  },
  {
    icon: 'mail',
    title: 'Email',
    primary: 'info@bdu.edu.et',
    sub: 'We reply within 24h',
  },
  {
    icon: 'pin',
    title: 'Our Office',
    primary: 'Bahir Dar University',
    sub: 'Main Campus',
  },
  {
    icon: 'headset',
    title: 'Support Desk',
    primary: 'Computer Science',
    sub: 'Building, Room 102',
  },
]

function submitMessage() {
  error.value = ''
  if (!form.fullName || !form.email || !form.subject || !form.message) {
    error.value = 'Please fill in all required fields.'
    return
  }
  sent.value = true
  form.fullName = ''
  form.email = ''
  form.role = ''
  form.subject = ''
  form.message = ''
}
</script>

<template>
  <div class="contact-page">
    <!-- Hero Banner -->
    <section class="contact-hero">
      <img src="/images/bdu-campus-hero.jpg" alt="Bahir Dar University lakeside campus" class="contact-hero__bg" />
      <div class="contact-hero__overlay"></div>

      <div class="contact-container contact-hero__inner">
        <h1>Contact <span>Us</span></h1>
        <p>
          We are here to help! Feel free to reach out to us for any questions, support, or feedback.
        </p>
      </div>

      <div class="contact-ribbon" aria-hidden="true">
        <span>Together for a</span>
        <strong>Safe and Organized BDU</strong>
      </div>
    </section>

    <!-- Main 2-column content -->
    <section class="contact-body">
      <div class="contact-container contact-grid">
        <!-- Left column -->
        <div class="contact-left">
          <!-- Get in Touch card -->
          <article class="contact-card">
            <div class="card-heading">
              <span class="heading-badge"><BduIcon name="headset" :size="20" /></span>
              <div>
                <h2>Get in Touch</h2>
                <p>You can reach us through the following channels:</p>
              </div>
            </div>

            <div class="channel-grid">
              <div v-for="channel in channels" :key="channel.title" class="channel-item">
                <span class="channel-icon"><BduIcon :name="channel.icon" :size="16" /></span>
                <strong>{{ channel.title }}</strong>
                <span class="channel-primary">{{ channel.primary }}</span>
                <small>{{ channel.sub }}</small>
              </div>
            </div>
          </article>

          <!-- Find Us on Campus card -->
          <article class="contact-card">
            <div class="card-heading card-heading--compact">
              <span class="heading-badge heading-badge--sm"><BduIcon name="pin" :size="14" /></span>
              <h2>Find Us on Campus</h2>
            </div>

            <div class="map-split">
              <div class="map-preview">
                <img src="/images/bdu-campus-map.jpg" alt="Map of Bahir Dar University near Lake Tana" />
                <span class="map-lake-label">Lake Tana</span>
                <div class="map-pin">
                  <span class="map-pin__dot"><BduIcon name="pin" :size="13" /></span>
                  <strong>Bahir Dar University</strong>
                </div>
              </div>

              <div class="map-info">
                <h3>Bahir Dar University</h3>
                <p>College of Engineering</p>
                <p>Computer Engineering Department,<br />Bahir Dar, Ethiopia</p>
                <a
                  class="maps-btn"
                  href="https://maps.google.com/?q=Bahir+Dar+University+Polytechnic+Campus"
                  target="_blank"
                  rel="noopener"
                >
                  <BduIcon name="pin" :size="14" /> View on Google Maps <span aria-hidden="true">→</span>
                </a>
              </div>
            </div>
          </article>
        </div>

        <!-- Right column: Send Us a Message -->
        <article class="message-card">
          <div class="message-card__header">
            <BduIcon name="send" :size="18" />
            <h2>Send Us a Message</h2>
          </div>

          <form class="message-form" @submit.prevent="submitMessage">
            <div class="form-row-2">
              <label class="input-box">
                <span class="input-ico"><BduIcon name="user" :size="15" /></span>
                <input
                  v-model.trim="form.fullName"
                  type="text"
                  required
                  placeholder="Full Name *"
                  aria-label="Full Name"
                />
              </label>

              <label class="input-box">
                <span class="input-ico"><BduIcon name="mail" :size="15" /></span>
                <input
                  v-model.trim="form.email"
                  type="email"
                  required
                  placeholder="Email Address *"
                  aria-label="Email Address"
                />
              </label>
            </div>

            <label class="input-box">
              <span class="input-ico"><BduIcon name="cap" :size="15" /></span>
              <select v-model="form.role" aria-label="Select Your Role">
                <option value="">Select Your Role</option>
                <option value="STUDENT">Student</option>
                <option value="STAFF">Staff / Faculty</option>
                <option value="GUEST">Campus Guest</option>
                <option value="EXTERNAL">Community Member</option>
              </select>
            </label>

            <label class="input-box">
              <span class="input-ico"><BduIcon name="list" :size="15" /></span>
              <input
                v-model.trim="form.subject"
                type="text"
                required
                placeholder="Subject *"
                aria-label="Subject"
              />
            </label>

            <label class="input-box input-box--area">
              <span class="input-ico"><BduIcon name="message" :size="15" /></span>
              <textarea
                v-model.trim="form.message"
                rows="4"
                required
                placeholder="Your Message *"
                aria-label="Your Message"
              ></textarea>
            </label>

            <p v-if="error" class="form-msg form-msg--error" role="alert">{{ error }}</p>
            <p v-if="sent" class="form-msg form-msg--success" role="status">
              Thank you! Your message has been recorded for the BDU Support Desk (info@bdu.edu.et).
            </p>

            <button type="submit" class="send-btn">
              <BduIcon name="send" :size="15" /> Send Message
            </button>
          </form>
        </article>
      </div>
    </section>
  </div>
</template>

<style scoped>
.contact-page {
  background: var(--paper);
  color: var(--ink);
}

.contact-container {
  max-width: 1240px;
  width: calc(100% - 40px);
  margin: auto;
}

/* Hero */
.contact-hero {
  position: relative;
  min-height: 235px;
  display: flex;
  align-items: center;
  overflow: hidden;
  background: #062d5c;
  color: #fff;
}

.contact-hero__bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 45%;
}

.contact-hero__overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(
    95deg,
    rgba(5, 34, 74, 0.94) 0%,
    rgba(6, 45, 92, 0.82) 45%,
    rgba(6, 45, 92, 0.28) 100%
  );
}

.contact-hero__inner {
  position: relative;
  z-index: 2;
  padding: 36px 0;
}

.contact-hero h1 {
  margin: 0 0 10px;
  font: 800 clamp(30px, 4vw, 44px) Manrope, sans-serif;
  letter-spacing: -0.03em;
}

.contact-hero h1 span {
  color: #f5bc1c;
}

.contact-hero p {
  margin: 0;
  max-width: 470px;
  font-size: 14.5px;
  line-height: 1.65;
  color: #e4eef9;
}

.contact-ribbon {
  position: absolute;
  right: 0;
  bottom: 0;
  z-index: 2;
  padding: 24px 32px 16px 64px;
  background: linear-gradient(155deg, transparent 22%, #f5bc1c 22.5%, #f5bc1c 27%, #062f60 27.5%);
  color: #fff;
  text-align: right;
  line-height: 1.25;
}

.contact-ribbon span {
  display: block;
  font-size: 12px;
  color: #dbeafe;
  font-style: italic;
}

.contact-ribbon strong {
  font: 700 14.5px Manrope, sans-serif;
  font-style: italic;
}

/* Body Grid */
.contact-body {
  padding: 28px 0 56px;
}

.contact-grid {
  display: grid;
  grid-template-columns: 1.15fr 0.95fr;
  gap: 22px;
  align-items: start;
}

.contact-left {
  display: grid;
  gap: 18px;
}

.contact-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  padding: 22px;
  box-shadow: var(--shadow-sm);
}

.card-heading {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 18px;
}

.card-heading--compact {
  margin-bottom: 14px;
}

.heading-badge {
  width: 46px;
  height: 46px;
  border-radius: 50%;
  background: #0a468c;
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 20px;
  flex-shrink: 0;
}

.heading-badge--sm {
  width: 30px;
  height: 30px;
  font-size: 14px;
}

.card-heading h2 {
  margin: 0;
  font: 800 18px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .card-heading h2 {
  color: var(--ink);
}

.card-heading p {
  margin: 3px 0 0;
  font-size: 12.5px;
  color: var(--muted);
}

.channel-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
}

.channel-item {
  padding: 8px 12px;
  text-align: center;
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.channel-item:last-child {
  border-right: 0;
}

.channel-icon {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: #1473c8;
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 14px;
  margin-bottom: 4px;
}

.channel-item strong {
  font: 800 13px Manrope, sans-serif;
  color: var(--ink);
}

.channel-primary {
  font-size: 12px;
  font-weight: 600;
  color: var(--bdu-blue);
  word-break: break-word;
}

.channel-item small {
  font-size: 10.5px;
  color: var(--muted);
}

/* Map Card */
.map-split {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 18px;
  align-items: center;
}

.map-preview {
  position: relative;
  height: 170px;
  border-radius: 10px;
  overflow: hidden;
  border: 1px solid var(--line);
}

.map-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.map-lake-label {
  position: absolute;
  top: 14px;
  left: 16px;
  font-size: 11px;
  font-weight: 700;
  color: #2c679c;
}

.map-pin {
  position: absolute;
  left: 52%;
  top: 52%;
  transform: translate(-50%, -50%);
  display: flex;
  align-items: center;
  gap: 5px;
  background: rgba(255, 255, 255, 0.92);
  padding: 5px 10px;
  border-radius: 999px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.16);
  color: #0e2544;
  font-size: 11.5px;
  white-space: nowrap;
}

.map-info h3 {
  margin: 0 0 6px;
  font: 800 16px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .map-info h3 {
  color: var(--ink);
}

.map-info p {
  margin: 0 0 6px;
  font-size: 12.5px;
  line-height: 1.5;
  color: var(--muted);
}

.maps-btn {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-top: 8px;
  padding: 9px 14px;
  border-radius: 8px;
  background: var(--bdu-navy);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}

.maps-btn:hover {
  background: var(--bdu-blue);
}

/* Message Form Card */
.message-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.message-card__header {
  background: linear-gradient(90deg, #062f60 0%, #0a468c 100%);
  color: #fff;
  padding: 15px 20px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.message-card__header h2 {
  margin: 0;
  font: 800 18px Manrope, sans-serif;
}

.message-form {
  padding: 20px;
  display: grid;
  gap: 13px;
}

.form-row-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.input-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 13px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
}

.input-box--area {
  align-items: flex-start;
  padding-top: 11px;
  padding-bottom: 11px;
}

.input-ico {
  color: var(--bdu-blue);
  font-size: 13px;
  flex-shrink: 0;
}

.input-box input,
.input-box select,
.input-box textarea {
  width: 100%;
  border: 0;
  background: transparent;
  color: var(--ink);
  font-size: 13px;
  outline: none;
}

.input-box input,
.input-box select {
  height: 42px;
}

.input-box textarea {
  resize: vertical;
}

.form-msg {
  margin: 0;
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 12.5px;
  font-weight: 600;
}

.form-msg--error {
  background: #fef3f2;
  color: #b42318;
}

.form-msg--success {
  background: #ecfdf3;
  color: #067647;
}

.send-btn {
  width: 100%;
  height: 46px;
  border: 0;
  border-radius: 9px;
  background: linear-gradient(90deg, #062f60 0%, #0a468c 100%);
  color: #fff;
  font: 800 14px Manrope, sans-serif;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: transform 0.16s, box-shadow 0.16s;
}

.send-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 8px 20px rgba(6, 45, 92, 0.25);
}

@media (max-width: 980px) {
  .contact-grid {
    grid-template-columns: 1fr;
  }

  .channel-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }

  .channel-item {
    border-right: 0;
    border-bottom: 1px solid var(--line);
    padding-bottom: 12px;
  }
}

@media (max-width: 640px) {
  .map-split,
  .form-row-2,
  .channel-grid {
    grid-template-columns: 1fr;
  }

  .contact-ribbon {
    display: none;
  }
}
</style>
