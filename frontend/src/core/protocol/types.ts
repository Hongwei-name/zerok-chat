export type MessageDeliveryState = 'SENDING' | 'SENT' | 'FAILED'

export interface ChatConversation {
  convId: string
  lastSeq: number
  unreadCount: number
  title: string
}

export interface ChatMessage {
  clientMsgId: string
  convId: string
  msgId?: string
  seq?: number
  content: unknown
  deliveryState: MessageDeliveryState
}

export interface SocketFrame<T = unknown> {
  ver: number
  type: string
  reqId?: string
  ts: number
  data: T
}
