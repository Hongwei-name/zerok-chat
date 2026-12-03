import { createI18n } from 'vue-i18n'

export const i18n = createI18n({
  legacy: false,
  locale: 'zh-CN',
  fallbackLocale: 'zh-CN',
  messages: {
    'zh-CN': {
      appName: '回声',
      desktopShellReady: '桌面端工作台骨架已就绪。',
      mobileShellReady: '移动端骨架已就绪。',
    },
  },
})
