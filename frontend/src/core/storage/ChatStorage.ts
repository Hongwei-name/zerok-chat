import type { ChatMessage, MessageDeliveryState } from '../protocol/types'

export interface StoredMessage {
    msgId: string
    convId: string
    seq: number
    payload: ChatMessage
}

export interface OutboxItem {
    clientMsgId: string
    convId: string
    text: string
    createdAt: number
    state: Extract<MessageDeliveryState, 'SENDING' | 'FAILED'>
}

export interface DraftRecord {
    convId: string
    text: string
    updatedAt: number
}

export interface ChatStorage {
    putMessage(message: StoredMessage): Promise<void>
    getMessages(convId: string, afterSeq: number, limit: number): Promise<StoredMessage[]>
    listMessages(): Promise<StoredMessage[]>
    listOutbox(): Promise<OutboxItem[]>
    putOutbox(item: OutboxItem): Promise<void>
    removeOutbox(clientMsgId: string): Promise<void>
    listDrafts(): Promise<DraftRecord[]>
    putDraft(draft: DraftRecord): Promise<void>
    removeDraft(convId: string): Promise<void>
    close(): void
}
