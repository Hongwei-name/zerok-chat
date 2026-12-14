import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/theme-chalk/base.css'
import App from './App.vue'
import { i18n } from './i18n'
import { router } from './router'
import './design-tokens/tokens.css'
import { logFrontendEvent, type LogActor } from './core/logging/logger'
import { useAuthStore } from './core/stores/useAuthStore'
import 'element-plus/dist/index.css'
const pinia = createPinia()
const app = createApp(App)
app.use(pinia)

const authStore = useAuthStore(pinia)
function getCurrentActor(): LogActor {
  if (authStore.userId) {
    return { type: 'user', id: authStore.userId }
  }

  return { type: 'anonymous' }
}

function getErrorMessage(error: unknown): string {
  if (error instanceof Error) {
    return error.message
  }

  if (typeof error === 'string') {
    return error
  }

  return '未知错误'
}

app.config.errorHandler = (error, instance, info) => {
  logFrontendEvent({
    actor: getCurrentActor(),
    action: 'ui.vue_error',
    outcome: 'failed',
    details: {
      message: getErrorMessage(error),
      component: instance?.$options.name ?? 'unknown',
      info,
    },
  })
}

window.addEventListener('unhandledrejection', (event) => {
  logFrontendEvent({
    actor: getCurrentActor(),
    action: 'ui.unhandled_rejection',
    outcome: 'failed',
    details: { message: getErrorMessage(event.reason) },
  })
})

app.use(router).use(i18n).mount('#app')
