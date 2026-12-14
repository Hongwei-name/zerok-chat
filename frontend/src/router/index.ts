import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../core/stores/useAuthStore'

const ShellView = () => import('../shells/ShellView.vue')

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/auth' },
    { path: '/auth', component: () => import('../views/auth/AuthView.vue'), meta: { guestOnly: true } },
    { path: '/chat', component: ShellView, meta: { requiresAuth: true } },
    { path: '/chat/contacts', component: ShellView, meta: { requiresAuth: true } },
    { path: '/chat/direct/:userId', component: ShellView, meta: { requiresAuth: true } },
    { path: '/chat/:convId', component: ShellView, meta: { requiresAuth: true } },
    { path: '/m/tabs/sessions', component: ShellView, meta: { requiresAuth: true } },
    { path: '/m/tabs/contacts', component: ShellView, meta: { requiresAuth: true } },
    { path: '/m/tabs/profile', component: ShellView, meta: { requiresAuth: true } },
    { path: '/m/chat/:convId', component: ShellView, meta: { requiresAuth: true } },
    { path: '/m/chat/direct/:userId', component: ShellView, meta: { requiresAuth: true } },
    { path: '/:pathMatch(.*)*', component: ShellView, meta: { requiresAuth: true } },
  ],
})

router.beforeEach(async (to) => {
  const authStore = useAuthStore()
  await authStore.initializeSession()

  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    return { path: '/auth', query: { redirect: to.fullPath } }
  }

  if (to.meta.guestOnly && authStore.isAuthenticated) {
    return '/chat'
  }

  return true
})
