<script setup>
import { computed, ref } from 'vue'
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const menuOpen = ref(false)

const displayName = computed(() => auth.user.value?.fullName || auth.user.value?.name || 'CampusFind')
const roleBadge = computed(() => (auth.isAdmin.value ? 'ADMIN' : 'OFFICER'))
const initials = computed(() => {
  const parts = displayName.value.trim().split(/\s+/).filter(Boolean)
  if (parts.length >= 2) return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
  return displayName.value.slice(0, 2).toUpperCase() || 'CF'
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
        <span class="admin-brand__mark">C</span>
        <span>CampusFind <small>{{ roleBadge }}</small></span>
      </RouterLink>

      <button
        class="admin-menu-toggle"
        type="button"
        :aria-expanded="menuOpen"
        aria-label="Toggle workspace navigation"
        @click="menuOpen = !menuOpen"
      >
        ☰
      </button>

      <div class="admin-header__links">
        <RouterLink class="admin-header__home" to="/dashboard">
          My dashboard
        </RouterLink>
        <RouterLink class="admin-header__home" to="/">
          Public site ↗
        </RouterLink>
      </div>
    </header>

    <div class="admin-layout">
      <aside
        class="admin-sidebar"
        :class="{ 'admin-sidebar--open': menuOpen }"
      >
        <p class="admin-sidebar__label">OFFICER &amp; ADMIN WORKSPACE</p>

        <nav aria-label="Workspace navigation">
          <RouterLink
            to="/admin"
            exact-active-class="admin-link--active"
            @click="closeMenu"
          >
            <span>▦</span> Overview
          </RouterLink>

          <RouterLink to="/admin/items" @click="closeMenu">
            <span>◇</span> Item reports
          </RouterLink>

          <RouterLink to="/admin/claims" @click="closeMenu">
            <span>▤</span> Claims review
          </RouterLink>

          <RouterLink to="/admin/handovers" @click="closeMenu">
            <span>✦</span> Handovers
          </RouterLink>

          <template v-if="auth.isAdmin.value">
            <p class="admin-sidebar__section">ADMINISTRATION</p>

            <RouterLink to="/admin/users" @click="closeMenu">
              <span>♙</span> Users &amp; roles
            </RouterLink>

            <RouterLink to="/admin/catalog" @click="closeMenu">
              <span>◒</span> Categories &amp; locations
            </RouterLink>

            <RouterLink to="/admin/audit-logs" @click="closeMenu">
              <span>⌖</span> Audit logs
            </RouterLink>
          </template>
        </nav>

        <div class="admin-sidebar__bottom">
          <span class="admin-avatar">{{ initials }}</span>
          <div class="admin-user-meta">
            <strong>{{ displayName }}</strong>
            <small>{{ roleBadge }}</small>
          </div>
          <button class="admin-logout" type="button" @click="logout">
            Log out
          </button>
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
  min-height: 100vh;
  background: #f6f7f3;
  color: #20332d;
}

.admin-header {
  height: 68px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  border-bottom: 1px solid #e6e8e0;
  background: #fff;
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #20332d;
  font: 700 15px Manrope, sans-serif;
  text-decoration: none;
}

.admin-brand__mark {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 8px;
  background: #315f4d;
  color: #fff;
}

.admin-brand small {
  margin-left: 8px;
  padding: 3px 7px;
  border-radius: 4px;
  background: #edf1e6;
  color: #315f4d;
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}

.admin-header__links {
  display: flex;
  align-items: center;
  gap: 18px;
}

.admin-header__home {
  color: #315f4d;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}

.admin-layout {
  display: grid;
  grid-template-columns: 245px minmax(0, 1fr);
  min-height: calc(100vh - 68px);
}

.admin-sidebar {
  display: flex;
  flex-direction: column;
  padding: 25px 14px 16px;
  border-right: 1px solid #e6e8e0;
  background: #fff;
}

.admin-sidebar__label,
.admin-sidebar__section {
  margin: 0 12px 10px;
  color: #96a097;
  font: 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}

.admin-sidebar__section {
  margin-top: 18px;
}

.admin-sidebar nav {
  display: grid;
  gap: 4px;
}

.admin-sidebar nav a {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 12px;
  border-radius: 5px;
  color: #66736b;
  font-size: 13px;
  text-decoration: none;
}

.admin-sidebar nav a span {
  width: 17px;
  color: #89966f;
  text-align: center;
  font-size: 16px;
}

.admin-sidebar nav a:hover,
.admin-sidebar nav a.router-link-active,
.admin-sidebar nav a.admin-link--active {
  background: #edf1e6;
  color: #315f4d;
  font-weight: 700;
}

.admin-sidebar__bottom {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: auto;
  padding: 15px 8px 2px;
  border-top: 1px solid #eef0ea;
}

.admin-avatar {
  display: grid;
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 50%;
  background: #e5ead7;
  color: #315f4d;
  font-size: 10px;
  font-weight: 700;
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
  color: #20332d;
}

.admin-user-meta small {
  font-size: 10px;
  color: #7c877e;
}

.admin-logout {
  border: 0;
  background: transparent;
  color: #a44337;
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
}

.admin-content {
  padding: 32px 36px 56px;
  min-width: 0;
}

.admin-menu-toggle {
  display: none;
  border: 0;
  background: transparent;
  color: #20332d;
  font-size: 22px;
  cursor: pointer;
}

@media (max-width: 820px) {
  .admin-layout {
    grid-template-columns: 1fr;
  }

  .admin-menu-toggle {
    display: block;
  }

  .admin-header__links {
    display: none;
  }

  .admin-sidebar {
    display: none;
    border-right: 0;
    border-bottom: 1px solid #e6e8e0;
  }

  .admin-sidebar--open {
    display: flex;
  }

  .admin-content {
    padding: 24px 20px 44px;
  }
}
</style>
