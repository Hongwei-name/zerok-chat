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
      auth: {
        sessionRestoreFailed: '无法验证登录状态，请稍后重试',
      },
      contacts: {
        title: '通讯录',
        loading: '加载联系人',
        empty: '暂无联系人',
        retry: '重试',
        errors: {
          unauthorized: '登录状态已过期',
          forbidden: '无权查看联系人',
          unavailable: '联系人加载失败，请稍后重试',
          invalidResponse: '联系人数据格式异常',
        },
      },
      profile: {
        account: '账号',
        unknownName: '未设置昵称',
      },
    },
  },
})
