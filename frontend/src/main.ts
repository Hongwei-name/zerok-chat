import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/theme-chalk/base.css'
import App from './App.vue'
import { i18n } from './i18n'
import { router } from './router'
import './design-tokens/tokens.css'

createApp(App).use(createPinia()).use(router).use(i18n).mount('#app')
