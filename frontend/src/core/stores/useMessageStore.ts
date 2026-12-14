import { defineStore } from 'pinia'
import { decodeMessage, listMessages } from '../api/chatApi'
import { isRecord } from '../http/request'
import { sendChatFrame } from '../socket/chatSocket'
import { useAuthStore } from './useAuthStore'
import { useChatStore } from './useChatStore'
import type { ChatMessage, SocketFrame } from '../protocol/types'

const ACK_TIMEOUT = 5000
const MAX_RETRIES = 3
const RETRY_BASE_DELAY = 1000
const timers = new Map<string, ReturnType<typeof setTimeout>>()
const attempts = new Map<string, number>()

export const useMessageStore = defineStore('messages', {
    state: () => ({
        byConversation: {} as Record<string, ChatMessage[]>,
        loading: {} as Record<string, boolean>,
        errors: {} as Record<string, boolean>,
        hasMoreBefore: {} as Record<string, boolean>,
        syncedSeq: {} as Record<string, number>,
        connected: false,
    }),
    actions: {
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
            if (message.deliveryState === 'SENT') {
                this.clearPending(message.clientMsgId)
                this.updatePreview(message)
            }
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
        async loadHistory(convId: string, older = false) {
            if (this.loading[convId]) {
                return
            }
            this.loading[convId] = true
            this.errors[convId] = false
            const firstSeq = this.byConversation[convId]?.find((message) => message.seq !== undefined)?.seq
            try {
                const page = await listMessages(convId, older ? { beforeSeq: firstSeq } : {})
                page.messages.forEach(this.merge)
                this.hasMoreBefore[convId] = page.hasMoreBefore
                if (older === false) {
                    this.syncedSeq[convId] = page.nextCursor.afterSeq ?? 0
                }
            } catch {
                this.errors[convId] = true
            } finally {
                this.loading[convId] = false
            }
        },
        async catchUp(convId: string) {
            if (this.loading[convId]) {
                return
            }
            this.loading[convId] = true
            this.errors[convId] = false
            try {
                await this.pullIncremental(convId)
            } catch {
                this.errors[convId] = true
            } finally {
                this.loading[convId] = false
            }
        },
        async pullIncremental(convId: string) {
            let cursor = this.syncedSeq[convId] ?? 0
            while (true) {
                const page = await listMessages(convId, { afterSeq: cursor })
                page.messages.forEach(this.merge)
                const next = page.nextCursor.afterSeq ?? cursor
                this.syncedSeq[convId] = next
                if (page.hasMoreAfter === false || next <= cursor) {
                    return
                }
                cursor = next
            }
        },
        sendText(convId: string) {
            const chat = useChatStore()
            const text = (chat.drafts[convId] ?? '').trim()
            const senderId = useAuthStore().userId
            if (text.length === 0 || senderId === null) {
                return
            }
            const deviceId = localStorage.getItem('echo.deviceId') ?? 'web'
            const random = crypto.randomUUID().replaceAll('-', '').slice(0, 6)
            const clientMsgId = `cmsg_${deviceId}_${convId}_${Date.now()}_${random}`
            this.merge({
                convId, clientMsgId, senderId, contentType: 'TEXT', content: { text },
                serverTime: Date.now(), deliveryState: 'SENDING',
            })
            chat.setDraft(convId, '')
            this.transmit(convId, clientMsgId)
        },
        findPending(clientMsgId: string) {
            return Object.values(this.byConversation).flat().find((item) => item.clientMsgId === clientMsgId)
        },
        transmit(convId: string, clientMsgId: string) {
            const message = this.findPending(clientMsgId)
            if (message === undefined || message.deliveryState === 'SENT') {
                return
            }
            message.deliveryState = 'SENDING'
            const sent = sendChatFrame('MSG_SEND', {
                convId, clientMsgId, contentType: 'TEXT', content: message.content,
            }, clientMsgId)
            if (sent === false) {
                message.deliveryState = 'FAILED'
                return
            }
            timers.set(clientMsgId, setTimeout(() => this.retryAutomatically(convId, clientMsgId), ACK_TIMEOUT))
        },
        retryAutomatically(convId: string, clientMsgId: string) {
            const attempt = attempts.get(clientMsgId) ?? 0
            if (attempt >= MAX_RETRIES) {
                this.fail(clientMsgId)
                return
            }
            attempts.set(clientMsgId, attempt + 1)
            timers.set(clientMsgId, setTimeout(() => this.transmit(convId, clientMsgId),
                RETRY_BASE_DELAY * 2 ** attempt))
        },
        retry(convId: string, clientMsgId: string) {
            this.clearPending(clientMsgId)
            this.transmit(convId, clientMsgId)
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
                void this.catchUp(message.convId)
                return
            }
            if (frame.type === 'MSG_ACK') {
                this.acknowledge(data)
                return
            }
            if (frame.type === 'ERROR') {
                const clientMsgId = String(data.reqId ?? frame.reqId ?? '')
                this.fail(clientMsgId)
            }
        },
        acknowledge(data: Record<string, unknown>) {
            const message = this.findPending(String(data.clientMsgId))
            if (message === undefined || typeof data.msgId !== 'string'
                || Number.isSafeInteger(data.seq) === false || typeof data.serverTime !== 'number') {
                return
            }
            this.merge({ ...message, msgId: data.msgId, seq: data.seq as number,
                serverTime: data.serverTime, deliveryState: 'SENT' })
        },
        connectionChanged(ready: boolean) {
            this.connected = ready
            if (ready === false) {
                Object.values(this.byConversation).flat().filter((item) => item.deliveryState === 'SENDING')
                    .forEach((item) => this.fail(item.clientMsgId))
                return
            }
            void useChatStore().loadConversations()
            Object.keys(this.byConversation).forEach((convId) => { void this.catchUp(convId) })
        },
        clear() {
            timers.forEach(clearTimeout)
            timers.clear()
            attempts.clear()
            this.$reset()
        },
    },
})
