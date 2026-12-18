import 'fake-indexeddb/auto'
import Dexie from 'dexie'
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { ChatConversation, SocketFrame } from '../protocol/types'
import { sendChatFrame } from '../socket/chatSocket'
import { closeChatStorage, getChatStorage, openChatStorage } from '../storage/chatStorageSession'
import { MAX_MESSAGE_TEXT_LENGTH } from '../validation/message'
import { useAuthStore } from './useAuthStore'
import { useChatStore } from './useChatStore'
import { useMessageStore } from './useMessageStore'

vi.mock('../socket/chatSocket', () => ({
    sendChatFrame: vi.fn(),
}))

const ACCOUNT_ID = 'message-store-test'
const CONV_ID = 'c1'
const DATABASE_NAME = `echo-chat:${ACCOUNT_ID}`
const sendFrame = vi.mocked(sendChatFrame)

const conversation: ChatConversation = {
    convId: CONV_ID,
    type: 'SINGLE',
    title: '会话',
    peerUserId: 'peer',
    avatarUrl: null,
    lastSeq: 0,
    lastMsgPreview: null,
    lastMsgTime: null,
    unreadCount: 0,
    lastReadSeq: 0,
    pinned: false,
    draft: null,
}

function apiMessage(seq: number, text = `消息 ${seq}`) {
    return {
        msgId: `m${seq}`,
        convId: CONV_ID,
        seq,
        senderId: 'peer',
        clientMsgId: `server-client-${seq}`,
        contentType: 'TEXT',
        content: { text },
        replyToMsgId: null,
        status: 'SENT',
        version: 1,
        serverTime: 1000 + seq,
    }
}

function messagePage(messages: ReturnType<typeof apiMessage>[], before: boolean, after: boolean,
        cursor: { beforeSeq: number | null; afterSeq: number | null }): Response {
    return Response.json({
        success: true,
        code: '0',
        message: 'Success',
        data: { messages, hasMoreBefore: before, hasMoreAfter: after, nextCursor: cursor, gapDetected: false },
    })
}

function deferred<T>() {
    let resolve!: (value: T) => void
    const promise = new Promise<T>((promiseResolve) => {
        resolve = promiseResolve
    })
    return { promise, resolve }
}

function socketFrame(type: string, data: Record<string, unknown>, reqId = ''): SocketFrame {
    return { ver: 1, type, reqId, ts: Date.now(), data }
}

async function prepare(openDatabase = true) {
    await Dexie.delete(DATABASE_NAME)
    if (openDatabase) {
        openChatStorage(ACCOUNT_ID)
    }
    const auth = useAuthStore()
    auth.setAuthenticatedUser(ACCOUNT_ID, 'token', '当前用户', null)
    const chat = useChatStore()
    chat.resetForAccount(ACCOUNT_ID)
    const messages = useMessageStore()
    messages.resetForAccount(ACCOUNT_ID)
    return { chat, messages }
}

describe('useMessageStore', () => {
    const storageValues = new Map<string, string>()

    beforeEach(() => {
        setActivePinia(createPinia())
        storageValues.clear()
        storageValues.set('echo.deviceId', 'test-device')
        vi.stubGlobal('localStorage', {
            getItem: (key: string) => storageValues.get(key) ?? null,
            setItem: (key: string, value: string) => storageValues.set(key, value),
        })
        sendFrame.mockReset()
        sendFrame.mockReturnValue(true)
    })

    afterEach(async () => {
        useMessageStore().resetForAccount(null)
        closeChatStorage()
        vi.useRealTimers()
        vi.unstubAllGlobals()
        await Dexie.delete(DATABASE_NAME)
    })

    it('restores queued messages and drafts after refresh, then sends them on reconnect', async () => {
        const { chat, messages } = await prepare()
        chat.setDraft(CONV_ID, '  离线消息  ')

        expect(messages.sendText(CONV_ID)).toBe(true)
        expect(messages.connected).toBe(false)
        expect(sendFrame).not.toHaveBeenCalled()
        expect(messages.byConversation[CONV_ID][0]).toMatchObject({
            content: { text: '离线消息' }, deliveryState: 'SENDING',
        })
        expect(chat.drafts).toEqual({})
        const storage = getChatStorage(ACCOUNT_ID)
        expect(storage).not.toBeNull()
        await vi.waitFor(async () => {
            expect(await storage?.listOutbox()).toEqual([expect.objectContaining({
                convId: CONV_ID, text: '离线消息', state: 'SENDING',
            })])
        })
        const savedOutbox = await storage?.listOutbox() ?? []
        const savedDrafts = await storage?.listDrafts() ?? []
        expect(savedOutbox).toHaveLength(1)
        const clientMsgId = savedOutbox[0].clientMsgId

        messages.resetForAccount(null)
        closeChatStorage()
        openChatStorage(ACCOUNT_ID)
        messages.resetForAccount(ACCOUNT_ID)
        chat.resetForAccount(ACCOUNT_ID)
        messages.restore([], savedOutbox)
        chat.restoreDrafts(savedDrafts)
        expect(messages.byConversation[CONV_ID]).toEqual([expect.objectContaining({
            clientMsgId, content: { text: '离线消息' }, deliveryState: 'SENDING',
        })])

        messages.connectionChanged(true)
        await vi.waitFor(() => {
            expect(sendFrame).toHaveBeenCalledWith('MSG_SEND', {
                convId: CONV_ID,
                clientMsgId,
                contentType: 'TEXT',
                content: { text: '离线消息' },
            }, clientMsgId)
        })
        expect(messages.byConversation[CONV_ID][0].deliveryState).toBe('SENDING')

        messages.handleFrame(socketFrame('MSG_ACK', {
            convId: CONV_ID, clientMsgId, msgId: 'm1', seq: 1, serverTime: 2000,
        }, clientMsgId))
        expect(messages.byConversation[CONV_ID][0]).toMatchObject({
            msgId: 'm1', seq: 1, deliveryState: 'SENT',
        })
        await vi.waitFor(async () => {
            expect(await getChatStorage(ACCOUNT_ID)?.listOutbox()).toEqual([])
            expect(await getChatStorage(ACCOUNT_ID)?.listMessages()).toEqual([
                expect.objectContaining({ msgId: 'm1', convId: CONV_ID, seq: 1 }),
            ])
        })
    })

    it('keeps in-flight messages queued when the socket disconnects and retries after reconnect', async () => {
        const { chat, messages } = await prepare()
        messages.connectionChanged(true)
        chat.setDraft(CONV_ID, '未确认消息')
        expect(messages.sendText(CONV_ID)).toBe(true)
        const clientMsgId = messages.byConversation[CONV_ID][0].clientMsgId
        expect(sendFrame).toHaveBeenCalledTimes(1)
        await vi.waitFor(async () => {
            expect(await getChatStorage(ACCOUNT_ID)?.listOutbox()).toHaveLength(1)
        })

        messages.connectionChanged(false)
        expect(messages.byConversation[CONV_ID][0].deliveryState).toBe('SENDING')
        vi.useFakeTimers()
        await vi.advanceTimersByTimeAsync(60_000)
        expect(messages.byConversation[CONV_ID][0].deliveryState).toBe('SENDING')
        vi.useRealTimers()

        messages.connectionChanged(true)
        await vi.waitFor(() => {
            expect(sendFrame).toHaveBeenCalledTimes(2)
        })
        expect(sendFrame.mock.calls[1][2]).toBe(clientMsgId)
        messages.handleFrame(socketFrame('MSG_ACK', {
            clientMsgId, msgId: 'm2', seq: 2, serverTime: 2001,
        }))
        expect(messages.byConversation[CONV_ID][0].deliveryState).toBe('SENT')
    })

    it('sends a just-queued message even when reconnect wins the storage write race', async () => {
        const { chat, messages } = await prepare()
        chat.setDraft(CONV_ID, '抢在落库前重连')
        expect(messages.sendText(CONV_ID)).toBe(true)
        const clientMsgId = messages.byConversation[CONV_ID][0].clientMsgId

        messages.connectionChanged(true)

        await vi.waitFor(() => {
            expect(sendFrame).toHaveBeenCalledWith('MSG_SEND', {
                convId: CONV_ID,
                clientMsgId,
                contentType: 'TEXT',
                content: { text: '抢在落库前重连' },
            }, clientMsgId)
        })
        messages.handleFrame(socketFrame('MSG_ACK', {
            clientMsgId, msgId: 'm-race', seq: 1, serverTime: 2002,
        }))
        expect(messages.byConversation[CONV_ID][0].deliveryState).toBe('SENT')
    })

    it.each([
        ['   ', 'keeps the draft'],
        ['a'.repeat(MAX_MESSAGE_TEXT_LENGTH + 1), 'keeps the oversized draft'],
    ])('does not create an optimistic message for invalid text', async (draft) => {
        const { chat, messages } = await prepare()
        chat.setDraft(CONV_ID, draft)
        expect(messages.sendText(CONV_ID)).toBe(false)
        expect(messages.byConversation[CONV_ID]).toBeUndefined()
        expect(chat.drafts[CONV_ID]).toBe(draft)
        expect(sendFrame).not.toHaveBeenCalled()
    })

    it('persists failed messages and replaces an edited message with a new send id', async () => {
        const { chat, messages } = await prepare()
        messages.connectionChanged(true)
        chat.setDraft(CONV_ID, '会被拒绝的消息')
        expect(messages.sendText(CONV_ID)).toBe(true)
        const original = messages.byConversation[CONV_ID][0]
        messages.handleFrame(socketFrame('ERROR', {
            reqId: original.clientMsgId, code: '400', retryable: false,
        }, original.clientMsgId))
        expect(original.deliveryState).toBe('FAILED')
        const storage = getChatStorage(ACCOUNT_ID)
        await vi.waitFor(async () => {
            expect(await storage?.listOutbox()).toEqual([expect.objectContaining({
                clientMsgId: original.clientMsgId, state: 'FAILED',
            })])
        })
        const failedOutbox = await storage?.listOutbox() ?? []
        messages.resetForAccount(null)
        closeChatStorage()
        openChatStorage(ACCOUNT_ID)
        messages.resetForAccount(ACCOUNT_ID)
        chat.resetForAccount(ACCOUNT_ID)
        messages.restore([], failedOutbox)
        expect(messages.byConversation[CONV_ID][0]).toMatchObject({
            clientMsgId: original.clientMsgId, deliveryState: 'FAILED',
        })

        expect(messages.editAndRetry(CONV_ID, original.clientMsgId,
            'a'.repeat(MAX_MESSAGE_TEXT_LENGTH + 1))).toBe(false)
        expect(messages.byConversation[CONV_ID][0].deliveryState).toBe('FAILED')
        expect(messages.editAndRetry(CONV_ID, original.clientMsgId, '  修正后的消息  ')).toBe(true)
        expect(messages.byConversation[CONV_ID]).toHaveLength(1)
        const replacement = messages.byConversation[CONV_ID][0]
        expect(replacement.clientMsgId).not.toBe(original.clientMsgId)
        expect(replacement).toMatchObject({
            content: { text: '修正后的消息' }, deliveryState: 'SENDING',
        })
        await vi.waitFor(async () => {
            expect(await getChatStorage(ACCOUNT_ID)?.listOutbox()).toEqual([expect.objectContaining({
                clientMsgId: replacement.clientMsgId, text: '修正后的消息', state: 'SENDING',
            })])
        })
    })

    it('retries the exact history request that failed', async () => {
        const { chat, messages } = await prepare(false)
        chat.upsertConversation(conversation)
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(messagePage([apiMessage(51)], true, false, { beforeSeq: 51, afterSeq: 51 }))
            .mockRejectedValueOnce(new TypeError('offline'))
            .mockResolvedValueOnce(messagePage([apiMessage(50)], false, true, { beforeSeq: 50, afterSeq: 50 }))
        vi.stubGlobal('fetch', fetchMock)

        await messages.loadHistory(CONV_ID)
        expect(messages.initialized[CONV_ID]).toBe(true)
        await messages.loadHistory(CONV_ID, true)
        expect(messages.errors[CONV_ID]).toBe(true)
        expect(messages.failedOperation[CONV_ID]).toBe('older')
        expect(messages.byConversation[CONV_ID].map((message) => message.seq)).toEqual([51])

        messages.retryFailed(CONV_ID)
        await vi.waitFor(() => {
            expect(messages.byConversation[CONV_ID].map((message) => message.seq)).toEqual([50, 51])
        })
        expect(fetchMock.mock.calls[2][0]).toBe(
            `/api/v1/conversations/${CONV_ID}/messages?limit=50&beforeSeq=51`,
        )
        expect(messages.errors[CONV_ID]).toBe(false)
        expect(messages.failedOperation[CONV_ID]).toBeUndefined()
        expect(messages.hasMoreBefore[CONV_ID]).toBe(false)
    })

    it('ignores a history response that arrives after switching accounts', async () => {
        const { chat, messages } = await prepare(false)
        const history = deferred<Response>()
        vi.stubGlobal('fetch', vi.fn(() => history.promise))
        const oldLoad = messages.loadHistory(CONV_ID)

        chat.resetForAccount('B')
        messages.resetForAccount('B')
        useAuthStore().setAuthenticatedUser('B', 'token-b', '用户B', null)
        history.resolve(messagePage([apiMessage(1)], false, false, { beforeSeq: null, afterSeq: 1 }))
        await oldLoad

        expect(messages.ownerId).toBe('B')
        expect(messages.byConversation).toEqual({})
        expect(messages.errors).toEqual({})
        expect(messages.loading).toEqual({})
        expect(messages.initialized).toEqual({})
    })

    it('does not pull full history when a push arrives before the conversation was opened', async () => {
        const { chat, messages } = await prepare(false)
        chat.upsertConversation(conversation)
        const fetchMock = vi.fn()
        vi.stubGlobal('fetch', fetchMock)
        messages.handleFrame(socketFrame('MSG_PUSH', apiMessage(88, '推送消息')))

        expect(messages.byConversation[CONV_ID]).toHaveLength(1)
        expect(messages.byConversation[CONV_ID][0].content.text).toBe('推送消息')
        expect(messages.initialized[CONV_ID]).toBeUndefined()
        expect(fetchMock).not.toHaveBeenCalled()
    })
})
