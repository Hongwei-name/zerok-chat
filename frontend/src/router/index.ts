import { createRouter, createWebHistory } from 'vue-router'
import ShellView from '../shells/ShellView.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/auth' },
    { path: '/auth', component: () => import('../views/auth/AuthView.vue') },
    { path: '/chat', component: ShellView },
    { path: '/chat/:convId', component: ShellView },
    { path: '/m/tabs/sessions', component: ShellView },
    { path: '/m/tabs/contacts', component: ShellView },
    { path: '/m/tabs/profile', component: ShellView },
    { path: '/m/chat/:convId', component: ShellView },
    { path: '/:pathMatch(.*)*', component: ShellView },
  ],
})
