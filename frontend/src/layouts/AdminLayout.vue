<script setup>
import { computed, ref } from 'vue'
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import BduIcon from '../components/common/BduIcon.vue'

const auth = useAuthStore()
const router = useRouter()
const menuOpen = ref(false)

const displayName = computed(() => auth.user.value?.fullName || auth.user.value?.name || 'BDU Officer')
const roleBadge = computed(() => (auth.isAdmin.value ? 'ADMIN' : 'OFFICER'))
const initials = computed(() => {
  const parts = displayName.value.trim().split(/\s+/).filter(Boolean)
  if (parts.length >= 2) return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
  return displayName.value.slice(0, 2).toUpperCase() || 'BD'
})

function closeMenu() {
  menuOpen.value = false
}

async function logout() {
  closeMenu()
  await auth.logout()
  await router.push('/login')
}
</script>

<template>
  <div class="admin-shell">
  
    <header class="admin-header">
      <RouterLink class="admin-brand" to="/admin" @click="closeMenu">
        <img src="/images/bdu-seal.jpg" alt="Bahir Dar University Seal" class="admin-brand__seal" />
        <div>
          <strong>BDU Lost and Found</strong>
          <small>{{ roleBadge }} WORKSPACE</small>
        </div>
      </RouterLink>

      <button
        class="admin-menu-toggle"
        type="button"
        :aria-expanded="menuOpen"
        aria-label="Toggle workspace navigation"
        @click="menuOpen = !menuOpen"
      >
        <BduIcon :name="menuOpen ? 'close' : 'menu'" :size="18" />
      </button>

      <div class="admin-header__links">
        <RouterLink class="admin-header__btn admin-header__btn--ghost" to="/dashboard">
          My Dashboard
        </RouterLink>
        <RouterLink class="admin-header__btn admin-header__btn--navy" to="/">
          Public Site ↗
        </RouterLink>
      </div>
    </header>

    <div class="admin-layout">
      <aside class="admin-sidebar" :class="{ 'admin-sidebar--open': menuOpen }">
        <p class="admin-sidebar__label">OFFICER &amp; ADMIN WORKSPACE</p>

        <nav aria-label="Workspace navigation">
          <RouterLink to="/admin" exact-active-class="admin-link--active" @click="closeMenu">
            <span><BduIcon name="grid" :size="15" /></span> Overview
          </RouterLink>

          <RouterLink to="/admin/items" @click="closeMenu">
            <span><BduIcon name="box" :size="15" /></span> Item Reports
          </RouterLink>

          <RouterLink to="/admin/claims" @click="closeMenu">
            <span><BduIcon name="clipboard" :size="15" /></span> Claims Review
          </RouterLink>

          <RouterLink to="/admin/handovers" @click="closeMenu">
            <span><BduIcon name="handshake" :size="15" /></span> Handovers
          </RouterLink>

          <template v-if="auth.isAdmin.value">
            <p class="admin-sidebar__section">ADMINISTRATION</p>

            <RouterLink to="/admin/users" @click="closeMenu">
              <span><BduIcon name="users" :size="15" /></span> Users &amp; Roles
            </RouterLink>

            <RouterLink to="/admin/catalog" @click="closeMenu">
              <span><BduIcon name="layers" :size="15" /></span> Categories &amp; Locations
            </RouterLink>

            <RouterLink to="/admin/audit-logs" @click="closeMenu">
              <span><BduIcon name="activity" :size="15" /></span> Audit Logs
            </RouterLink>
          </template>
        </nav>

        <div class="admin-sidebar__bottom">
          <span class="admin-avatar">{{ initials }}</span>
          <div class="admin-user-meta">
            <strong>{{ displayName }}</strong>
            <small>{{ roleBadge }}</small>
          </div>
          <button class="admin-logout" type="button" @click="logout">Log out</button>
        </div>
      </aside>

      <main id="admin-content" class="admin-content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<style scoped>
.admin-shell {
  --paper: #f1f5fb;
  --surface: #fff;
  --surface-soft: #eef3fa;
  --ink: #0f2744;
  --muted: #5a6e85;
  --text-subtle: #64788e;
  --line: #dbe4f0;
  --bdu-blue: #0a468c;
  --bdu-sky: #1672c6;
  --bdu-light: #e8f1fb;
  --shadow-sm: 0 4px 16px rgba(6, 45, 92, 0.06);
  --shadow-md: 0 12px 32px rgba(6, 45, 92, 0.12);
  min-height: 100vh;
  background: #f1f5fb;
  color: var(--ink);
}

.admin-topbar {
  background: linear-gradient(90deg, #05254d 0%, #093a75 100%);
  color: #dbe8f8;
  font-size: 11px;
  padding: 7px 28px;
}

.admin-topbar__inner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.admin-topbar__inner span:first-child {
  color: #f5bc1c;
  font-style: italic;
  font-weight: 600;
}

.admin-header {
  height: 70px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  border-bottom: 1px solid var(--line);
  background: #062d5c;
  box-shadow: 0 2px 10px rgba(6, 45, 92, 0.05);
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #fff;
  text-decoration: none;
}

:global(.dark-mode) .admin-brand {
  color: #fff;
}

.admin-brand__seal {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid var(--line);
}

.admin-brand strong {
  display: block;
  font: 800 15px Manrope, sans-serif;
  color: #fff;
}

.admin-brand small {
  display: inline-block;
  margin-top: 2px;
  padding: 2px 7px;
  border-radius: 4px;
  background: #e8f1fb;
  color: var(--bdu-blue);
  font: 700 9.5px 'DM Mono', monospace;
  letter-spacing: 0.8px;
}

.admin-header__links {
  display: flex;
  align-items: center;
  gap: 10px;
}

.admin-header__btn {
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}

.admin-header__btn--ghost {
  background: var(--surface-soft);
  color: var(--bdu-blue);
  border: 1px solid var(--line);
}

.admin-header__btn--navy {
  background: var(--bdu-navy);
  color: #fff;
}

.admin-layout {
  display: grid;
  grid-template-columns: 255px minmax(0, 1fr);
  min-height: calc(100vh - 102px);
}

.admin-sidebar {
  display: flex;
  flex-direction: column;
  padding: 22px 14px 16px;
  border-right: 1px solid var(--line);
  background: #062d5c;
}

.admin-sidebar__label,
.admin-sidebar__section {
  margin: 0 12px 10px;
  color: rgba(255, 255, 255, 0.72);
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}

.admin-sidebar__section {
  margin-top: 20px;
}

.admin-sidebar nav {
  display: grid;
  gap: 4px;
}

.admin-sidebar nav a {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 12px;
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.88);
  font-size: 13px;
  font-weight: 600;
  text-decoration: none;
  transition: background-color 0.15s, color 0.15s;
}

.admin-sidebar nav a span {
  width: 18px;
  color: rgba(255, 255, 255, 0.82);
  text-align: center;
  font-size: 15px;
}

.admin-sidebar nav a:hover {
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
}

.admin-sidebar nav a.router-link-active,
.admin-sidebar nav a.admin-link--active {
  background: var(--bdu-navy);
  color: #fff;
  font-weight: 700;
  box-shadow: inset 3px 0 0 var(--bdu-gold);
}

.admin-sidebar nav a.router-link-active span,
.admin-sidebar nav a.admin-link--active span {
  color: var(--bdu-gold);
}

.admin-sidebar__bottom {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: auto;
  padding: 15px 8px 2px;
  border-top: 1px solid var(--line);
}

.admin-avatar {
  display: grid;
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 50%;
  background: var(--bdu-navy);
  border: 2px solid var(--bdu-gold);
  color: #fff;
  font-size: 11px;
  font-weight: 800;
}

.admin-user-meta {
  min-width: 0;
  flex: 1;
}

.admin-user-meta strong,
.admin-user-meta small {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.admin-user-meta strong {
  font-size: 12px;
  color: var(--ink);
}

.admin-user-meta small {
  font-size: 10px;
  color: var(--muted);
}

.admin-logout {
  border: 0;
  background: transparent;
  color: #b42318;
  font-size: 11.5px;
  font-weight: 700;
  cursor: pointer;
}

.admin-content {
  padding: 28px 34px 56px;
  min-width: 0;
}

.admin-menu-toggle {
  display: none;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: var(--surface-soft);
  color: var(--ink);
  width: 38px;
  height: 38px;
  font-size: 18px;
  cursor: pointer;
}

@media (max-width: 860px) {
  .admin-layout {
    grid-template-columns: 1fr;
  }

  .admin-menu-toggle {
    display: grid;
    place-items: center;
  }

  .admin-header__links,
  .admin-topbar {
    display: none;
  }

  .admin-sidebar {
    display: none;
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }

  .admin-sidebar--open {
    display: flex;
  }

  .admin-content {
    padding: 22px 18px 44px;
  }
}
</style>
