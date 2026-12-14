export type MessageDeliveryState = 'SENDING' | 'SENT' | 'FAILED'

export interface ChatConversation {
    convId: string
    type: 'SINGLE'
    title: string
    peerUserId: string
    avatarUrl: string | null
    lastSeq: number
    lastMsgPreview: string | null
    lastMsgTime: number | null
    unreadCount: number
    lastReadSeq: number
    pinned: boolean
    draft: unknown
}

export interface ChatMessage {
    clientMsgId: string
    convId: string
    msgId?: string
    seq?: number
    senderId: string
    contentType: 'TEXT'
    content: { text: string }
    serverTime: number
    deliveryState: MessageDeliveryState
}

export interface MessagePage {
    messages: ChatMessage[]
    hasMoreBefore: boolean
    hasMoreAfter: boolean
    nextCursor: { beforeSeq: number | null; afterSeq: number | null }
    gapDetected: boolean
}

export interface SocketFrame<T = unknown> {
    ver: number
    type: string
    reqId?: string
    ts: number
    data: T
}
