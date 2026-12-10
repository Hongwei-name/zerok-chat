export type ChatPreviewMessage =
  | {
      id: string
      kind: 'time'
      text: string
    }
  | {
      id: string
      kind: 'text'
      sender: 'me' | 'other'
      text: string
      read?: boolean
    }
  | {
      id: string
      kind: 'file'
      sender: 'me' | 'other'
      fileName: string
      fileSize: string
    }

export interface ChatConversationPreview {
  convId: string
  title: string
  avatar: string
  role: string
  status: string
  time: string
  unreadCount: number
  pinned: boolean
  lastMessage: string
  messages: ChatPreviewMessage[]
}

const CHAT_FIXTURES: ChatConversationPreview[] = [
  {
    convId: 'conversation-1',
    title: '许清禾',
    avatar: '许',
    role: '产品协作',
    status: '在线',
    time: '14:32',
    unreadCount: 0,
    pinned: true,
    lastMessage: '附件里补了空状态和错误提示。',
    messages: [
      { id: 'time-1', kind: 'time', text: '今天 14:26' },
      {
        id: 'message-1',
        kind: 'text',
        sender: 'other',
        text: '产品评审调整到三点，议题已经同步。',
      },
      {
        id: 'message-2',
        kind: 'file',
        sender: 'other',
        fileName: '首页交互清单.pdf',
        fileSize: '1.8 MB · PDF',
      },
      {
        id: 'message-3',
        kind: 'text',
        sender: 'me',
        text: '收到，我会先确认列表和搜索状态。',
        read: true,
      },
      {
        id: 'message-4',
        kind: 'text',
        sender: 'other',
        text: '附件里补了空状态和错误提示。',
      },
    ],
  },
  {
    convId: 'conversation-2',
    title: '顾闻川',
    avatar: '顾',
    role: '研发协作',
    status: '在线',
    time: '12:15',
    unreadCount: 2,
    pinned: true,
    lastMessage: '接口字段已对齐，等你确认权限范围。',
    messages: [
      { id: 'time-2', kind: 'time', text: '今天 12:10' },
      {
        id: 'message-5',
        kind: 'text',
        sender: 'other',
        text: '接口字段已对齐，等你确认权限范围。',
      },
      {
        id: 'message-6',
        kind: 'text',
        sender: 'me',
        text: '我检查完会在这里回复。',
        read: true,
      },
    ],
  },
  {
    convId: 'conversation-3',
    title: '项目讨论组',
    avatar: '组',
    role: '群聊 · 6 位成员',
    status: '5 位成员在线',
    time: '昨天',
    unreadCount: 1,
    pinned: true,
    lastMessage: '我把最新的任务拆分发到群里了。',
    messages: [
      { id: 'time-3', kind: 'time', text: '昨天 18:40' },
      {
        id: 'message-7',
        kind: 'text',
        sender: 'other',
        text: '我把最新的任务拆分发到群里了。',
      },
    ],
  },
  {
    convId: 'conversation-4',
    title: '沈知行',
    avatar: '沈',
    role: '设计协作',
    status: '15 分钟前在线',
    time: '星期二',
    unreadCount: 0,
    pinned: false,
    lastMessage: '好的，我会更新交互稿。',
    messages: [
      { id: 'time-4', kind: 'time', text: '星期二 15:20' },
      {
        id: 'message-8',
        kind: 'text',
        sender: 'me',
        text: '窄屏下的返回操作也要一起确认。',
        read: true,
      },
      {
        id: 'message-9',
        kind: 'text',
        sender: 'other',
        text: '好的，我会更新交互稿。',
      },
    ],
  },
]

export function createChatPreviews(): ChatConversationPreview[] {
  return CHAT_FIXTURES.map((conversation) => ({
    ...conversation,
    messages: conversation.messages.map((message) => ({ ...message })),
  }))
}

export function matchesConversationSearch(
  conversation: ChatConversationPreview,
  query: string,
) {
  const messageContent = conversation.messages
    .map((message) => {
      if (message.kind === 'text') {
        return message.text
      }
      if (message.kind === 'file') {
        return message.fileName
      }

      return ''
    })
    .join(' ')
  const searchableText = `${conversation.title} ${conversation.lastMessage} ${messageContent}`

  return searchableText.toLocaleLowerCase().includes(query.trim().toLocaleLowerCase())
}

export function appendLocalMessage(conversation: ChatConversationPreview, text: string) {
  conversation.messages.push({
    id: `local-${Date.now()}-${conversation.messages.length}`,
    kind: 'text',
    sender: 'me',
    text,
    read: false,
  })
  conversation.lastMessage = text
  conversation.time = '刚刚'
}
