<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import notificationService from '../../services/notificationService'
import BduIcon from './BduIcon.vue'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const menuOpen = ref(false)
const profileOpen = ref(false)
const browseOpen = ref(false)
const unreadCount = ref(0)
const activeHomeSection = ref('home')
let unreadTimer

const initials = computed(() => {
  const fullName = auth.user.value?.fullName || auth.user.value?.name || ''
  const parts = fullName.trim().split(/\s+/).filter(Boolean)
  if (parts.length >= 2) return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
  return fullName.slice(0, 2).toUpperCase() || 'U'
})
const profileName = computed(() => auth.user.value?.fullName || auth.user.value?.name || 'User')
const profileRole = computed(() => {
  const userType = auth.user.value?.userType || 'User'
  return userType.charAt(0).toUpperCase() + userType.slice(1).toLowerCase()
})
const isBrowseActive = computed(() => ['/found-items', '/lost-items'].some(path => route.path.startsWith(path)))

function updateActiveHomeSection() {
  if (route.path !== '/') {
    activeHomeSection.value = ''
    return
  }

  const activationLine = 142
  const sectionIds = ['about', 'how-it-works', 'faq']
  const activeSection = sectionIds
    .filter((id) => document.getElementById(id)?.getBoundingClientRect().top <= activationLine)
    .at(-1)
  activeHomeSection.value = activeSection || 'home'
}

async function loadUnread() {
  if (!auth.isAuthenticated.value) { unreadCount.value = 0; return }
  try { unreadCount.value = await notificationService.unreadCount() }
  catch { unreadCount.value = 0 }
}

function handleDocumentClick(event) {
  const target = event.target instanceof Element ? event.target : null
  if (!target?.closest('.profile-menu')) profileOpen.value = false
  if (!target?.closest('.browse-dropdown-wrap')) browseOpen.value = false
}

function refreshUnreadWhenVisible() {
  if (document.visibilityState === 'visible') loadUnread()
}

onMounted(() => {
  updateActiveHomeSection()
  window.addEventListener('scroll', updateActiveHomeSection, { passive: true })
  loadUnread()
  document.addEventListener('click', handleDocumentClick)
  document.addEventListener('visibilitychange', refreshUnreadWhenVisible)
  window.addEventListener('focus', loadUnread)
  window.addEventListener('campusfind:notifications-changed', loadUnread)
  unreadTimer = setInterval(loadUnread, 30000)
})
onBeforeUnmount(() => {
  clearInterval(unreadTimer)
  window.removeEventListener('scroll', updateActiveHomeSection)
  document.removeEventListener('click', handleDocumentClick)
  document.removeEventListener('visibilitychange', refreshUnreadWhenVisible)
  window.removeEventListener('focus', loadUnread)
  window.removeEventListener('campusfind:notifications-changed', loadUnread)
})
watch(() => auth.isAuthenticated.value, loadUnread)
watch(() => route.fullPath, async () => {
  await nextTick()
  updateActiveHomeSection()
})

function closeMenu() {
  menuOpen.value = false
  profileOpen.value = false
  browseOpen.value = false
}

async function logout() {
  closeMenu()
  try { await auth.logout() }
  catch { /* Local session state is cleared even if the API is unavailable. */ }
  await router.replace({ name: 'Login' })
}
</script>
<template>
  <header class="bdu-header">


    <!-- Main white navigation bar -->
    <div class="bdu-navbar">
      <div class="bdu-navbar__inner">
        <div class="bdu-brand-group">
          <RouterLink class="bdu-univ-brand" to="/" aria-label="Bahir Dar University Lost and Found Home" @click="closeMenu">
            <img :src="'/bdu-poly-logo.png'" alt="Bahir Dar University seal" class="bdu-seal-img" />
            <div class="bdu-univ-text">
                <span class="bdu-system-text">
              <strong>BDU Lost and Found</strong>
              <small>Management System</small>
            </span>

            </div>
          </RouterLink>


        </div>

        <button
          class="menu-toggle"
          type="button"
          :aria-expanded="menuOpen"
          aria-label="Toggle navigation"
          @click="menuOpen = !menuOpen"
        >
          <BduIcon :name="menuOpen ? 'close' : 'menu'" :size="18" />
        </button>

        <nav class="main-nav" :class="{ 'main-nav--open': menuOpen }" aria-label="Main navigation">
          <RouterLink
            to="/"
            class="nav-link"
            active-class="nav-route-match"
            exact-active-class="nav-route-match"
            :class="{ 'nav-pill--active': activeHomeSection === 'home' }"
            @click="closeMenu"
          >
            Home
          </RouterLink>

          <RouterLink
            to="/#about"
            class="nav-link"
            active-class="nav-route-match"
            exact-active-class="nav-route-match"
            :class="{ 'nav-pill--active': activeHomeSection === 'about' }"
            @click="closeMenu"
          >
            About
          </RouterLink>

          <RouterLink
            to="/#how-it-works"
            class="nav-link"
            active-class="nav-route-match"
            exact-active-class="nav-route-match"
            :class="{ 'nav-pill--active': activeHomeSection === 'how-it-works' }"
            @click="closeMenu"
          >
            How It Works
          </RouterLink>

          <div class="browse-dropdown-wrap">
            <button
              type="button"
              class="nav-link nav-dropdown-btn"
              :class="{ 'nav-pill--active': isBrowseActive }"
              :aria-expanded="browseOpen"
              @click.stop="browseOpen = !browseOpen"
            >
              Browse Items
            </button>
            <div v-if="browseOpen" class="browse-dropdown">
              <RouterLink to="/found-items" @click="closeMenu">
                <strong>Found Items</strong>
                <small>Search turned-in items &amp; claim</small>
              </RouterLink>
              <RouterLink to="/lost-items" @click="closeMenu">
                <strong>Lost Items</strong>
                <small>View active lost reports</small>
              </RouterLink>
            </div>
          </div>

          <RouterLink
            to="/#faq"
            class="nav-link"
            active-class="nav-route-match"
            exact-active-class="nav-route-match"
            :class="{ 'nav-pill--active': activeHomeSection === 'faq' }"
            @click="closeMenu"
          >
            FAQ
          </RouterLink>

          <RouterLink :to="{ name: 'Contact' }" class="nav-link" @click="closeMenu">
            Contact
          </RouterLink>

          <div class="nav-actions">
            <template v-if="auth.isAuthenticated.value">
              <RouterLink
                to="/report-item"
                class="btn-report"
                :class="{ 'nav-action--active': route.path.startsWith('/report-item') }"
                @click="closeMenu"
              >
                <BduIcon name="edit" :size="14" /> Report Item
              </RouterLink>
              <RouterLink
                to="/messages"
                class="nav-messages"
                :class="{ 'nav-action--active': route.path.startsWith('/messages') }"
                @click="closeMenu"
              >
                <BduIcon name="message" :size="16" /> Messages
              </RouterLink>

              <RouterLink
                to="/notifications"
                class="nav-bell"
                :class="{ 'nav-action--active': route.path.startsWith('/notifications') }"
                :aria-label="unreadCount > 0 ? `Notifications, ${unreadCount} unread` : 'Notifications'"
                :title="unreadCount > 0 ? `${unreadCount} unread notifications` : 'Notifications'"
                @click="closeMenu"
              >
                <BduIcon name="bell" :size="17" />
                <span v-if="unreadCount > 0" class="bell-dot" aria-live="polite">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
              </RouterLink>

              <RouterLink v-if="auth.isWorkspaceUser.value" to="/admin" class="nav-role-badge" @click="closeMenu">
                {{ auth.isAdmin.value ? 'Admin' : 'Officer' }}
              </RouterLink>

              <div class="profile-menu">
                <button
                  class="avatar-btn"
                  :class="{ 'avatar-btn--dashboard': route.name === 'Dashboard' }"
                  type="button"
                  @click.stop="profileOpen = !profileOpen"
                  :aria-expanded="profileOpen"
                >
                  <img
                    v-if="auth.user.value?.profileImageUrl"
                    class="avatar-btn__photo"
                    :src="auth.user.value.profileImageUrl"
                    alt=""
                  />
                  <span v-else class="avatar-btn__initials">{{ initials }}</span>
                  <span v-if="route.name === 'Dashboard'" class="profile-trigger__meta">
                    <strong>{{ profileName }}</strong>
                    <small>{{ profileRole }}</small>
                  </span>
                  <BduIcon
                    class="profile-trigger__chevron"
                    :class="{ 'profile-trigger__chevron--open': profileOpen }"
                    name="chevron-down"
                    :size="16"
                  />
                </button>
                <Transition name="drop">
                  <div v-if="profileOpen" class="profile-dropdown">
                    <RouterLink to="/dashboard" @click="closeMenu">
                      <span class="pd-icon"><BduIcon name="grid" :size="14" /></span> My Dashboard
                    </RouterLink>
                    <RouterLink to="/my-claims" @click="closeMenu">
                      <span class="pd-icon"><BduIcon name="clipboard" :size="14" /></span> My Claims
                    </RouterLink>
                    <RouterLink to="/my-reports" @click="closeMenu">
                      <span class="pd-icon"><BduIcon name="list" :size="14" /></span> My Reports
                    </RouterLink>
                    <RouterLink to="/messages" @click="closeMenu">
                      <span class="pd-icon"><BduIcon name="message" :size="14" /></span> Messages
                    </RouterLink>
                    <RouterLink to="/profile" @click="closeMenu">
                      <span class="pd-icon"><BduIcon name="user" :size="14" /></span> Profile &amp; Security
                    </RouterLink>
                    <RouterLink v-if="auth.isWorkspaceUser.value" to="/admin" @click="closeMenu">
                      <span class="pd-icon"><BduIcon name="shield" :size="14" /></span> {{ auth.isAdmin.value ? 'Admin Workspace' : 'Officer Workspace' }}
                    </RouterLink>
                    <div class="pd-sep"></div>
                    <button class="pd-logout" type="button" @click="logout">Log out</button>
                  </div>
                </Transition>
              </div>
            </template>

            <template v-else>
              <RouterLink class="btn-login" to="/login" @click="closeMenu">
                <BduIcon name="user" :size="14" /> Login
              </RouterLink>
            </template>
          </div>
        </nav>
      </div>
    </div>
  </header>
</template>

<style scoped>
.bdu-header {
  position: sticky;
  top: 0;
  z-index: 50;
  box-shadow: 0 3px 16px rgba(6, 45, 92, 0.08);
}

.nav-messages {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 9px 10px;
  border-radius: 7px;
  color: #e6effa;
  font-size: 12px;
  font-weight: 700;
  text-decoration: none;
}
.nav-messages:hover { color: var(--bdu-gold); background: rgba(255,255,255,.1); }
.nav-action--active {
  box-shadow: inset 0 -3px 0 var(--bdu-gold);
}
.btn-report.nav-action--active {
  box-shadow: inset 0 -3px 0 var(--bdu-navy);
}
/* Top utility bar */
.bdu-topbar {
  background: linear-gradient(90deg, #05254d 0%, #093a75 100%);
  color: #dbe8f8;
  font-size: 11px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
}

.bdu-topbar__inner {
  max-width: 1240px;
  width: calc(100% - 40px);
  min-height: 34px;
  margin: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.bdu-topbar__motto {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: #f4d36a;
  font-style: italic;
  font-weight: 600;
}

.bdu-topbar__right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.bdu-topbar__item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #e6effa;
  text-decoration: none;
  font-weight: 500;
}

.bdu-topbar__item:hover {
  color: #f5bc1c;
}

.bdu-topbar__sep {
  opacity: 0.35;
}

.bdu-topbar__socials {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-left: 6px;
}

.social-dot {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 10px;
  font-weight: 800;
  color: #fff;
  text-decoration: none;
}

.social-dot--fb { background: #1877f2; }
.social-dot--yt { background: #e62117; font-size: 8px; }
.social-dot--tg { background: #229ed9; font-size: 10px; }

/* Main white header */
.bdu-navbar {
  background: #062d5c;
  border-bottom: 1px solid rgba(255, 255, 255, 0.16);
}

.bdu-navbar__inner {
  max-width: 1240px;
  width: calc(100% - 40px);
  min-height: 70px;
  margin: auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.bdu-brand-group {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.bdu-univ-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: #fff;
}

.bdu-seal-img {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid #e1ebf7;
  flex-shrink: 0;
}

.bdu-univ-text {
  display: grid;
  line-height: 1.15;
}

.bdu-amharic {
  font-size: 11px;
  font-weight: 700;
  color: var(--bdu-blue);
}

.bdu-univ-text strong {
  font: 800 13px Manrope, sans-serif;
  letter-spacing: -0.02em;
}

.bdu-brand-divider {
  width: 1px;
  height: 32px;
  background: var(--line);
}

.bdu-system-brand {
  display: flex;
  align-items: center;
  gap: 9px;
  text-decoration: none;
  color: var(--bdu-navy);
}

.bdu-system-icon {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: #eaf2fb;
  flex-shrink: 0;
}

.bdu-system-text {
  display: grid;
  line-height: 1.15;
}

.bdu-system-text strong {
  font: 800 13px Manrope, sans-serif;
  color: #fff;
}

.bdu-system-text small {
  font-size: 11px;
  font-weight: 600;
  color: rgba(255, 255, 255, 0.78);
}

/* Nav links */
.main-nav {
  display: flex;
  align-items: center;
  gap: 6px;
}

.nav-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 8px 11px;
  border-radius: 7px;
  border: 0;
  background: transparent;
  color: rgba(255, 255, 255, 0.92);
  text-decoration: none;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: background-color 0.16s, color 0.16s;
}

.nav-link:hover {
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
}

.nav-ico {
  font-size: 12px;
  color: #f5bc1c;
}

.nav-pill--active,
.nav-link.router-link-exact-active {
  background: var(--bdu-navy);
  color: #fff !important;
  box-shadow: inset 0 -3px 0 var(--bdu-gold);
}

.nav-pill--active .nav-ico,
.nav-link.router-link-exact-active .nav-ico {
  color: var(--bdu-gold);
}

/* Browse dropdown */
.browse-dropdown-wrap {
  position: relative;
}

.caret {
  font-size: 10px;
  opacity: 0.7;
}

.browse-dropdown {
  position: absolute;
  top: calc(100% + 8px);
  left: 0;
  min-width: 225px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 10px;
  box-shadow: var(--shadow-md);
  padding: 6px;
  display: grid;
  gap: 4px;
  z-index: 120;
}

.browse-dropdown a {
  display: grid;
  gap: 2px;
  padding: 10px 12px;
  border-radius: 7px;
  text-decoration: none;
  color: var(--ink);
}

.browse-dropdown a:hover {
  background: var(--surface-soft);
}

.browse-dropdown strong {
  font-size: 12.5px;
  color: var(--bdu-blue);
}

.browse-dropdown small {
  font-size: 11px;
  color: var(--muted);
}

/* Action buttons */
.nav-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: 6px;
}

.btn-login {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border-radius: 8px;
  background: #2e7d32;
  color: #fff;
  font-size: 12.5px;
  font-weight: 700;
  text-decoration: none;
  white-space: nowrap;
  transition: background-color 0.16s, transform 0.16s;
}

.btn-login:hover {
  background: #256b29;
  transform: translateY(-1px);
}

.btn-report {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 14px;
  border-radius: 8px;
  background: var(--bdu-gold);
  color: #0b2240;
  font-size: 12.5px;
  font-weight: 800;
  text-decoration: none;
  white-space: nowrap;
  box-shadow: 0 3px 10px rgba(245, 188, 28, 0.25);
  transition: background-color 0.16s, transform 0.16s;
}

.btn-report:hover {
  background: var(--bdu-gold-hover);
  transform: translateY(-1px);
}
.btn-report.router-link-exact-active {
  box-shadow: 0 0 0 3px rgba(245, 188, 28, 0.35), 0 3px 10px rgba(245, 188, 28, 0.25);
}
.nav-messages.router-link-exact-active {
  color: var(--bdu-gold);
  background: rgba(255, 255, 255, 0.12);
}

/* Authenticated controls */
.nav-bell {
  position: relative;
  display: inline-flex;
  align-items: center;
  padding: 7px;
  color: var(--ink);
  border-radius: 8px;
  background: var(--surface-soft);
}

.nav-bell:hover {
  color: var(--bdu-blue);
}
.nav-bell.router-link-exact-active {
  box-shadow: 0 0 0 2px var(--bdu-gold);
}

.bell-dot {
  position: absolute;
  top: -3px;
  right: -3px;
  min-width: 16px;
  height: 16px;
  border-radius: 999px;
  background: #d93025;
  color: #fff;
  font: 700 9px sans-serif;
  display: grid;
  place-items: center;
  padding: 0 4px;
}

.nav-role-badge {
  padding: 6px 11px;
  border-radius: 999px;
  background: #e6effa;
  color: var(--bdu-navy);
  font: 700 11px 'DM Mono', monospace;
  text-decoration: none;
  letter-spacing: 0.4px;
}

.nav-role-badge:hover {
  background: #d5e5f8;
}

.profile-menu {
  position: relative;
}

.avatar-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  width: auto;
  height: 42px;
  padding: 4px 6px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: #fff;
  font: 700 11px Manrope, sans-serif;
  cursor: pointer;
}

.avatar-btn:hover {
  background: rgba(255, 255, 255, 0.1);
}

.avatar-btn__initials {
  display: grid;
  width: 34px;
  height: 34px;
  flex: 0 0 34px;
  place-items: center;
  border: 2px solid var(--bdu-gold);
  border-radius: 50%;
  background: var(--bdu-navy);
  color: #fff;
  font: 700 11px Manrope, sans-serif;
}

.avatar-btn--dashboard {
  gap: 9px;
  text-align: left;
}

.avatar-btn--dashboard:hover {
  background: rgba(255, 255, 255, 0.1);
}

.avatar-btn--dashboard .avatar-btn__initials {
  display: grid;
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  place-items: center;
  border: 2px solid var(--bdu-gold);
  border-radius: 50%;
  background: var(--bdu-navy);
  color: #fff;
  font: 700 11px Manrope, sans-serif;
}

.avatar-btn__photo {
  width: 34px;
  height: 34px;
  flex: 0 0 34px;
  border: 2px solid var(--bdu-gold);
  border-radius: 50%;
  object-fit: cover;
}

.avatar-btn--dashboard .avatar-btn__photo {
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  border: 2px solid var(--bdu-gold);
}

.profile-trigger__meta {
  display: grid;
  gap: 2px;
  min-width: 0;
}

.profile-trigger__meta strong {
  max-width: 125px;
  overflow: hidden;
  color: #fff;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-trigger__meta small {
  color: rgba(255, 255, 255, 0.78);
  font-size: 10px;
}

.profile-trigger__chevron {
  flex: 0 0 auto;
  margin-left: 3px;
  color: #fff;
  transition: transform 0.16s ease;
}

.profile-trigger__chevron--open {
  transform: rotate(180deg);
}

.profile-dropdown {
  position: absolute;
  top: calc(100% + 9px);
  right: 0;
  min-width: 205px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 10px;
  box-shadow: var(--shadow-md);
  overflow: hidden;
  z-index: 200;
}

.profile-dropdown a {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 16px;
  font-size: 13px;
  color: var(--ink);
  text-decoration: none;
}

.profile-dropdown a:hover {
  background: var(--surface-soft);
}

.pd-icon {
  color: var(--bdu-blue);
  font-size: 14px;
  width: 16px;
  text-align: center;
}

.pd-sep {
  height: 1px;
  background: var(--line);
  margin: 3px 0;
}

.pd-logout {
  display: block;
  width: 100%;
  padding: 11px 16px;
  text-align: left;
  border: 0;
  background: transparent;
  font-size: 13px;
  font-weight: 700;
  color: #b42318;
  cursor: pointer;
}

.pd-logout:hover {
  background: #fef3f2;
}

.menu-toggle {
  display: none;
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.12);
  color: #fff;
  width: 38px;
  height: 38px;
  font-size: 18px;
  cursor: pointer;
}

.drop-enter-active,
.drop-leave-active {
  transition: opacity 0.12s, transform 0.12s;
}

.drop-enter-from,
.drop-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

@media (max-width: 1080px) {
  .bdu-brand-divider,
  .bdu-system-brand {
    display: none;
  }
}

@media (max-width: 880px) {
  .menu-toggle {
    display: grid;
    place-items: center;
  }

  .main-nav {
    display: none;
    position: absolute;
    top: 100%;
    left: 0;
    right: 0;
    background: var(--surface);
    padding: 14px 20px 20px;
    border-bottom: 1px solid var(--line);
    box-shadow: var(--shadow-md);
    flex-direction: column;
    align-items: stretch;
    gap: 4px;
  }

  .main-nav .nav-link {
    color: var(--ink);
  }

  .main-nav .nav-link:hover {
    background: var(--surface-soft);
    color: var(--bdu-blue);
  }

  .main-nav .nav-ico {
    color: var(--bdu-sky);
  }

  .main-nav--open {
    display: flex;
  }

  .nav-link {
    justify-content: flex-start;
    padding: 11px 12px;
  }

  .browse-dropdown {
    position: static;
    box-shadow: none;
    margin: 4px 0 4px 12px;
  }

  .nav-actions {
    margin: 8px 0 0;
    padding-top: 10px;
    border-top: 1px solid var(--line);
    flex-wrap: wrap;
  }

  .bdu-topbar__left {
    display: none;
  }

  .bdu-topbar__inner {
    justify-content: center;
  }
}

@media (max-width: 560px) {
  .bdu-hide-sm,
  .bdu-topbar__socials {
    display: none;
  }
}
</style>
