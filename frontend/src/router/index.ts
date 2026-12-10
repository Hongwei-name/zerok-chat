import { createRouter, createWebHistory } from 'vue-router'
import ShellView from '../shells/ShellView.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/auth' },
    { path: '/auth', component: () => import('../views/auth/AuthView.vue') },
    { path: '/:pathMatch(.*)*', component: ShellView },
  ],
})
