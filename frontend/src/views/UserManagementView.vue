<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import userService from '../services/userService'
import BduIcon from '../components/common/BduIcon.vue'

const users = ref([])
const query = ref('')
const statusFilter = ref('')
const typeFilter = ref('')
const loading = ref(true)
const error = ref('')
const actionMessage = ref('')

const editingUser = ref(null)
const saving = ref(false)
const modalError = ref('')

const editForm = reactive({
  accountStatus: 'ACTIVE',
  roles: ['USER'],
  emailVerified: false,
  phoneVerified: false,
})

const availableRoles = ['USER', 'OFFICER', 'ADMIN']
const accountStatuses = ['ACTIVE', 'INACTIVE', 'SUSPENDED']
const userTypes = ['STUDENT', 'STAFF', 'GUEST', 'EXTERNAL']

onMounted(loadUsers)

async function loadUsers() {
  loading.value = true
  error.value = ''
  try {
    const result = await userService.list({
      status: statusFilter.value || undefined,
      userType: typeFilter.value || undefined,
    })
    users.value = Array.isArray(result) ? result : result?.content || result?.users || []
  } catch (requestError) {
    error.value = requestError.message
  } finally {
    loading.value = false
  }
}

const filteredUsers = computed(() =>
  users.value.filter((user) => {
    const q = query.value.toLowerCase()
    if (!q) return true
    return `${user.fullName || user.name || ''} ${user.email || ''} ${user.phone || ''}`
      .toLowerCase()
      .includes(q)
  }),
)

function openEditor(user) {
  editingUser.value = user
  modalError.value = ''
  editForm.accountStatus = user.accountStatus || 'ACTIVE'
  editForm.roles = Array.isArray(user.roles) && user.roles.length ? [...user.roles] : ['USER']
  editForm.emailVerified = Boolean(user.emailVerified)
  editForm.phoneVerified = Boolean(user.phoneVerified)
}

function toggleRole(role) {
  if (editForm.roles.includes(role)) {
    if (editForm.roles.length > 1) {
      editForm.roles = editForm.roles.filter((r) => r !== role)
    }
  } else {
    editForm.roles = [...editForm.roles, role]
  }
}

async function saveUserChanges() {
  if (!editingUser.value) return
  saving.value = true
  modalError.value = ''
  actionMessage.value = ''
  const id = editingUser.value.userId ?? editingUser.value.id

  try {
    let latest = editingUser.value
    if (editForm.accountStatus !== editingUser.value.accountStatus) {
      latest = await userService.updateStatus(id, editForm.accountStatus)
    }
    latest = await userService.updateRoles(id, editForm.roles)
    latest = await userService.updateVerification(id, {
      emailVerified: editForm.emailVerified,
      phoneVerified: editForm.phoneVerified,
    })

    const idx = users.value.findIndex((u) => (u.userId ?? u.id) === id)
    if (idx !== -1) users.value[idx] = latest
    actionMessage.value = `Updated ${latest.fullName || latest.email}.`
    editingUser.value = null
  } catch (requestError) {
    modalError.value = requestError.message
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="users-admin">
    <p class="eyebrow">ADMINISTRATION</p>
    <h1>Users, roles &amp; verification</h1>
    <p class="intro">
      Manage user account status (ACTIVE, INACTIVE, SUSPENDED), assign USER / OFFICER / ADMIN roles, and update contact verification.
    </p>

    <div class="user-toolbar">
      <label class="search-wrap">
        <span aria-hidden="true"><BduIcon name="search" :size="15" /></span>
        <input v-model.trim="query" type="search" placeholder="Search by name, email, or phone" />
      </label>

      <select v-model="typeFilter" aria-label="Filter by user type" @change="loadUsers">
        <option value="">All user types</option>
        <option v-for="t in userTypes" :key="t" :value="t">{{ t }}</option>
      </select>

      <select v-model="statusFilter" aria-label="Filter by account status" @change="loadUsers">
        <option value="">All statuses</option>
        <option v-for="s in accountStatuses" :key="s" :value="s">{{ s }}</option>
      </select>

      <button type="button" @click="loadUsers">Refresh</button>
    </div>

    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <p v-if="actionMessage" class="success" role="status">{{ actionMessage }}</p>

    <div v-if="loading" class="table-state" role="status">Loading users…</div>
    <div v-else-if="filteredUsers.length === 0" class="table-state">No users found.</div>

    <div v-else class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>Name</th>
            <th>Email &amp; Phone</th>
            <th>User type</th>
            <th>Roles</th>
            <th>Status</th>
            <th>Verification</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in filteredUsers" :key="user.userId ?? user.id">
            <td><strong>{{ user.fullName || user.name || '—' }}</strong></td>
            <td>
              <div>{{ user.email || '—' }}</div>
              <small class="muted">{{ user.phone || 'No phone' }}</small>
            </td>
            <td><span class="pill">{{ user.userType || 'STUDENT' }}</span></td>
            <td>
              <span v-for="r in (user.roles || ['USER'])" :key="r" class="pill pill--green">
                {{ r }}
              </span>
            </td>
            <td>
              <span
                class="pill"
                :class="user.accountStatus === 'SUSPENDED' ? 'pill--danger' : user.accountStatus === 'INACTIVE' ? 'pill--warn' : 'pill--green'"
              >
                {{ user.accountStatus || 'ACTIVE' }}
              </span>
            </td>
            <td>
              <small>Email: {{ user.emailVerified ? 'Yes' : 'No' }}</small><br />
              <small>Phone: {{ user.phoneVerified ? 'Yes' : 'No' }}</small>
            </td>
            <td>
              <button class="manage-button" type="button" @click="openEditor(user)">
                Manage
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="editingUser" class="modal-backdrop" @click.self="editingUser = null">
      <section class="user-dialog" role="dialog" aria-modal="true" aria-labelledby="edit-user-title">
        <button class="close" type="button" aria-label="Close" @click="editingUser = null">×</button>
        <p class="eyebrow">USER #{{ editingUser.userId ?? editingUser.id }}</p>
        <h2 id="edit-user-title">{{ editingUser.fullName || editingUser.email }}</h2>
        <p class="dialog-sub">{{ editingUser.email }} · {{ editingUser.userType }}</p>

        <label class="field">
          Account status
          <select v-model="editForm.accountStatus">
            <option v-for="s in accountStatuses" :key="s" :value="s">{{ s }}</option>
          </select>
        </label>

        <fieldset class="roles-fieldset">
          <legend>System roles</legend>
          <label v-for="role in availableRoles" :key="role" class="check-row">
            <input
              type="checkbox"
              :checked="editForm.roles.includes(role)"
              @change="toggleRole(role)"
            />
            <span>{{ role }}</span>
          </label>
        </fieldset>

        <fieldset class="roles-fieldset">
          <legend>Contact verification</legend>
          <label class="check-row">
            <input v-model="editForm.emailVerified" type="checkbox" />
            <span>Email verified</span>
          </label>
          <label class="check-row">
            <input v-model="editForm.phoneVerified" type="checkbox" />
            <span>Phone verified</span>
          </label>
        </fieldset>

        <p v-if="modalError" class="error" role="alert">{{ modalError }}</p>

        <div class="dialog-actions">
          <button type="button" class="cancel-btn" :disabled="saving" @click="editingUser = null">
            Cancel
          </button>
          <button type="button" class="save-btn" :disabled="saving" @click="saveUserChanges">
            {{ saving ? 'Saving…' : 'Save user settings' }}
          </button>
        </div>
      </section>
    </div>
  </section>
</template>

<style scoped>
.eyebrow {
  color: var(--bdu-sky);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}
.users-admin h1 {
  margin: 8px 0;
  color: var(--ink);
  font: 800 30px Manrope, sans-serif;
}
.intro {
  color: var(--muted);
  font-size: 13px;
}
.user-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 22px 0 14px;
}
.search-wrap {
  display: flex;
  align-items: center;
  gap: 9px;
  flex: 1 1 220px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--bdu-blue);
}
.search-wrap input {
  width: 100%;
  height: 40px;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--ink);
  font: 12px 'DM Sans', sans-serif;
}
.user-toolbar select,
.user-toolbar > button {
  height: 42px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface);
  color: var(--bdu-blue);
  font-size: 12px;
  font-weight: 700;
}
.user-toolbar > button {
  cursor: pointer;
}
.table-wrap {
  overflow: auto;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--surface);
  box-shadow: var(--shadow-sm);
}
table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}
th,
td {
  padding: 13px 14px;
  border-bottom: 1px solid var(--line);
  font-size: 12px;
  vertical-align: middle;
}
th {
  background: var(--surface-soft);
  color: var(--muted);
  font-size: 10px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
td {
  color: var(--ink);
}
.muted {
  color: var(--muted);
}
.pill {
  display: inline-block;
  margin: 2px 4px 2px 0;
  padding: 3px 8px;
  border-radius: 999px;
  background: var(--surface-soft);
  color: var(--ink);
  font-size: 10px;
  font-weight: 700;
}
.pill--green {
  background: #e8f1fb;
  color: var(--bdu-navy);
}
.pill--warn {
  background: #fff5d9;
  color: #85630a;
}
.pill--danger {
  background: #fbe9e6;
  color: #b42318;
}
.manage-button {
  padding: 7px 11px;
  border: 1px solid var(--line);
  border-radius: 7px;
  background: #e8f1fb;
  color: var(--bdu-navy);
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
}
.table-state {
  padding: 40px;
  border: 1px dashed var(--line);
  border-radius: 12px;
  color: var(--muted);
  text-align: center;
}
.error {
  color: #b42318;
  font-size: 12px;
}
.success {
  color: var(--bdu-blue);
  font-size: 12px;
}
.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: grid;
  place-items: center;
  padding: 18px;
  background: rgba(6, 28, 56, 0.72);
}
.user-dialog {
  position: relative;
  width: min(100%, 480px);
  padding: 26px;
  border-radius: 14px;
  border-top: 4px solid var(--bdu-blue);
  background: var(--surface);
  box-shadow: var(--shadow-md);
}
.user-dialog h2 {
  margin: 8px 0 4px;
  color: var(--ink);
  font: 800 22px Manrope, sans-serif;
}
.dialog-sub {
  margin: 0 0 18px;
  color: #77817b;
  font-size: 12px;
}
.field {
  display: grid;
  gap: 6px;
  margin-bottom: 16px;
  font-size: 12px;
  font-weight: 700;
  color: #34453b;
}
.field select {
  padding: 10px;
  border: 1px solid #dfe2d9;
  border-radius: 5px;
  background: #fff;
}
.roles-fieldset {
  margin: 0 0 16px;
  padding: 12px 14px;
  border: 1px solid #e0e3da;
  border-radius: 6px;
  background: #fff;
}
.roles-fieldset legend {
  padding: 0 6px;
  font-size: 11px;
  font-weight: 700;
  color: #59655e;
}
.check-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 6px 0;
  font-size: 13px;
  color: #20332d;
}
.close {
  position: absolute;
  right: 15px;
  top: 12px;
  border: 0;
  background: transparent;
  color: #77817b;
  font-size: 26px;
  cursor: pointer;
}
.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}
.cancel-btn,
.save-btn {
  padding: 10px 14px;
  border: 0;
  border-radius: 5px;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}
.cancel-btn {
  background: #eef0e9;
  color: #314239;
}
.save-btn {
  background: var(--bdu-navy);
  color: #fff;
}
</style>
