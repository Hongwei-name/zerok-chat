import { decodeResult, isRecord, request, RequestException } from '../http/request'
import { authenticatedRequest } from '../http/authenticatedRequest'
import { useAuthStore } from '../stores/useAuthStore'
import type { ChatConversation, ChatMessage, MessagePage } from '../protocol/types'

const BASE_URL = '/api/v1/conversations'

function authorized<T>(path: string, decode: (data: unknown, status: number) => T, json?: unknown): Promise<T> {
    return authenticatedRequest(useAuthStore(), (token) => request(path, {
        method: json === undefined ? 'GET' : 'POST',
        headers: { Authorization: `Bearer ${token}` },
        json,
    }, (payload, status) => decode(decodeResult(payload, status), status)))
}

export function createDirectConversation(userId: string): Promise<ChatConversation> {
    return authorized(`${BASE_URL}/direct`, decodeConversation, { userId })
}

export function getConversation(convId: string): Promise<ChatConversation> {
    return authorized(`${BASE_URL}/${encodeURIComponent(convId)}`, decodeConversation)
}

export function listConversations(cursor?: string): Promise<{
    conversations: ChatConversation[]
    nextCursor: string | null
}> {
    const params = new URLSearchParams({ limit: '20' })
    if (cursor !== undefined) {
        params.set('cursor', cursor)
    }
    return authorized(`${BASE_URL}?${params}`, (data, status) => {
        if (isRecord(data) === false || Array.isArray(data.conversations) === false
            || (data.nextCursor !== null && typeof data.nextCursor !== 'string')) {
            throw new RequestException('invalidResponse', status)
        }
        return {
            conversations: data.conversations.map((item) => decodeConversation(item, status)),
            nextCursor: data.nextCursor,
        }
    })
}

export function listMessages(convId: string, range: { beforeSeq?: number; afterSeq?: number } = {}): Promise<MessagePage> {
    const params = new URLSearchParams({ limit: '50' })
    if (range.beforeSeq !== undefined) {
        params.set('beforeSeq', String(range.beforeSeq))
    }
    if (range.afterSeq !== undefined) {
        params.set('afterSeq', String(range.afterSeq))
    }
    return authorized(`${BASE_URL}/${encodeURIComponent(convId)}/messages?${params}`, (data, status) => {
        if (isRecord(data) === false || Array.isArray(data.messages) === false
            || typeof data.hasMoreBefore !== 'boolean' || typeof data.hasMoreAfter !== 'boolean'
            || isRecord(data.nextCursor) === false || typeof data.gapDetected !== 'boolean') {
            throw new RequestException('invalidResponse', status)
        }
        const { beforeSeq, afterSeq } = data.nextCursor
        if ((beforeSeq !== null && Number.isSafeInteger(beforeSeq) === false)
            || (afterSeq !== null && Number.isSafeInteger(afterSeq) === false)) {
            throw new RequestException('invalidResponse', status)
        }
        return {
            messages: data.messages.map((item) => decodeMessage(item, status)),
            hasMoreBefore: data.hasMoreBefore,
            hasMoreAfter: data.hasMoreAfter,
            nextCursor: { beforeSeq: beforeSeq as number | null, afterSeq: afterSeq as number | null },
            gapDetected: data.gapDetected,
        }
    })
}

function decodeConversation(data: unknown, status: number): ChatConversation {
    if (isRecord(data) === false || typeof data.convId !== 'string' || typeof data.title !== 'string'
        || data.type !== 'SINGLE' || typeof data.peerUserId !== 'string'
        || Number.isSafeInteger(data.lastSeq) === false || Number.isSafeInteger(data.unreadCount) === false
        || Number.isSafeInteger(data.lastReadSeq) === false || typeof data.pinned !== 'boolean') {
        throw new RequestException('invalidResponse', status)
    }
    const validNullableFields = (data.avatarUrl === null || typeof data.avatarUrl === 'string')
        && (data.lastMsgPreview === null || typeof data.lastMsgPreview === 'string')
        && (data.lastMsgTime === null || typeof data.lastMsgTime === 'number')
    if (validNullableFields === false) {
        throw new RequestException('invalidResponse', status)
    }
    return data as unknown as ChatConversation
}

export function decodeMessage(data: unknown, status = 0): ChatMessage {
    if (isRecord(data) === false || typeof data.msgId !== 'string' || typeof data.convId !== 'string'
        || typeof data.senderId !== 'string' || typeof data.clientMsgId !== 'string'
        || Number.isSafeInteger(data.seq) === false || typeof data.serverTime !== 'number'
        || data.contentType !== 'TEXT' || isRecord(data.content) === false
        || typeof data.content.text !== 'string') {
        throw new RequestException('invalidResponse', status)
    }
    return {
        msgId: data.msgId, convId: data.convId, senderId: data.senderId, clientMsgId: data.clientMsgId,
        seq: data.seq as number, serverTime: data.serverTime, contentType: 'TEXT',
        content: { text: data.content.text }, deliveryState: 'SENT',
    }
}
