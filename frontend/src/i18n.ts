import { createI18n } from 'vue-i18n'

export const i18n = createI18n({
  legacy: false,
  locale: 'zh-CN',
  fallbackLocale: 'zh-CN',
  messages: {
    'zh-CN': {
      appName: '回声',
      chat: {
        openFailed: '会话打开失败，请重试',
        loadFailed: '加载失败',
        loading: '加载中',
        retry: '重试',
        history: '加载历史',
        empty: '暂无消息',
        noConversations: '暂无会话',
        select: '选择会话',
        send: '发送',
        sending: '发送中',
        sent: '已发送',
        failed: '发送失败',
        placeholder: '发送消息',
        disconnected: '连接已断开',
        details: '会话详情',
        close: '关闭',
        back: '返回',
        newMessages: '查看新消息',
        more: '加载更多',
        listLoadFailed: '会话加载失败',
        edit: '编辑',
        cancel: '取消',
        tooLong: '最多输入 4000 个字符',
      },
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
