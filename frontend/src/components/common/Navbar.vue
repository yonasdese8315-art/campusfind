<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import notificationService from '../../services/notificationService'

const auth = useAuthStore()
const router = useRouter()
const menuOpen = ref(false)
const profileOpen = ref(false)
const unreadCount = ref(0)

const initials = computed(() => {
  const full = auth.user.value?.fullName || auth.user.value?.name || ''
  const parts = full.trim().split(/\s+/).filter(Boolean)
  if (parts.length >= 2) return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
  return full.slice(0, 2).toUpperCase() || 'U'
})

async function loadUnread() {
  if (!auth.isAuthenticated.value) { unreadCount.value = 0; return }
  try {
    const res = await notificationService.list()
    const list = Array.isArray(res) ? res : res?.content || res?.notifications || []
    unreadCount.value = list.filter(n => !n.isRead && !n.read).length
  } catch { unreadCount.value = 0 }
}

onMounted(() => {
  loadUnread()
  document.addEventListener('click', e => {
    if (!e.target.closest('.profile-menu')) profileOpen.value = false
  })
})
watch(() => auth.isAuthenticated.value, loadUnread)

function closeMenu() { menuOpen.value = false; profileOpen.value = false }

async function logout() {
  closeMenu()
  await auth.logout()
  router.push('/login')
}
</script>

<template>
  <header class="site-header">
    <div class="site-header__inner">
      <RouterLink class="brand" to="/" aria-label="CampusFind home" @click="closeMenu">
        <span class="brand__mark">C</span>
        <span>campus<span class="brand__accent">find</span></span>
      </RouterLink>

      <button class="menu-toggle" type="button" :aria-expanded="menuOpen"
        aria-label="Toggle navigation" @click="menuOpen = !menuOpen">
        ☰
      </button>

      <nav class="main-nav" :class="{ 'main-nav--open': menuOpen }">
        <RouterLink to="/" exact-active-class="router-link-active" @click="closeMenu">Home</RouterLink>
        <RouterLink to="/lost-items" @click="closeMenu">Lost items</RouterLink>
        <RouterLink to="/found-items" @click="closeMenu">Found items</RouterLink>

        <template v-if="auth.isAuthenticated.value">
          <RouterLink to="/report-item" @click="closeMenu">Report item</RouterLink>

          <!-- Notification bell -->
          <RouterLink to="/notifications" class="nav-bell" aria-label="Notifications" @click="closeMenu">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor"
              stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/>
              <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
            </svg>
            <span v-if="unreadCount > 0" class="bell-dot">{{ unreadCount }}</span>
          </RouterLink>

          <!-- Officer / Admin badge -->
          <RouterLink v-if="auth.isOfficer.value" to="/admin" class="nav-role-badge" @click="closeMenu">
            {{ auth.isAdmin.value ? 'Admin' : 'Officer' }}
          </RouterLink>

          <!-- Avatar + dropdown -->
          <div class="profile-menu">
            <button class="avatar-btn" @click.stop="profileOpen = !profileOpen" :aria-expanded="profileOpen">
              {{ initials }}
            </button>
            <Transition name="drop">
              <div v-if="profileOpen" class="profile-dropdown">
                <RouterLink to="/dashboard" @click="closeMenu">
                  <span class="pd-icon">⊞</span> Dashboard
                </RouterLink>
                <RouterLink to="/my-claims" @click="closeMenu">
                  <span class="pd-icon">▤</span> My claims
                </RouterLink>
                <RouterLink to="/profile" @click="closeMenu">
                  <span class="pd-icon">♙</span> Profile &amp; security
                </RouterLink>
                <div class="pd-sep"></div>
                <button class="pd-logout" @click="logout">Log out</button>
              </div>
            </Transition>
          </div>
        </template>

        <template v-else>
          <RouterLink class="nav-login" to="/login" @click="closeMenu">Log in</RouterLink>
          <RouterLink class="button button--small" to="/register" @click="closeMenu">
            Join campusfind <span>↗</span>
          </RouterLink>
        </template>
      </nav>
    </div>
  </header>
</template>

<style scoped>
/* Bell */
.nav-bell {
  position: relative;
  display: inline-flex;
  align-items: center;
  padding: 5px;
  color: #59655e;
  border-radius: 6px;
}
.nav-bell:hover { color: #315f4d; background: #f0f2eb; }
.bell-dot {
  position: absolute;
  top: 1px; right: 1px;
  min-width: 15px; height: 15px;
  border-radius: 999px;
  background: #315f4d;
  color: #fff;
  font: 700 9px sans-serif;
  display: grid; place-items: center;
  padding: 0 3px;
}

/* Role badge */
.nav-role-badge {
  padding: 5px 11px;
  border-radius: 999px;
  background: #e9ecdf;
  color: #315f4d !important;
  font: 700 11px 'DM Mono', monospace;
  text-decoration: none;
  letter-spacing: .5px;
}
.nav-role-badge:hover { background: #dde3cf; }

/* Avatar */
.profile-menu { position: relative; }
.avatar-btn {
  width: 33px; height: 33px;
  border-radius: 50%;
  border: 2px solid #d4dbc8;
  background: #e5ead7;
  color: #315f4d;
  font: 700 11px Manrope, sans-serif;
  cursor: pointer;
  display: grid; place-items: center;
  transition: border-color .15s;
}
.avatar-btn:hover { border-color: #315f4d; }

/* Dropdown */
.profile-dropdown {
  position: absolute;
  top: calc(100% + 9px);
  right: 0;
  min-width: 185px;
  background: #fff;
  border: 1px solid #e3e6de;
  border-radius: 9px;
  box-shadow: 0 10px 30px #2a3d2a1a;
  overflow: hidden;
  z-index: 200;
}
.profile-dropdown a {
  display: flex; align-items: center; gap: 10px;
  padding: 11px 16px;
  font-size: 13px; color: #34453b;
  text-decoration: none;
}
.profile-dropdown a:hover { background: #f4f6ef; }
.pd-icon { color: #819064; font-size: 14px; width: 16px; text-align: center; }
.pd-sep { height: 1px; background: #eceee6; margin: 3px 0; }
.pd-logout {
  display: block; width: 100%;
  padding: 11px 16px; text-align: left;
  border: 0; background: transparent;
  font-size: 13px; font-weight: 600; color: #a44337;
  cursor: pointer;
}
.pd-logout:hover { background: #fdf4f3; }

/* Transition */
.drop-enter-active, .drop-leave-active { transition: opacity .12s, transform .12s; }
.drop-enter-from, .drop-leave-to { opacity: 0; transform: translateY(-6px); }

@media (max-width: 600px) {
  .main-nav { gap: 0; }
  .nav-role-badge { margin: 8px 0; width: fit-content; display: inline-block; }
  .profile-dropdown { position: fixed; top: auto; bottom: 0; left: 0; right: 0; border-radius: 14px 14px 0 0; min-width: unset; }
}
</style>
