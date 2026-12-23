<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import dashboardService from '../services/dashboardService'
import StatsChart from '../components/charts/StatsChart.vue'
import StatCard from '../components/charts/StatCard.vue'

const auth = useAuthStore()
const loading = ref(true)
const stats = reactive({ items: '—', pending: '—', users: '—', logs: '—', itemsLabel: 'Item reports', pendingLabel: 'Pending claims', usersLabel: 'Registered users', logsLabel: 'Audit records' })
const adminSnapshot = ref(null)
const officerSnapshot = ref(null)
const loadError = ref('')

// SVG Icons
const icons = {
  users: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M17 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2M9 11a4 4 0 100-8 4 4 0 000 8zM23 21v-2a4 4 0 00-3-3.87M16 3.13a4 4 0 010 7.75" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
  items: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M21 16V8a2 2 0 00-1-1.73l-7-4a2 2 0 00-2 0l-7 4A2 2 0 003 8v8a2 2 0 001 1.73l7 4a2 2 0 002 0l7-4A2 2 0 0021 16z" stroke="currentColor" stroke-width="2"/><polyline points="3.27 6.96 12 12.01 20.73 6.96" stroke="currentColor" stroke-width="2"/><line x1="12" y1="22.08" x2="12" y2="12" stroke="currentColor" stroke-width="2"/></svg>`,
  claims: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8l-6-6z" stroke="currentColor" stroke-width="2"/><polyline points="14 2 14 8 20 8" stroke="currentColor" stroke-width="2"/><line x1="16" y1="13" x2="8" y2="13" stroke="currentColor" stroke-width="2"/><line x1="16" y1="17" x2="8" y2="17" stroke="currentColor" stroke-width="2"/><line x1="10" y1="9" x2="8" y2="9" stroke="currentColor" stroke-width="2"/></svg>`,
  activity: `<svg viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg"><polyline points="22 12 18 12 15 21 9 3 6 12 2 12" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/></svg>`
}

// Chart data
const itemsChartData = computed(() => {
  if (!adminSnapshot.value) return { labels: [], data: [] }
  const overview = adminSnapshot.value.overview || {}
  return {
    labels: ['Lost Reports', 'Found Reports', 'In Office', 'Completed'],
    data: [
      overview.lostReports || 0,
      overview.foundReports || 0,
      overview.itemsInOffice || 0,
      overview.completedHandovers || 0
    ],
    colors: ['#2563eb', '#059669', '#d97706', '#6b7280']
  }
})

const claimsChartData = computed(() => {
  if (!adminSnapshot.value) return { labels: [], data: [] }
  const overview = adminSnapshot.value.overview || {}
  return {
    labels: ['Pending', 'Under Review', 'Approved', 'Rejected'],
    data: [
      overview.pendingClaims || 0,
      overview.claimsUnderReview || 0,
      overview.approvedClaims || 0,
      overview.rejectedClaims || 0
    ],
    colors: ['#d97706', '#2563eb', '#059669', '#dc2626']
  }
})

const usersChartData = computed(() => {
  if (!adminSnapshot.value) return { labels: [], data: [] }
  const overview = adminSnapshot.value.overview || {}
  return {
    labels: ['Active Users', 'Locked Users', 'Officers', 'Admins'],
    data: [
      overview.activeUsers || 0,
      overview.lockedUsers || 0,
      overview.totalOfficers || 0,
      1 // Admins count - could be enhanced
    ],
    colors: ['#059669', '#dc2626', '#2563eb', '#d97706']
  }
})

const adminMetrics = computed(() => {
  const overview = adminSnapshot.value?.overview || {}
  return [
    ['Active accounts', overview.activeUsers],
    ['Locked accounts', overview.lockedUsers],
    ['Officers', overview.totalOfficers],
    ['Lost reports', overview.lostReports],
    ['Found reports', overview.foundReports],
    ['Found reports awaiting review', overview.foundReportsAwaitingReview],
    ['Items awaiting office receipt', overview.itemsAwaitingOfficeReceipt],
    ['Items in office custody', overview.itemsInOffice],
    ['Assigned claims', overview.assignedClaims],
    ['Claims under review', overview.claimsUnderReview],
    ['Claims awaiting more information', overview.claimsAwaitingAdditionalInformation],
    ['Approved claims', overview.approvedClaims],
    ['Rejected claims', overview.rejectedClaims],
    ['Completed handovers', overview.completedHandovers],
  ]
})

const title = computed(() => auth.isAdmin.value ? 'Admin workspace' : 'Officer workspace')
const subtitle = computed(() =>
  auth.isAdmin.value
    ? 'Manage accounts and catalogs, and review operational activity across campus.'
    : 'Verify ownership claims, record item handovers, and manage item reports.'
)

onMounted(async () => {
  try {
    if (auth.isAdmin.value) {
      adminSnapshot.value = await dashboardService.admin()
      const overview = adminSnapshot.value?.overview || {}
      stats.items = overview.totalItemReports ?? '—'
      stats.pending = overview.pendingClaims ?? '—'
      stats.users = overview.totalUsers ?? '—'
      stats.logs = adminSnapshot.value?.recentActivities?.length ?? '—'
      stats.itemsLabel = 'All item reports'
      stats.pendingLabel = 'Pending claims'
      stats.usersLabel = 'Registered users'
      stats.logsLabel = 'Recent audit records'
    } else {
      officerSnapshot.value = await dashboardService.officer()
      stats.items = officerSnapshot.value?.itemsInOffice ?? '—'
      stats.pending = officerSnapshot.value?.unassignedPendingClaims ?? '—'
      stats.users = officerSnapshot.value?.myAssignedClaims ?? '—'
      stats.logs = officerSnapshot.value?.approvedClaimsAwaitingCollectionCount ?? '—'
      stats.itemsLabel = 'Items in office custody'
      stats.pendingLabel = 'Unassigned claims'
      stats.usersLabel = 'My assigned claims'
      stats.logsLabel = 'Awaiting collection'
    }
  } catch (error) {
    loadError.value = error.message
  } finally {
    loading.value = false
  }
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

    <!-- Stats Cards with Natural Colors -->
    <div class="stats-grid">
      <StatCard 
        :label="stats.itemsLabel"
        :value="loading ? '…' : stats.items"
        :icon="icons.items"
        color="blue"
      />
      <StatCard 
        :label="stats.pendingLabel"
        :value="loading ? '…' : stats.pending"
        :icon="icons.claims"
        color="gold"
      />
      <StatCard 
        v-if="auth.isAdmin.value"
        :label="stats.usersLabel"
        :value="loading ? '…' : stats.users"
        :icon="icons.users"
        color="green"
      />
      <StatCard 
        v-if="auth.isAdmin.value"
        :label="stats.logsLabel"
        :value="loading ? '…' : stats.logs"
        :icon="icons.activity"
        color="red"
      />
    </div>

    <!-- Charts Section (Admin Only) -->
    <section v-if="auth.isAdmin.value && adminSnapshot && !loading" class="charts-section">
      <div class="charts-grid">
        <StatsChart
          type="bar"
          title="Items Overview"
          :labels="itemsChartData.labels"
          :data="itemsChartData.data"
          :colors="itemsChartData.colors"
          :height="280"
        />
        <StatsChart
          type="doughnut"
          title="Claims Status Distribution"
          :labels="claimsChartData.labels"
          :data="claimsChartData.data"
          :colors="claimsChartData.colors"
          :height="280"
        />
        <StatsChart
          type="bar"
          title="User Accounts"
          :labels="usersChartData.labels"
          :data="usersChartData.data"
          :colors="usersChartData.colors"
          :height="280"
        />
      </div>
    </section>

    <p v-if="loadError" class="load-error" role="alert">{{ loadError }}</p>

    <!-- Officer modules -->
    <section v-if="auth.isOfficer.value" class="adm-section">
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

    <section v-if="auth.isAdmin.value && adminSnapshot" class="adm-section">
      <div class="adm-section__label">Operational oversight · read only</div>
      <div class="oversight-grid">
        <article class="oversight-card">
          <h2>Officer activity</h2>
          <p v-if="!adminSnapshot.officers?.length" class="empty-note">No officers to report.</p>
          <ul v-else>
            <li v-for="officer in adminSnapshot.officers" :key="officer.officerPublicId">
              <strong>{{ officer.officerName }}</strong>
              <span>{{ officer.accountStatus }}</span>
              <small>{{ officer.claimsReviewed }} claims reviewed · {{ officer.itemsReceived }} items received · {{ officer.handoversCompleted }} handovers · {{ officer.outstandingAssignedClaims }} open claims</small>
            </li>
          </ul>
        </article>
        <article class="oversight-card">
          <h2>Found reports awaiting review</h2>
          <ul v-if="adminSnapshot.foundReportsAwaitingReview?.length">
            <li v-for="report in adminSnapshot.foundReportsAwaitingReview" :key="report.publicId">
              <strong>{{ report.itemName }}</strong><small>{{ report.createdAt }} · {{ report.reporterName || 'Reporter' }}</small>
            </li>
          </ul>
          <p v-else class="empty-note">No reports are waiting for review.</p>
        </article>
        <article class="oversight-card">
          <h2>Items awaiting office receipt</h2>
          <ul v-if="adminSnapshot.foundReportsAwaitingReceipt?.length">
            <li v-for="report in adminSnapshot.foundReportsAwaitingReceipt" :key="report.publicId">
              <strong>{{ report.itemName }}</strong><small>{{ report.buildingName || 'Location not provided' }}</small>
            </li>
          </ul>
          <p v-else class="empty-note">No items are waiting for receipt.</p>
        </article>
        <article class="oversight-card">
          <h2>Claims awaiting assignment</h2>
          <ul v-if="adminSnapshot.claimsAwaitingAssignment?.length">
            <li v-for="claim in adminSnapshot.claimsAwaitingAssignment" :key="claim.publicId">
              <strong>{{ claim.itemName }}</strong><small>{{ claim.claimantName }} · {{ claim.createdAt }}</small>
            </li>
          </ul>
          <p v-else class="empty-note">All pending claims are assigned.</p>
        </article>
        <article class="oversight-card">
          <h2>Assigned claims</h2>
          <ul v-if="adminSnapshot.assignedClaims?.length">
            <li v-for="claim in adminSnapshot.assignedClaims" :key="claim.publicId">
              <strong>{{ claim.itemName }}</strong><small>{{ claim.assignedOfficerName || 'Officer' }} · {{ claim.status }}</small>
            </li>
          </ul>
          <p v-else class="empty-note">No open claims are assigned.</p>
        </article>
        <article class="oversight-card">
          <h2>Recent handovers</h2>
          <ul v-if="adminSnapshot.recentHandovers?.length">
            <li v-for="handover in adminSnapshot.recentHandovers" :key="handover.publicId">
              <strong>{{ handover.handoverType }} · {{ handover.itemName }}</strong><small>{{ handover.officerName }} · {{ handover.handoverDate }}</small>
            </li>
          </ul>
          <p v-else class="empty-note">No handovers have been recorded.</p>
        </article>
        <article class="oversight-card">
          <h2>Recent activity</h2>
          <ul v-if="adminSnapshot.recentActivities?.length">
            <li v-for="activity in adminSnapshot.recentActivities" :key="activity.publicId">
              <strong>{{ activity.action }}</strong><small>{{ activity.actorEmail || 'System' }} · {{ activity.createdAt }}</small>
            </li>
          </ul>
          <p v-else class="empty-note">No recent activities are available.</p>
        </article>
      </div>
    </section>

    <section v-if="auth.isOfficer.value && officerSnapshot" class="adm-section">
      <div class="adm-section__label">My tasks</div>
      <div class="oversight-grid">
        <article class="oversight-card">
          <h2>Found reports awaiting review</h2>
          <ul><li v-for="item in officerSnapshot.reviewQueue" :key="item.publicId"><strong>{{ item.itemName }}</strong><small>{{ item.reporterName }} · {{ item.createdAt }}</small></li></ul>
        </article>
        <article class="oversight-card">
          <h2>Items awaiting receipt</h2>
          <ul><li v-for="item in officerSnapshot.receiptQueue" :key="item.publicId"><strong>{{ item.itemName }}</strong><small>{{ item.buildingName || 'Location not provided' }}</small></li></ul>
        </article>
        <article class="oversight-card">
          <h2>Unassigned claims</h2>
          <ul><li v-for="claim in officerSnapshot.unassignedClaims" :key="claim.publicId"><strong>{{ claim.itemName }}</strong><small>{{ claim.claimantName }} · {{ claim.createdAt }}</small></li></ul>
        </article>
        <article class="oversight-card">
          <h2>My assigned claims</h2>
          <ul><li v-for="claim in officerSnapshot.assignedClaims" :key="claim.publicId"><strong>{{ claim.itemName }}</strong><small>{{ claim.status }} · {{ claim.claimantName }}</small></li></ul>
        </article>
        <article class="oversight-card">
          <h2>Waiting for additional information</h2>
          <ul><li v-for="claim in officerSnapshot.additionalInformationClaims" :key="claim.publicId"><strong>{{ claim.itemName }}</strong><small>{{ claim.claimantName }} · {{ claim.createdAt }}</small></li></ul>
        </article>
        <article class="oversight-card">
          <h2>Approved claims awaiting collection</h2>
          <ul><li v-for="claim in officerSnapshot.approvedClaimsAwaitingCollection" :key="claim.publicId"><strong>{{ claim.itemName }}</strong><small>{{ claim.claimantName }} · {{ claim.createdAt }}</small></li></ul>
        </article>
        <article class="oversight-card">
          <h2>Completed handovers</h2>
          <ul><li v-for="handover in officerSnapshot.recentHandovers" :key="handover.publicId"><strong>{{ handover.handoverType }} · {{ handover.itemName }}</strong><small>{{ handover.handoverDate }}</small></li></ul>
        </article>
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
.load-error { margin:0 0 18px; color:#a44337; font-size:13px; }
.oversight-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(240px,1fr)); gap:12px; }
.oversight-card { padding:16px; border:1px solid #dbe4f0; border-radius:9px; background:#fff; }
.oversight-card h2 { margin:0 0 12px; color:#0f2744; font:700 15px Manrope,sans-serif; }
.oversight-card ul { display:grid; gap:10px; margin:0; padding:0; list-style:none; }
.oversight-card li { display:grid; gap:3px; padding-bottom:9px; border-bottom:1px solid #eef3fa; color:#5a6e85; font-size:12px; }
.oversight-card li:last-child { padding-bottom:0; border-bottom:0; }
.oversight-card li strong { color:#1a3555; }
.oversight-card li small { color:#64788e; font-size:10px; }
.empty-note { margin:0; color:#64788e; font-size:12px; }
.adm {
  padding: 36px 0 80px;
  max-width: 1400px;
  margin: 0 auto;
}

/* Header */
.adm-header {
  display: flex; justify-content: space-between;
  align-items: flex-start; flex-wrap: wrap; gap: 16px;
  padding-bottom: 26px; margin-bottom: 24px;
  border-bottom: 1px solid #dbe4f0;
}
.adm-eyebrow {
  color: #1672c6; font: 500 10px 'DM Mono', monospace;
  letter-spacing: 1.2px; margin: 0 0 8px;
}
.adm-header h1 {
  color: #0f2744; font: 700 30px Manrope, sans-serif;
  letter-spacing: -.8px; margin: 0 0 6px;
}
.adm-sub { color: #5a6e85; font-size: 13px; margin: 0; }
.adm-badges { display: flex; gap: 7px; flex-wrap: wrap; padding-top: 4px; }
.adm-role {
  padding: 5px 11px; border-radius: 999px;
  background: #e8f1fb; color: #0a468c;
  font: 700 10px 'DM Mono', monospace;
}

/* Stats Grid with Natural Colors */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 16px;
  margin-bottom: 32px;
}

/* Charts Section */
.charts-section {
  margin-bottom: 32px;
}

.charts-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: 20px;
  margin-bottom: 24px;
}

@media (max-width: 1024px) {
  .charts-grid {
    grid-template-columns: 1fr;
  }
}

/* Sections */
.adm-section { margin-bottom: 28px; }
.adm-section__label {
  font: 700 10px 'DM Mono', monospace;
  color: #1672c6; letter-spacing: 1px;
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
  border: 1px solid #dbe4f0;
  border-radius: 10px;
  text-decoration: none;
  transition: transform .15s, border-color .15s, box-shadow .15s;
}
.adm-card:hover {
  transform: translateY(-2px);
  border-color: #a9c8e8;
  box-shadow: 0 4px 16px #2a3d2a0d;
}
.adm-card--primary {
  background: #f7f9f4;
  border-color: #d0dac3;
}
.adm-card__ico {
  font-size: 18px; color: #1672c6;
  width: 36px; height: 36px;
  background: #eef1e7; border-radius: 8px;
  display: grid; place-items: center; flex-shrink: 0;
}
.adm-card strong {
  display: block; color: #173b63;
  font: 700 14px Manrope, sans-serif; margin-bottom: 4px;
}
.adm-card p { font-size: 12px; color: #5a6e85; margin: 0; line-height: 1.5; }
.adm-arr { position: absolute; top: 16px; right: 18px; color: #a9c8e8; }

/* Footer link */
.adm-footer-link { margin-top: 36px; }
.adm-footer-link a {
  font-size: 13px; font-weight: 600;
  color: #0a468c; text-decoration: none;
}
.adm-footer-link a:hover { text-decoration: underline; }

@media (max-width: 700px) {
  .adm-grid--3 { grid-template-columns: 1fr; }
  .adm { padding: 24px 16px 60px; }
  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
