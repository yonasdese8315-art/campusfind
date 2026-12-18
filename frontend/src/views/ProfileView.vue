<script setup>
import { onMounted, reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import userService from '../services/userService'

const auth = useAuthStore()
const router = useRouter()

const saving = ref(false)
const error = ref('')
const saved = ref(false)
const imageInput = ref(null)
const imageFile = ref(null)
const imagePreview = ref('')
const imageSaving = ref(false)
const imageError = ref('')
const imageSaved = ref(false)

const pwSaving = ref(false)
const pwError = ref('')
const pwSaved = ref(false)

const form = reactive({
  fullName: '',
  email: '',
  phone: '',
  userType: 'STUDENT',
})

const pwForm = reactive({
  currentPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const userTypes = ['STUDENT', 'STAFF', 'GUEST', 'EXTERNAL']

function syncForm(user) {
  Object.assign(form, {
    fullName: user?.fullName || user?.name || '',
    email: user?.email || '',
    phone: user?.phone || '',
    userType: user?.userType || 'STUDENT',
  })
}

onMounted(async () => {
  if (!auth.user.value && auth.token.value) {
    await auth.initialize()
  }
  syncForm(auth.user.value)
})

async function saveProfile() {
  saving.value = true
  error.value = ''
  saved.value = false
  try {
    const updated = await userService.updateProfile({
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      phone: form.phone.trim() || null,
      userType: form.userType,
    })
    auth.setUser(updated)
    syncForm(updated)
    saved.value = true
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    saving.value = false
  }
}

function selectProfileImage(event) {
  const file = event.target.files?.[0]
  imageError.value = ''
  imageSaved.value = false
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    imageError.value = 'Choose a JPEG, PNG, or WEBP image.'
    event.target.value = ''
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    imageError.value = 'The profile picture must be 5 MB or smaller.'
    event.target.value = ''
    return
  }
  if (imagePreview.value.startsWith('blob:')) URL.revokeObjectURL(imagePreview.value)
  imageFile.value = file
  imagePreview.value = URL.createObjectURL(file)
}

async function uploadProfileImage() {
  if (!imageFile.value) return
  imageSaving.value = true
  imageError.value = ''
  imageSaved.value = false
  try {
    const updated = await userService.uploadProfileImage(imageFile.value)
    auth.setUser(updated)
    imageFile.value = null
    if (imagePreview.value.startsWith('blob:')) URL.revokeObjectURL(imagePreview.value)
    imagePreview.value = ''
    if (imageInput.value) imageInput.value.value = ''
    imageSaved.value = true
  } catch (requestError) {
    imageError.value = requestError.message
  } finally {
    imageSaving.value = false
  }
}

async function updatePassword() {
  pwError.value = ''
  pwSaved.value = false
  if (pwForm.newPassword !== pwForm.confirmPassword) {
    pwError.value = 'New passwords do not match.'
    return
  }

  pwSaving.value = true
  try {
    await userService.changePassword({
      currentPassword: pwForm.currentPassword,
      newPassword: pwForm.newPassword,
    })
    pwForm.currentPassword = ''
    pwForm.newPassword = ''
    pwForm.confirmPassword = ''
    pwSaved.value = true
  } catch (requestError) {
    pwError.value = requestError.message
  } finally {
    pwSaving.value = false
  }
}

async function signOut() {
  await auth.logout()
  await router.push('/login')
}
</script>

<template>
  <section class="profile-page section">
    <p class="eyebrow">ACCOUNT SETTINGS</p>
    <h1>Your profile</h1>
    <p class="profile-intro">
      Keep your contact information accurate so officers and community members can coordinate item returns.
    </p>

    <section class="profile-picture-card" aria-labelledby="profile-picture-heading">
      <div class="profile-picture-preview">
        <img
          v-if="imagePreview || auth.user.value?.profileImageUrl"
          :src="imagePreview || auth.user.value.profileImageUrl"
          alt="Your profile picture"
        />
        <span v-else>{{ (auth.user.value?.fullName || 'U').slice(0, 1).toUpperCase() }}</span>
      </div>
      <div class="profile-picture-content">
        <h2 id="profile-picture-heading">Profile picture</h2>
        <p>Upload a JPEG, PNG, or WEBP image up to 5 MB.</p>
        <input
          ref="imageInput"
          class="profile-picture-input"
          type="file"
          accept="image/jpeg,image/png,image/webp"
          aria-label="Choose a profile picture"
          @change="selectProfileImage"
        />
        <div class="profile-picture-actions">
          <button class="button button--light" type="button" @click="imageInput?.click()">
            Choose image
          </button>
          <button
            v-if="imageFile"
            class="button"
            type="button"
            :disabled="imageSaving"
            @click="uploadProfileImage"
          >
            {{ imageSaving ? 'Uploading…' : 'Upload picture' }}
          </button>
        </div>
        <p v-if="imageError" class="profile-error" role="alert">{{ imageError }}</p>
        <p v-if="imageSaved" class="profile-success" role="status">Profile picture updated.</p>
      </div>
    </section>

    <div class="profile-grid">
      <div class="profile-main">
        <form class="profile-form" @submit.prevent="saveProfile">
          <h2>Personal details</h2>
          <label>
            Full name
            <input v-model.trim="form.fullName" required minlength="2" maxlength="100" autocomplete="name" />
          </label>
          <label>
            Email address
            <input v-model.trim="form.email" required type="email" maxlength="254" autocomplete="email" />
          </label>
          <label>
            Phone number
            <input v-model.trim="form.phone" type="tel" maxlength="20" autocomplete="tel" />
          </label>
          <label>
            Campus affiliation (User type)
            <select v-model="form.userType">
              <option v-for="t in userTypes" :key="t" :value="t">{{ t }}</option>
            </select>
          </label>

          <p v-if="error" class="profile-error" role="alert">{{ error }}</p>
          <p v-if="saved" class="profile-success" role="status">Your profile was updated.</p>

          <div class="profile-actions">
            <RouterLink to="/dashboard">Back to dashboard</RouterLink>
            <button class="button" type="submit" :disabled="saving">
              {{ saving ? 'Saving…' : 'Save changes' }}
            </button>
          </div>
        </form>

        <form class="profile-form" @submit.prevent="updatePassword">
          <h2>Change password</h2>
          <label>
            Current password
            <input v-model="pwForm.currentPassword" type="password" required autocomplete="current-password" />
          </label>
          <label>
            New password
            <input v-model="pwForm.newPassword" type="password" required minlength="8" maxlength="72" autocomplete="new-password" />
          </label>
          <label>
            Confirm new password
            <input v-model="pwForm.confirmPassword" type="password" required minlength="8" maxlength="72" autocomplete="new-password" />
          </label>

          <p v-if="pwError" class="profile-error" role="alert">{{ pwError }}</p>
          <p v-if="pwSaved" class="profile-success" role="status">Your password was updated.</p>

          <div class="profile-actions">
            <span></span>
            <button class="button" type="submit" :disabled="pwSaving">
              {{ pwSaving ? 'Updating…' : 'Update password' }}
            </button>
          </div>
        </form>
      </div>

      <aside class="profile-status-card">
        <h3>Account status &amp; permissions</h3>
        <dl>
          <div>
            <dt>Account status</dt>
            <dd>{{ auth.user.value?.accountStatus || 'ACTIVE' }}</dd>
          </div>
          <div>
            <dt>System roles</dt>
            <dd>
              <span v-for="role in auth.roles.value" :key="role" class="role-pill">{{ role }}</span>
              <span v-if="auth.roles.value.length === 0" class="role-pill">USER</span>
            </dd>
          </div>
          <div>
            <dt>Email verified</dt>
            <dd>{{ auth.user.value?.emailVerified ? 'Verified' : 'Unverified' }}</dd>
          </div>
          <div>
            <dt>Phone verified</dt>
            <dd>{{ auth.user.value?.phoneVerified ? 'Verified' : 'Unverified' }}</dd>
          </div>
        </dl>
        <p class="status-note">
          System roles (USER, OFFICER, ADMIN) and verification flags are managed by an administrator.
        </p>
        <button class="sign-out" type="button" @click="signOut">Log out</button>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.profile-page {
  min-height: 65vh;
  padding-top: 56px;
  padding-bottom: 85px;
}
.eyebrow {
  color: var(--bdu-sky);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
.profile-page h1 {
  margin: 10px 0;
  color: var(--ink);
  font: 800 34px Manrope, sans-serif;
}
.profile-intro {
  color: var(--muted);
  font-size: 13px;
}
.profile-picture-card {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-top: 22px;
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
}
.profile-picture-preview {
  display: grid;
  width: 88px;
  height: 88px;
  flex: 0 0 88px;
  place-items: center;
  overflow: hidden;
  border: 2px solid var(--line);
  border-radius: 50%;
  background: var(--bdu-navy);
  color: #fff;
  font: 800 30px Manrope, sans-serif;
}
.profile-picture-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.profile-picture-content h2 {
  margin: 0 0 4px;
  color: var(--ink);
  font: 800 16px Manrope, sans-serif;
}
.profile-picture-content p {
  margin: 0 0 12px;
  color: var(--muted);
  font-size: 12px;
}
.profile-picture-input {
  display: none;
}
.profile-picture-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
}
.profile-picture-actions .button {
  width: auto;
  margin: 0;
}
.profile-picture-content .profile-error,
.profile-picture-content .profile-success {
  margin: 10px 0 0;
}
.profile-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(260px, 0.8fr);
  gap: 24px;
  margin-top: 26px;
  align-items: start;
}
.profile-main {
  display: grid;
  gap: 20px;
}
.profile-form,
.profile-status-card {
  padding: 24px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
}
.profile-form h2,
.profile-status-card h3 {
  margin: 0 0 18px;
  color: var(--ink);
  font: 800 18px Manrope, sans-serif;
}
.profile-form label {
  display: grid;
  gap: 7px;
  margin-bottom: 16px;
  color: var(--ink);
  font-size: 12px;
  font-weight: 700;
}
.profile-form input,
.profile-form select {
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--ink);
  font: 400 13px 'DM Sans', sans-serif;
}
.profile-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 22px;
}
.profile-actions > a,
.sign-out {
  color: var(--bdu-blue);
  font-size: 12px;
  font-weight: 700;
}
.profile-actions .button {
  cursor: pointer;
}
.profile-error {
  color: #b42318;
  font-size: 12px;
}
.profile-success {
  color: var(--bdu-blue);
  font-size: 12px;
}
.profile-status-card dl {
  display: grid;
  gap: 12px;
  margin: 0;
}
.profile-status-card dl div {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--line);
}
.profile-status-card dt {
  color: var(--muted);
  font-size: 12px;
}
.profile-status-card dd {
  margin: 0;
  color: var(--ink);
  font-size: 12px;
  font-weight: 700;
}
.role-pill {
  display: inline-block;
  margin-left: 5px;
  padding: 3px 9px;
  border-radius: 999px;
  background: #e8f1fb;
  color: var(--bdu-navy);
  font-size: 10px;
  font-weight: 700;
}
.status-note {
  margin: 16px 0 0;
  color: #77817b;
  font-size: 12px;
  line-height: 1.6;
}
.sign-out {
  margin-top: 18px;
  padding: 9px 14px;
  border: 1px solid #e7d4d2;
  border-radius: 5px;
  background: #fbe9e6;
  color: #a44337;
  cursor: pointer;
}
@media (max-width: 820px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }
}
@media (max-width: 540px) {
  .profile-picture-card {
    align-items: flex-start;
    gap: 12px;
    padding: 16px;
  }
  .profile-picture-preview {
    width: 68px;
    height: 68px;
    flex-basis: 68px;
  }
}
</style>
