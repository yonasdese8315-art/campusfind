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
  try {
    await auth.logout()
  } catch {
    // The local token and user state are cleared even if the API cannot be reached.
  }
  await router.replace({ name: 'Login' })
}
</script>

<template>
  <div class="admin-shell">
    <header class="admin-header">
      <RouterLink class="admin-brand" to="/admin" @click="closeMenu">
        <img class="admin-brand__seal" :src="'/bdu-poly-logo.png'" alt="Bahir Dar University seal" />
        <span>BDU Lost &amp; Found <small>{{ roleBadge }}</small></span>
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

          <RouterLink to="/admin/support-messages" @click="closeMenu">
            <span>✉</span> Support inbox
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
  background: var(--paper);
  color: #0f2744;
}

.admin-header {
  height: 68px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  border-bottom: 1px solid #dbe4f0;
  background: #fff;
}

.admin-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #0f2744;
  font: 700 15px Manrope, sans-serif;
  text-decoration: none;
}

.admin-brand__mark {
  display: grid;
  width: 32px;
  height: 32px;
  place-items: center;
  border-radius: 8px;
  background: #0a468c;
  color: #fff;
}

.admin-brand small {
  margin-left: 8px;
  padding: 3px 7px;
  border-radius: 4px;
  background: #e8f1fb;
  color: #0a468c;
  font: 700 10px 'DM Mono', monospace;
  letter-spacing: 1px;
}

.admin-header__links {
  display: flex;
  align-items: center;
  gap: 18px;
}

.admin-header__home {
  color: #0a468c;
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
  border-right: 1px solid #dbe4f0;
  background: #fff;
}

.admin-sidebar__label,
.admin-sidebar__section {
  margin: 0 12px 10px;
  color: #788ba0;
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
  color: #5a6e85;
  font-size: 13px;
  text-decoration: none;
}

.admin-sidebar nav a span {
  width: 17px;
  color: #1672c6;
  text-align: center;
  font-size: 16px;
}

.admin-sidebar nav a:hover,
.admin-sidebar nav a.router-link-active,
.admin-sidebar nav a.admin-link--active {
  background: #e8f1fb;
  color: #0a468c;
  font-weight: 700;
}

.admin-sidebar__bottom {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: auto;
  padding: 15px 8px 2px;
  border-top: 1px solid #eef3fa;
}

.admin-avatar {
  display: grid;
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  place-items: center;
  border-radius: 50%;
  background: #e8f1fb;
  color: #0a468c;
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
  color: #0f2744;
}

.admin-user-meta small {
  font-size: 10px;
  color: #64788e;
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
  color: #0f2744;
  font-size: 22px;
  cursor: pointer;
}

.admin-header {
  position: sticky;
  top: 0;
  z-index: 30;
  background: var(--bdu-navy);
  border-color: rgba(255,255,255,.16);
}
.admin-brand { color: #fff; }
.admin-brand__mark { display: none; }
.admin-brand__seal {
  width: 44px;
  height: 44px;
  padding: 3px;
  border: 2px solid var(--bdu-gold);
  border-radius: 50%;
  background: #fff;
  object-fit: cover;
}
.admin-brand small { background: var(--bdu-gold); color: var(--bdu-navy); }
.admin-header__home { color: #e6effa; }
.admin-header__home:hover { color: var(--bdu-gold); }
.admin-menu-toggle { color: #fff; }
.admin-sidebar {
  background: #0b2545;
  border-color: rgba(255,255,255,.12);
}
.admin-sidebar__label,
.admin-sidebar__section { color: #9ab3cf; }
.admin-sidebar nav a { color: #d5e1ef; border-radius: 8px; }
.admin-sidebar nav a span { color: #9ab3cf; }
.admin-sidebar nav a:hover,
.admin-sidebar nav a.router-link-active,
.admin-sidebar nav a.admin-link--active {
  background: rgba(255,255,255,.1);
  color: #fff;
  box-shadow: inset 3px 0 0 var(--bdu-gold);
}
.admin-sidebar nav a.router-link-active span,
.admin-sidebar nav a.admin-link--active span { color: var(--bdu-gold); }
.admin-sidebar__bottom { border-color: rgba(255,255,255,.14); }
.admin-avatar { background: var(--bdu-blue); border: 2px solid var(--bdu-gold); color: #fff; }
.admin-user-meta strong { color: #fff; }
.admin-user-meta small { color: #a8bdd4; }
.admin-content { background: var(--paper); }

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
    border-bottom: 1px solid #dbe4f0;
  }

  .admin-sidebar--open {
    display: flex;
  }

  .admin-content {
    padding: 24px 20px 44px;
  }
}
</style>
