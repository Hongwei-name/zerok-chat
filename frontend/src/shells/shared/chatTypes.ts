export type ChatMessageView =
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

export interface ChatConversation {
  convId: string
  title: string
  avatar: string
  role: string
  status: string
  time: string
  unreadCount: number
  lastMessage: string
  messages: ChatMessageView[]
}