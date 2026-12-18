<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import itemService from '../services/itemService'
import claimService from '../services/claimService'
import userService from '../services/userService'
import BduIcon from '../components/common/BduIcon.vue'

const auth = useAuthStore()
const loading = ref(true)
const stats = reactive({ items: '—', pending: '—', users: '—', logs: '—' })

const title = computed(() => (auth.isAdmin.value ? 'Admin Control Center' : 'Officer Workspace'))
const subtitle = computed(() =>
  auth.isAdmin.value
    ? 'Manage campus accounts, item categories, campus locations, and audit logs.'
    : 'Review ownership claims, document physical item handovers, and moderate reports.',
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
  const results = await Promise.allSettled(req)
  stats.items = count(results[0])
  stats.pending = count(results[1])
  if (auth.isAdmin.value) {
    stats.users = count(results[2])
    stats.logs = count(results[3])
  }
  loading.value = false
})
</script>

<template>
  <div class="adm">
    <!-- Banner -->
    <section class="adm-hero">
      <img src="/images/bdu-campus-hero.jpg" alt="Bahir Dar University campus" class="adm-hero__bg" />
      <div class="adm-hero__overlay"></div>

      <div class="adm-hero__inner">
        <div>
          <p class="adm-eyebrow">{{ auth.isAdmin.value ? 'BDU SYSTEM ADMINISTRATION' : 'BDU OFFICER PORTAL' }}</p>
          <h1>{{ title }}</h1>
          <p class="adm-sub">{{ subtitle }}</p>
          <div class="adm-badges">
            <span v-for="r in auth.roles.value" :key="r" class="adm-role">{{ r }}</span>
          </div>
        </div>
      </div>

      <div class="adm-ribbon" aria-hidden="true">
        <span>Together for a</span>
        <strong>Safe and Organized BDU</strong>
      </div>
    </section>

    <!-- Stats Strip -->
    <section class="adm-stats">
      <RouterLink to="/admin/items" class="adm-stat">
        <span class="adm-stat__ico"><BduIcon name="box" :size="18" /></span>
        <div>
          <strong>{{ loading ? '…' : stats.items }}</strong>
          <label>Total Item Reports</label>
        </div>
      </RouterLink>

      <RouterLink to="/admin/claims" class="adm-stat">
        <span class="adm-stat__ico adm-stat__ico--gold"><BduIcon name="clipboard" :size="18" /></span>
        <div>
          <strong>{{ loading ? '…' : stats.pending }}</strong>
          <label>Pending Claims</label>
        </div>
      </RouterLink>

      <RouterLink v-if="auth.isAdmin.value" to="/admin/users" class="adm-stat">
        <span class="adm-stat__ico"><BduIcon name="users" :size="18" /></span>
        <div>
          <strong>{{ loading ? '…' : stats.users }}</strong>
          <label>Registered Users</label>
        </div>
      </RouterLink>

      <RouterLink v-if="auth.isAdmin.value" to="/admin/audit-logs" class="adm-stat">
        <span class="adm-stat__ico"><BduIcon name="activity" :size="18" /></span>
        <div>
          <strong>{{ loading ? '…' : stats.logs }}</strong>
          <label>Audit Records</label>
        </div>
      </RouterLink>

      <RouterLink v-if="!auth.isAdmin.value" to="/admin/handovers" class="adm-stat">
        <span class="adm-stat__ico"><BduIcon name="handshake" :size="18" /></span>
        <div>
          <strong>Desk</strong>
          <label>Record Item Handover</label>
        </div>
      </RouterLink>
    </section>

    <!-- 2-Column Content -->
    <div class="adm-body-grid">
      <div class="adm-main-col">
        <!-- Operations -->
        <article class="adm-panel">
          <div class="adm-panel__head">
            <h2>Officer Operations &amp; Review</h2>
            <RouterLink to="/admin/claims">Open Claims Queue →</RouterLink>
          </div>

          <div class="adm-cards-grid">
            <RouterLink class="adm-card" to="/admin/claims">
              <div class="adm-card__ico"><BduIcon name="clipboard" :size="18" /></div>
              <div>
                <strong>Claims Review</strong>
                <p>Inspect ownership evidence and approve or reject submissions.</p>
              </div>
              <span class="adm-arr">→</span>
            </RouterLink>

            <RouterLink class="adm-card" to="/admin/handovers">
              <div class="adm-card__ico"><BduIcon name="handshake" :size="18" /></div>
              <div>
                <strong>Record Handovers</strong>
                <p>Log verified physical item releases for approved claims.</p>
              </div>
              <span class="adm-arr">→</span>
            </RouterLink>

            <RouterLink class="adm-card" to="/admin/items">
              <div class="adm-card__ico"><BduIcon name="box" :size="18" /></div>
              <div>
                <strong>Item Reports</strong>
                <p>Moderate and search all campus lost &amp; found listings.</p>
              </div>
              <span class="adm-arr">→</span>
            </RouterLink>
          </div>
        </article>

        <!-- Admin Modules -->
        <article v-if="auth.isAdmin.value" class="adm-panel">
          <div class="adm-panel__head">
            <h2>System Administration</h2>
            <RouterLink to="/admin/users">Manage Users →</RouterLink>
          </div>

          <div class="adm-cards-grid">
            <RouterLink class="adm-card" to="/admin/users">
              <div class="adm-card__ico"><BduIcon name="users" :size="18" /></div>
              <div>
                <strong>Users &amp; Roles</strong>
                <p>Manage account status and USER / OFFICER / ADMIN roles.</p>
              </div>
              <span class="adm-arr">→</span>
            </RouterLink>

            <RouterLink class="adm-card" to="/admin/catalog">
              <div class="adm-card__ico"><BduIcon name="layers" :size="18" /></div>
              <div>
                <strong>Categories &amp; Locations</strong>
                <p>Configure item categories and BDU campus handover offices.</p>
              </div>
              <span class="adm-arr">→</span>
            </RouterLink>

            <RouterLink class="adm-card" to="/admin/audit-logs">
              <div class="adm-card__ico"><BduIcon name="activity" :size="18" /></div>
              <div>
                <strong>Audit Logs</strong>
                <p>Inspect administrative and security activity records.</p>
              </div>
              <span class="adm-arr">→</span>
            </RouterLink>
          </div>
        </article>
      </div>

      <aside class="adm-side-col">
        <article class="office-card">
          <img src="/images/bdu-campus-gate.jpg" alt="Bahir Dar University campus gate" class="office-card__img" />
          <div class="office-card__body">
            <h3>BDU Handover Office</h3>
            <p>Computer Science Building, Room 102 · Polytechnic / Main Campus</p>
            <div class="office-links">
              <RouterLink to="/dashboard">← My Personal Dashboard</RouterLink>
              <RouterLink to="/found-items">Browse Found Items →</RouterLink>
              <RouterLink to="/lost-items">Browse Lost Items →</RouterLink>
            </div>
          </div>
        </article>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.adm {
  display: grid;
  gap: 22px;
}

/* Hero */
.adm-hero {
  position: relative;
  border-radius: 16px;
  overflow: hidden;
  background: #062d5c;
  color: #fff;
  box-shadow: var(--shadow-md);
}

.adm-hero__bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 45%;
}

.adm-hero__overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(95deg, rgba(5, 34, 74, 0.94) 0%, rgba(6, 45, 92, 0.84) 55%, rgba(6, 45, 92, 0.45) 100%);
}

.adm-hero__inner {
  position: relative;
  z-index: 2;
  padding: 28px 30px;
}

.adm-eyebrow {
  color: #f5bc1c;
  font: 700 10.5px 'DM Mono', monospace;
  letter-spacing: 1px;
  margin: 0 0 6px;
}

.adm-hero h1 {
  margin: 0 0 6px;
  font: 800 clamp(24px, 3vw, 32px) Manrope, sans-serif;
}

.adm-sub {
  margin: 0 0 14px;
  max-width: 560px;
  color: #dbe8f8;
  font-size: 13px;
  line-height: 1.55;
}

.adm-badges {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.adm-role {
  padding: 4px 11px;
  border-radius: 999px;
  background: #f5bc1c;
  color: #062d5c;
  font: 700 10px 'DM Mono', monospace;
}

.adm-ribbon {
  position: absolute;
  right: 0;
  bottom: 0;
  z-index: 2;
  padding: 18px 26px 12px 54px;
  background: linear-gradient(155deg, transparent 22%, #f5bc1c 22.5%, #f5bc1c 27%, #062f60 27.5%);
  color: #fff;
  text-align: right;
  line-height: 1.2;
}

.adm-ribbon span {
  display: block;
  font-size: 10.5px;
  color: #dbeafe;
  font-style: italic;
}

.adm-ribbon strong {
  font: 700 13px Manrope, sans-serif;
  font-style: italic;
}

/* Stats */
.adm-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  box-shadow: var(--shadow-sm);
  overflow: hidden;
}

.adm-stat {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 18px 20px;
  text-decoration: none;
  color: var(--ink);
  border-right: 1px solid var(--line);
  transition: background-color 0.15s;
}

.adm-stat:last-child {
  border-right: 0;
}

.adm-stat:hover {
  background: var(--surface-soft);
}

.adm-stat__ico {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: var(--bdu-blue);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 17px;
  flex-shrink: 0;
}

.adm-stat__ico--gold {
  background: #f5bc1c;
  color: #062d5c;
}

.adm-stat strong {
  display: block;
  font: 800 22px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .adm-stat strong {
  color: var(--ink);
}

.adm-stat label {
  font-size: 11.5px;
  color: var(--muted);
  cursor: pointer;
}

/* Body grid */
.adm-body-grid {
  display: grid;
  grid-template-columns: 1.4fr 0.7fr;
  gap: 20px;
  align-items: start;
}

.adm-main-col {
  display: grid;
  gap: 20px;
}

.adm-panel {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.adm-panel__head {
  background: linear-gradient(90deg, #062f60 0%, #0a468c 100%);
  color: #fff;
  padding: 13px 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.adm-panel__head h2 {
  margin: 0;
  font: 800 15.5px Manrope, sans-serif;
}

.adm-panel__head a {
  color: #f5bc1c;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}

.adm-cards-grid {
  padding: 16px;
  display: grid;
  gap: 10px;
}

.adm-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px;
  background: var(--surface-soft);
  border: 1px solid var(--line);
  border-radius: 11px;
  text-decoration: none;
  color: var(--ink);
  transition: transform 0.15s, border-color 0.15s;
}

.adm-card:hover {
  transform: translateX(3px);
  border-color: var(--bdu-blue);
}

.adm-card__ico {
  width: 38px;
  height: 38px;
  border-radius: 9px;
  background: var(--bdu-navy);
  color: #f5bc1c;
  display: grid;
  place-items: center;
  font-size: 17px;
  flex-shrink: 0;
}

.adm-card div {
  flex: 1;
}

.adm-card strong {
  display: block;
  font: 800 14px Manrope, sans-serif;
  color: var(--bdu-navy);
  margin-bottom: 2px;
}

:global(.dark-mode) .adm-card strong {
  color: var(--ink);
}

.adm-card p {
  margin: 0;
  font-size: 12px;
  color: var(--muted);
}

.adm-arr {
  color: var(--bdu-blue);
  font-weight: 800;
}

/* Office card */
.office-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 14px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
}

.office-card__img {
  width: 100%;
  height: 155px;
  object-fit: cover;
  display: block;
}

.office-card__body {
  padding: 18px;
}

.office-card h3 {
  margin: 0 0 6px;
  font: 800 16px Manrope, sans-serif;
  color: var(--bdu-navy);
}

:global(.dark-mode) .office-card h3 {
  color: var(--ink);
}

.office-card p {
  margin: 0 0 14px;
  font-size: 12.5px;
  color: var(--muted);
  line-height: 1.5;
}

.office-links {
  display: grid;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid var(--line);
}

.office-links a {
  color: var(--bdu-blue);
  font-size: 12.5px;
  font-weight: 700;
  text-decoration: none;
}

.office-links a:hover {
  text-decoration: underline;
}

@media (max-width: 1024px) {
  .adm-body-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 680px) {
  .adm-ribbon {
    display: none;
  }

  .adm-stat {
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }

  .adm-stat:last-child {
    border-bottom: 0;
  }
}
</style>
