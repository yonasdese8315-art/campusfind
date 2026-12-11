<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import itemService from '../services/itemService'
import claimService from '../services/claimService'
import userService from '../services/userService'

const auth = useAuthStore()
const loading = ref(true)
const stats = reactive({ items: '—', pending: '—', users: '—', logs: '—' })

const title = computed(() => auth.isAdmin.value ? 'Admin workspace' : 'Officer workspace')
const subtitle = computed(() =>
  auth.isAdmin.value
    ? 'Full system access — users, roles, audit logs, claims, and handovers.'
    : 'Verify ownership claims, record item handovers, and manage item reports.'
)

function count(r) {
  if (!r || r.status !== 'fulfilled') return '—'
  const v = r.value
  if (Array.isArray(v)) return v.length
  if (Array.isArray(v?.content)) return v.totalElements ?? v.content.length
  if (typeof v?.total === 'number') return v.total
  return '—'
}

onMounted(async () => {
  const req = [itemService.list(), claimService.listPending()]
  if (auth.isAdmin.value) req.push(userService.list(), userService.getAuditLogs())
  const [items, pending, users, logs] = await Promise.allSettled(req)
  stats.items   = count(items)
  stats.pending = count(pending)
  if (auth.isAdmin.value) { stats.users = count(users); stats.logs = count(logs) }
  loading.value = false
})
</script>

<template>
  <div class="adm">
    <!-- Page header -->
    <div class="adm-header">
      <div>
        <p class="adm-eyebrow">{{ auth.isAdmin.value ? 'CAMPUSFIND ADMIN' : 'CAMPUSFIND OFFICER' }}</p>
        <h1>{{ title }}</h1>
        <p class="adm-sub">{{ subtitle }}</p>
      </div>
      <div class="adm-badges">
        <span v-for="r in auth.roles.value" :key="r" class="adm-role">{{ r }}</span>
      </div>
    </div>

    <!-- Stats -->
    <div class="adm-stats">
      <div class="adm-stat">
        <span>{{ loading ? '…' : stats.items }}</span>
        <label>Item reports</label>
      </div>
      <div class="adm-stat adm-stat--alert">
        <span>{{ loading ? '…' : stats.pending }}</span>
        <label>Pending claims</label>
      </div>
      <template v-if="auth.isAdmin.value">
        <div class="adm-stat">
          <span>{{ loading ? '…' : stats.users }}</span>
          <label>Registered users</label>
        </div>
        <div class="adm-stat">
          <span>{{ loading ? '…' : stats.logs }}</span>
          <label>Audit records</label>
        </div>
      </template>
    </div>

    <!-- Officer modules -->
    <section class="adm-section">
      <div class="adm-section__label">Officer actions</div>
      <div class="adm-grid adm-grid--3">
        <RouterLink class="adm-card adm-card--primary" to="/admin/claims">
          <div class="adm-card__ico">▤</div>
          <div>
            <strong>Claims review</strong>
            <p>Approve or reject ownership proof submissions.</p>
          </div>
          <span class="adm-arr">↗</span>
        </RouterLink>
        <RouterLink class="adm-card adm-card--primary" to="/admin/handovers">
          <div class="adm-card__ico">✦</div>
          <div>
            <strong>Record handovers</strong>
            <p>Log physical item returns for approved claims.</p>
          </div>
          <span class="adm-arr">↗</span>
        </RouterLink>
        <RouterLink class="adm-card" to="/admin/items">
          <div class="adm-card__ico">◇</div>
          <div>
            <strong>Item reports</strong>
            <p>Review and moderate campus lost &amp; found listings.</p>
          </div>
          <span class="adm-arr">↗</span>
        </RouterLink>
      </div>
    </section>

    <!-- Admin-only modules -->
    <section v-if="auth.isAdmin.value" class="adm-section">
      <div class="adm-section__label">Administration</div>
      <div class="adm-grid adm-grid--3">
        <RouterLink class="adm-card" to="/admin/users">
          <div class="adm-card__ico">♙</div>
          <div>
            <strong>Users &amp; roles</strong>
            <p>Manage account status, USER / OFFICER / ADMIN roles.</p>
          </div>
          <span class="adm-arr">↗</span>
        </RouterLink>
        <RouterLink class="adm-card" to="/admin/catalog">
          <div class="adm-card__ico">◒</div>
          <div>
            <strong>Categories &amp; locations</strong>
            <p>Maintain item categories and campus handover buildings.</p>
          </div>
          <span class="adm-arr">↗</span>
        </RouterLink>
        <RouterLink class="adm-card" to="/admin/audit-logs">
          <div class="adm-card__ico">⌖</div>
          <div>
            <strong>Audit logs</strong>
            <p>Inspect administrative and security actions.</p>
          </div>
          <span class="adm-arr">↗</span>
        </RouterLink>
      </div>
    </section>

    <!-- Back to public site -->
    <div class="adm-footer-link">
      <RouterLink to="/dashboard">← Back to my dashboard</RouterLink>
    </div>
  </div>
</template>

<style scoped>
.adm {
  padding: 36px 0 80px;
}

/* Header */
.adm-header {
  display: flex; justify-content: space-between;
  align-items: flex-start; flex-wrap: wrap; gap: 16px;
  padding-bottom: 26px; margin-bottom: 24px;
  border-bottom: 1px solid #e5e8de;
}
.adm-eyebrow {
  color: #829064; font: 500 10px 'DM Mono', monospace;
  letter-spacing: 1.2px; margin: 0 0 8px;
}
.adm-header h1 {
  color: #20332d; font: 700 30px Manrope, sans-serif;
  letter-spacing: -.8px; margin: 0 0 6px;
}
.adm-sub { color: #77817b; font-size: 13px; margin: 0; }
.adm-badges { display: flex; gap: 7px; flex-wrap: wrap; padding-top: 4px; }
.adm-role {
  padding: 5px 11px; border-radius: 999px;
  background: #e9ecdf; color: #315f4d;
  font: 700 10px 'DM Mono', monospace;
}

/* Stats */
.adm-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 12px; margin-bottom: 32px;
}
.adm-stat {
  padding: 20px 22px;
  background: #fff;
  border: 1px solid #e5e8de;
  border-radius: 10px;
  display: grid; gap: 6px;
}
.adm-stat--alert { border-left: 3px solid #315f4d; }
.adm-stat span {
  font: 700 30px Manrope, sans-serif;
  color: #315f4d; letter-spacing: -1px;
}
.adm-stat label { font-size: 12px; color: #77817b; }

/* Sections */
.adm-section { margin-bottom: 28px; }
.adm-section__label {
  font: 700 10px 'DM Mono', monospace;
  color: #829064; letter-spacing: 1px;
  text-transform: uppercase; margin-bottom: 12px;
}

/* Grid */
.adm-grid { display: grid; gap: 12px; }
.adm-grid--3 { grid-template-columns: repeat(3, 1fr); }

/* Cards */
.adm-card {
  position: relative;
  display: flex; align-items: flex-start; gap: 14px;
  padding: 20px 22px;
  background: #fff;
  border: 1px solid #e5e8de;
  border-radius: 10px;
  text-decoration: none;
  transition: transform .15s, border-color .15s, box-shadow .15s;
}
.adm-card:hover {
  transform: translateY(-2px);
  border-color: #bbc99e;
  box-shadow: 0 4px 16px #2a3d2a0d;
}
.adm-card--primary {
  background: #f7f9f4;
  border-color: #d0dac3;
}
.adm-card__ico {
  font-size: 18px; color: #819064;
  width: 36px; height: 36px;
  background: #eef1e7; border-radius: 8px;
  display: grid; place-items: center; flex-shrink: 0;
}
.adm-card strong {
  display: block; color: #314239;
  font: 700 14px Manrope, sans-serif; margin-bottom: 4px;
}
.adm-card p { font-size: 12px; color: #77817b; margin: 0; line-height: 1.5; }
.adm-arr { position: absolute; top: 16px; right: 18px; color: #bbc99e; }

/* Footer link */
.adm-footer-link { margin-top: 36px; }
.adm-footer-link a {
  font-size: 13px; font-weight: 600;
  color: #315f4d; text-decoration: none;
}
.adm-footer-link a:hover { text-decoration: underline; }

@media (max-width: 700px) {
  .adm-grid--3 { grid-template-columns: 1fr; }
  .adm { padding: 24px 0 60px; }
}
</style>
