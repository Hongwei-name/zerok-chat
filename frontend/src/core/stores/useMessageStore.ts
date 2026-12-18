import { defineStore } from 'pinia'
import { decodeMessage, listMessages } from '../api/chatApi'
import { isRecord } from '../http/request'
import type { ChatMessage, SocketFrame } from '../protocol/types'
import { sendChatFrame } from '../socket/chatSocket'
import type { OutboxItem, StoredMessage } from '../storage/ChatStorage'
import { getChatStorage } from '../storage/chatStorageSession'
import { normalizeMessageText } from '../validation/message'
import { useChatStore } from './useChatStore'

const ACK_TIMEOUT = 5000
const MAX_RETRIES = 3
const RETRY_BASE_DELAY = 1000
const DEVICE_ID_KEY = 'echo.deviceId'
const timers = new Map<string, ReturnType<typeof setTimeout>>()
const attempts = new Map<string, number>()

type FailedOperation = 'latest' | 'older' | 'catchUp'

export const useMessageStore = defineStore('messages', {
    state: () => ({
        byConversation: {} as Record<string, ChatMessage[]>,
        loading: {} as Record<string, boolean>,
        errors: {} as Record<string, boolean>,
        failedOperation: {} as Record<string, FailedOperation | undefined>,
        hasMoreBefore: {} as Record<string, boolean>,
        syncedSeq: {} as Record<string, number>,
        initialized: {} as Record<string, boolean>,
        connected: false,
        ownerId: null as string | null,
        revision: 0,
    }),
    actions: {
        resetForAccount(ownerId: string | null) {
            const revision = this.revision + 1
            timers.forEach((timer) => clearTimeout(timer))
            timers.clear()
            attempts.clear()
            this.$reset()
            this.revision = revision
            this.ownerId = ownerId
        },
        isCurrent(ownerId: string, revision: number): boolean {
            return this.ownerId === ownerId && this.revision === revision
        },
        merge(message: ChatMessage) {
            const messages = this.byConversation[message.convId] ?? []
            const index = messages.findIndex((item) =>
                (message.msgId !== undefined && item.msgId === message.msgId)
                || (item.clientMsgId === message.clientMsgId && item.senderId === message.senderId))
            if (index >= 0) {
                messages[index] = { ...messages[index], ...message }
            } else {
                messages.push(message)
            }
            this.byConversation[message.convId] = messages.sort((left, right) =>
                (left.seq ?? Number.MAX_SAFE_INTEGER) - (right.seq ?? Number.MAX_SAFE_INTEGER)
                || left.serverTime - right.serverTime)
            if (message.deliveryState !== 'SENT') {
                return
            }
            this.clearPending(message.clientMsgId)
            this.removePersistedOutbox(message.clientMsgId)
            this.persistAuthoritative(message)
            this.updatePreview(message)
        },
        persistAuthoritative(message: ChatMessage) {
            const storage = getChatStorage(this.ownerId)
            if (storage === null || message.msgId === undefined || message.seq === undefined) {
                return
            }
            const stored: StoredMessage = {
                msgId: message.msgId,
                convId: message.convId,
                seq: message.seq,
                payload: {
                    msgId: message.msgId,
                    convId: message.convId,
                    seq: message.seq,
                    clientMsgId: message.clientMsgId,
                    senderId: message.senderId,
                    contentType: 'TEXT',
                    content: { text: message.content.text },
                    serverTime: message.serverTime,
                    deliveryState: 'SENT',
                },
            }
            void storage.putMessage(stored).catch(() => {})
        },
        persistOutbox(message: ChatMessage, state: OutboxItem['state']) {
            const storage = getChatStorage(this.ownerId)
            if (storage === null) {
                return
            }
            const item: OutboxItem = {
                clientMsgId: message.clientMsgId,
                convId: message.convId,
                text: message.content.text,
                createdAt: message.serverTime,
                state,
            }
            void storage.putOutbox(item).catch(() => {})
        },
        removePersistedOutbox(clientMsgId: string) {
            const storage = getChatStorage(this.ownerId)
            void storage?.removeOutbox(clientMsgId).catch(() => {})
        },
        updatePreview(message: ChatMessage) {
            const chat = useChatStore()
            const conversation = chat.conversations.find((item) => item.convId === message.convId)
            if (conversation === undefined) {
                void chat.loadConversations()
                return
            }
            if ((message.seq ?? 0) >= conversation.lastSeq) {
                conversation.lastSeq = message.seq ?? conversation.lastSeq
                conversation.lastMsgPreview = message.content.text
                conversation.lastMsgTime = message.serverTime
            }
        },
        restore(storedMessages: StoredMessage[], outbox: OutboxItem[]) {
            if (this.ownerId === null) {
                return
            }
            storedMessages.forEach((stored) => {
                const message = stored.payload
                if (message.msgId === undefined || message.seq === undefined) {
                    return
                }
                this.merge({ ...message, deliveryState: 'SENT' })
                this.syncedSeq[stored.convId] = Math.max(this.syncedSeq[stored.convId] ?? 0, stored.seq)
                this.initialized[stored.convId] = true
            })
            outbox.forEach((item) => {
                const settled = (this.byConversation[item.convId] ?? [])
                    .some((message) => message.clientMsgId === item.clientMsgId && message.deliveryState === 'SENT')
                if (settled) {
                    this.removePersistedOutbox(item.clientMsgId)
                    return
                }
                const existing = this.findPending(item.clientMsgId)
                if (existing !== undefined) {
                    return
                }
                this.merge({
                    convId: item.convId,
                    clientMsgId: item.clientMsgId,
                    senderId: this.ownerId ?? '',
                    contentType: 'TEXT',
                    content: { text: item.text },
                    serverTime: item.createdAt,
                    deliveryState: item.state,
                })
            })
        },
        async loadHistory(convId: string, older = false) {
            if (this.loading[convId] || this.ownerId === null) {
                return
            }
            const ownerId = this.ownerId
            const revision = this.revision
            this.loading[convId] = true
            this.errors[convId] = false
            const firstSeq = this.byConversation[convId]?.find((message) => message.seq !== undefined)?.seq
            try {
                const page = await listMessages(convId, older ? { beforeSeq: firstSeq } : {})
                if (this.isCurrent(ownerId, revision) === false) {
                    return
                }
                page.messages.forEach((message) => this.merge(message))
                this.hasMoreBefore[convId] = page.hasMoreBefore
                if (older === false) {
                    this.syncedSeq[convId] = Math.max(this.syncedSeq[convId] ?? 0,
                        page.nextCursor.afterSeq ?? 0)
                    this.initialized[convId] = true
                }
                this.failedOperation[convId] = undefined
            } catch {
                if (this.isCurrent(ownerId, revision)) {
                    this.errors[convId] = true
                    this.failedOperation[convId] = older ? 'older' : 'latest'
                }
            } finally {
                if (this.isCurrent(ownerId, revision)) {
                    this.loading[convId] = false
                }
            }
        },
        async catchUp(convId: string) {
            if (this.loading[convId] || this.ownerId === null) {
                return
            }
            const ownerId = this.ownerId
            const revision = this.revision
            this.loading[convId] = true
            this.errors[convId] = false
            try {
                await this.pullIncremental(convId)
                if (this.isCurrent(ownerId, revision)) {
                    this.failedOperation[convId] = undefined
                }
            } catch {
                if (this.isCurrent(ownerId, revision)) {
                    this.errors[convId] = true
                    this.failedOperation[convId] = 'catchUp'
                }
            } finally {
                if (this.isCurrent(ownerId, revision)) {
                    this.loading[convId] = false
                }
            }
        },
        async pullIncremental(convId: string) {
            let cursor = this.syncedSeq[convId] ?? 0
            while (true) {
                const ownerId = this.ownerId
                const revision = this.revision
                if (ownerId === null) {
                    return
                }
                const page = await listMessages(convId, { afterSeq: cursor })
                if (this.isCurrent(ownerId, revision) === false) {
                    return
                }
                page.messages.forEach((message) => this.merge(message))
                const next = page.nextCursor.afterSeq ?? cursor
                this.syncedSeq[convId] = next
                this.initialized[convId] = true
                if (page.hasMoreAfter === false || next <= cursor) {
                    return
                }
                cursor = next
            }
        },
        retryFailed(convId: string) {
            const operation = this.failedOperation[convId]
            if (operation === 'older') {
                void this.loadHistory(convId, true)
                return
            }
            if (operation === 'catchUp') {
                void this.catchUp(convId)
                return
            }
            void this.loadHistory(convId)
        },
        buildOutgoing(convId: string, text: string): ChatMessage {
            const deviceId = localStorage.getItem(DEVICE_ID_KEY) ?? 'web'
            const now = Date.now()
            const random = crypto.randomUUID().replaceAll('-', '').slice(0, 6)
            const clientMsgId = `cmsg_${deviceId}_${convId}_${now}_${random}`
            return {
                convId,
                clientMsgId,
                senderId: this.ownerId ?? '',
                contentType: 'TEXT',
                content: { text },
                serverTime: now,
                deliveryState: 'SENDING',
            }
        },
        sendText(convId: string): boolean {
            const chat = useChatStore()
            const text = normalizeMessageText(chat.drafts[convId] ?? '')
            if (text === null || this.ownerId === null) {
                return false
            }
            const message = this.buildOutgoing(convId, text)
            this.merge(message)
            chat.setDraft(convId, '')
            this.persistOutbox(message, 'SENDING')
            this.transmit(convId, message.clientMsgId)
            return true
        },
        findPending(clientMsgId: string) {
            return Object.values(this.byConversation).flat().find((item) => item.clientMsgId === clientMsgId)
        },
        transmit(convId: string, clientMsgId: string) {
            const message = this.findPending(clientMsgId)
            if (message === undefined || message.deliveryState === 'SENT' || this.connected === false) {
                return
            }
            message.deliveryState = 'SENDING'
            const sent = sendChatFrame('MSG_SEND', {
                convId, clientMsgId, contentType: 'TEXT', content: message.content,
            }, clientMsgId)
            clearTimeout(timers.get(clientMsgId))
            timers.delete(clientMsgId)
            if (sent === false) {
                this.retryAutomatically(convId, clientMsgId)
                return
            }
            timers.set(clientMsgId, setTimeout(() => this.retryAutomatically(convId, clientMsgId), ACK_TIMEOUT))
        },
        retryAutomatically(convId: string, clientMsgId: string) {
            const message = this.findPending(clientMsgId)
            if (message === undefined || message.deliveryState === 'SENT') {
                return
            }
            const attempt = attempts.get(clientMsgId) ?? 0
            if (attempt >= MAX_RETRIES) {
                this.fail(clientMsgId)
                return
            }
            attempts.set(clientMsgId, attempt + 1)
            timers.set(clientMsgId, setTimeout(() => {
                timers.delete(clientMsgId)
                this.transmit(convId, clientMsgId)
            }, RETRY_BASE_DELAY * 2 ** attempt))
        },
        retry(convId: string, clientMsgId: string) {
            const message = this.findPending(clientMsgId)
            if (message === undefined || message.convId !== convId || message.deliveryState === 'SENT') {
                return
            }
            this.clearPending(clientMsgId)
            message.deliveryState = 'SENDING'
            this.persistOutbox(message, 'SENDING')
            this.transmit(convId, clientMsgId)
        },
        editAndRetry(convId: string, clientMsgId: string, value: string): boolean {
            const message = this.findPending(clientMsgId)
            const text = normalizeMessageText(value)
            if (message === undefined || message.convId !== convId || message.deliveryState !== 'FAILED'
                || text === null || this.ownerId === null) {
                return false
            }
            this.clearPending(clientMsgId)
            this.removePersistedOutbox(clientMsgId)
            this.byConversation[convId] = (this.byConversation[convId] ?? [])
                .filter((item) => item.clientMsgId !== clientMsgId)
            const replacement = this.buildOutgoing(convId, text)
            this.merge(replacement)
            this.persistOutbox(replacement, 'SENDING')
            this.transmit(convId, replacement.clientMsgId)
            return true
        },
        clearPending(clientMsgId: string) {
            clearTimeout(timers.get(clientMsgId))
            timers.delete(clientMsgId)
            attempts.delete(clientMsgId)
        },
        fail(clientMsgId: string) {
            this.clearPending(clientMsgId)
            const message = this.findPending(clientMsgId)
            if (message !== undefined && message.deliveryState !== 'SENT') {
                message.deliveryState = 'FAILED'
                this.persistOutbox(message, 'FAILED')
            }
        },
        handleFrame(frame: SocketFrame) {
            const data = frame.data
            if (isRecord(data) === false) {
                return
            }
            if (frame.type === 'MSG_PUSH') {
                const message = decodeMessage(data)
                this.merge(message)
                if (this.initialized[message.convId] === true) {
                    void this.catchUp(message.convId)
                }
                return
            }
            if (frame.type === 'MSG_ACK') {
                this.acknowledge(data)
                return
            }
            if (frame.type === 'ERROR') {
                const clientMsgId = String(data.reqId ?? frame.reqId ?? '')
                const message = this.findPending(clientMsgId)
                if (message === undefined || message.deliveryState === 'SENT') {
                    return
                }
                if (data.retryable === true) {
                    clearTimeout(timers.get(clientMsgId))
                    timers.delete(clientMsgId)
                    this.retryAutomatically(message.convId, clientMsgId)
                    return
                }
                this.fail(clientMsgId)
            }
        },
        acknowledge(data: Record<string, unknown>) {
            const message = this.findPending(String(data.clientMsgId))
            if (message === undefined || typeof data.msgId !== 'string'
                || Number.isSafeInteger(data.seq) === false || typeof data.serverTime !== 'number') {
                return
            }
            this.merge({
                ...message, msgId: data.msgId, seq: data.seq as number,
                serverTime: data.serverTime, deliveryState: 'SENT',
            })
        },
        connectionChanged(ready: boolean) {
            this.connected = ready
            if (ready === false) {
                timers.forEach((timer) => clearTimeout(timer))
                timers.clear()
                attempts.clear()
                return
            }
            void useChatStore().loadConversations()
            Object.keys(this.initialized).forEach((convId) => {
                if (this.initialized[convId] === true) {
                    void this.catchUp(convId)
                }
            })
            void this.resumeOutbox()
        },
        async resumeOutbox() {
            if (this.ownerId === null) {
                return
            }
            const ownerId = this.ownerId
            const revision = this.revision
            const storage = getChatStorage(ownerId)
            if (storage === null) {
                return
            }
            let items: OutboxItem[]
            try {
                items = await storage.listOutbox()
            } catch {
                return
            }
            if (this.isCurrent(ownerId, revision) === false || this.connected === false) {
                return
            }
            const resumed = new Set<string>()
            items.forEach((item) => {
                const message = this.findPending(item.clientMsgId)
                if (message?.deliveryState === 'SENT') {
                    this.removePersistedOutbox(item.clientMsgId)
                    return
                }
                if (item.state !== 'SENDING' || message === undefined) {
                    return
                }
                resumed.add(item.clientMsgId)
                this.transmit(item.convId, item.clientMsgId)
            })
            Object.values(this.byConversation).flat().forEach((message) => {
                if (message.deliveryState === 'SENDING' && resumed.has(message.clientMsgId) === false) {
                    this.transmit(message.convId, message.clientMsgId)
                }
            })
        },
        clear() {
            this.resetForAccount(null)
        },
    },
})
