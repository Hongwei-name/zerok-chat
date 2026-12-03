import { createRouter, createWebHistory } from 'vue-router'
import ShellView from '../shells/ShellView.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/chat' },
    { path: '/:pathMatch(.*)*', component: ShellView },
  ],
})
