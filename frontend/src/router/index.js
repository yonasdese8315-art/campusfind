import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('../views/HomeView.vue'),
      },
      {
        path: 'contact',
        name: 'Contact',
        component: () => import('../views/ContactView.vue'),
      },
      {
        path: 'login',
        name: 'Login',
        meta: { guestOnly: true },
        component: () => import('../views/LoginView.vue'),
      },
      {
        path: 'register',
        name: 'Register',
        meta: { guestOnly: true },
        component: () => import('../views/RegisterView.vue'),
      },
      {
        path: 'lost-items',
        name: 'LostItems',
        component: () => import('../views/LostItemsView.vue'),
      },
      {
        path: 'found-items',
        name: 'FoundItems',
        component: () => import('../views/FoundItemsView.vue'),
      },
      {
        path: 'items/:id',
        name: 'ItemDetails',
        component: () => import('../views/ItemDetailsView.vue'),
      },
      {
        path: 'report-item',
        name: 'ReportItem',
        meta: { requiresAuth: true },
        component: () => import('../views/ReportItemView.vue'),
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        meta: { requiresAuth: true },
        component: () => import('../views/DashboardView.vue'),
      },
      {
        path: 'my-claims',
        name: 'MyClaims',
        meta: { requiresAuth: true },
        component: () => import('../views/MyClaimsView.vue'),
      },
      {
        path: 'notifications',
        name: 'Notifications',
        meta: { requiresAuth: true },
        component: () => import('../views/NotificationsView.vue'),
      },
      {
        path: 'profile',
        name: 'Profile',
        meta: { requiresAuth: true },
        component: () => import('../views/ProfileView.vue'),
      },
    ],
  },
  {
    path: '/officer',
    redirect: '/admin/claims',
  },
  {
    path: '/admin',
    meta: { requiresAuth: true, requiresOfficer: true },
    component: () => import('../layouts/AdminLayout.vue'),
    children: [
      {
        path: '',
        name: 'AdminDashboard',
        component: () => import('../views/AdminDashboardView.vue'),
      },
      {
        path: 'items',
        name: 'ItemManagement',
        component: () => import('../views/ItemManagementView.vue'),
      },
      {
        path: 'claims',
        name: 'ClaimsManagement',
        component: () => import('../views/ClaimsManagementView.vue'),
      },
      {
        path: 'handovers',
        name: 'HandoverManagement',
        component: () => import('../views/HandoverManagementView.vue'),
      },
      {
        path: 'users',
        name: 'UserManagement',
        meta: { requiresAdmin: true },
        component: () => import('../views/UserManagementView.vue'),
      },
      {
        path: 'catalog',
        name: 'CatalogManagement',
        meta: { requiresAdmin: true },
        component: () => import('../views/CatalogManagementView.vue'),
      },
      {
        path: 'audit-logs',
        name: 'AuditLogs',
        meta: { requiresAdmin: true },
        component: () => import('../views/AuditLogsView.vue'),
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to) {
    if (to.hash) {
      return { el: to.hash, behavior: 'smooth', top: 96 }
    }
    return { top: 0 }
  },
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  if (auth.token.value && !auth.initialized.value) {
    await auth.initialize()
  }

  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
  const requiresOfficer = to.matched.some((record) => record.meta.requiresOfficer)
  const requiresAdmin = to.matched.some((record) => record.meta.requiresAdmin)
  const guestOnly = to.matched.some((record) => record.meta.guestOnly)

  if (guestOnly && auth.isAuthenticated.value) {
    return { name: 'Dashboard' }
  }

  if (!requiresAuth && !requiresOfficer && !requiresAdmin) {
    return true
  }

  if (!auth.isAuthenticated.value) {
    return { name: 'Login', query: { redirect: to.fullPath } }
  }

  if (!auth.user.value) {
    await auth.initialize()
  }

  if (!auth.user.value) {
    return { name: 'Login', query: { redirect: to.fullPath } }
  }

  if (requiresAdmin && !auth.isAdmin.value) {
    return auth.isOfficer.value ? { name: 'AdminDashboard' } : { name: 'Dashboard' }
  }

  if (requiresOfficer && !auth.isOfficer.value) {
    return { name: 'Dashboard' }
  }

  return true
})

export default router
