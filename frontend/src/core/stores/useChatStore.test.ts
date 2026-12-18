import 'fake-indexeddb/auto'
import Dexie from 'dexie'
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { ChatConversation } from '../protocol/types'
import { closeChatStorage, openChatStorage } from '../storage/chatStorageSession'
import { useAuthStore } from './useAuthStore'
import { useChatStore } from './useChatStore'

const ACCOUNT_ID = 'chat-store-test'

function conversation(convId: string, lastSeq: number, preview: string): ChatConversation {
    return {
        convId,
        type: 'SINGLE',
        title: `会话 ${convId}`,
        peerUserId: `peer-${convId}`,
        avatarUrl: null,
        lastSeq,
        lastMsgPreview: preview,
        lastMsgTime: 1000 + lastSeq,
        unreadCount: 0,
        lastReadSeq: lastSeq,
        pinned: false,
        draft: null,
    }
}

function page(conversations: ChatConversation[], nextCursor: string | null) {
    return { conversations, nextCursor }
}

function success(data: unknown, status = 200): Response {
    return Response.json({ success: true, code: '0', message: 'Success', data }, { status })
}

function deferred<T>() {
    let resolve!: (value: T) => void
    const promise = new Promise<T>((promiseResolve) => {
        resolve = promiseResolve
    })
    return { promise, resolve }
}

function bearer(init: RequestInit | undefined): string | undefined {
    return (init?.headers as Record<string, string> | undefined)?.Authorization
}

describe('useChatStore', () => {
    beforeEach(() => {
        setActivePinia(createPinia())
    })

    afterEach(async () => {
        closeChatStorage()
        vi.unstubAllGlobals()
        await Dexie.delete(`echo-chat:${ACCOUNT_ID}`)
    })

    it('does not let a stale conversation list response pollute the next account', async () => {
        const auth = useAuthStore()
        auth.setAuthenticatedUser('A', 'token-a', '用户A', null)
        const chat = useChatStore()
        chat.resetForAccount('A')
        const firstAccount = deferred<Response>()
        vi.stubGlobal('fetch', vi.fn((_url: string, init?: RequestInit) => {
            if (bearer(init) === 'Bearer token-a') {
                return firstAccount.promise
            }
            return Promise.resolve(success(page([conversation('b1', 1, 'B 的消息')], null)))
        }))

        const oldLoad = chat.loadConversations()
        chat.resetForAccount('B')
        auth.setAuthenticatedUser('B', 'token-b', '用户B', null)
        await chat.loadConversations()
        firstAccount.resolve(success(page([conversation('a1', 9, 'A 的旧消息')], null)))
        await oldLoad

        expect(chat.ownerId).toBe('B')
        expect(chat.conversations.map((item) => item.convId)).toEqual(['b1'])
        expect(chat.status).toBe('ready')
    })

    it('does not let an older detail response regress a newer message preview', async () => {
        const auth = useAuthStore()
        auth.setAuthenticatedUser('A', 'token-a', '用户A', null)
        const chat = useChatStore()
        chat.resetForAccount('A')
        const detail = deferred<Response>()
        vi.stubGlobal('fetch', vi.fn(() => detail.promise))

        const load = chat.openConversation('c1')
        chat.upsertConversation(conversation('c1', 3, '更新的消息'))
        detail.resolve(success(conversation('c1', 2, '旧消息')))
        await load

        expect(chat.conversations[0].lastSeq).toBe(3)
        expect(chat.conversations[0].lastMsgPreview).toBe('更新的消息')
    })

    it('loads the next conversation page and exposes retry after a page failure', async () => {
        const auth = useAuthStore()
        auth.setAuthenticatedUser(ACCOUNT_ID, 'token', '当前用户', null)
        const chat = useChatStore()
        chat.resetForAccount(ACCOUNT_ID)
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(success(page([conversation('c1', 1, '第一条')], 'c1')))
            .mockResolvedValueOnce(new Response(null, { status: 503 }))
            .mockResolvedValueOnce(success(page([conversation('c2', 1, '第二条')], null)))
        vi.stubGlobal('fetch', fetchMock)

        await chat.loadConversations()
        await chat.loadConversations(true)
        expect(chat.status).toBe('ready')
        expect(chat.loadMoreError).toBe(true)
        expect(chat.nextCursor).toBe('c1')

        await chat.loadConversations(true)
        expect(fetchMock).toHaveBeenNthCalledWith(3, '/api/v1/conversations?limit=20&cursor=c1', {
            method: 'GET',
            headers: { Authorization: 'Bearer token' },
        })
        expect(chat.conversations.map((item) => item.convId)).toEqual(['c1', 'c2'])
        expect(chat.nextCursor).toBeNull()
        expect(chat.loadingMore).toBe(false)
        expect(chat.loadMoreError).toBe(false)
    })

    it('keeps the list error visible and allows an explicit initial retry', async () => {
        const auth = useAuthStore()
        auth.setAuthenticatedUser(ACCOUNT_ID, 'token', '当前用户', null)
        const chat = useChatStore()
        chat.resetForAccount(ACCOUNT_ID)
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(new Response(null, { status: 503 }))
            .mockResolvedValueOnce(success(page([conversation('c1', 1, '恢复')], null)))
        vi.stubGlobal('fetch', fetchMock)

        await chat.loadConversations()
        expect(chat.status).toBe('error')
        await chat.loadConversations()
        expect(chat.status).toBe('ready')
        expect(chat.conversations).toHaveLength(1)
    })

    it('persists and clears drafts in the active account namespace', async () => {
        await Dexie.delete(`echo-chat:${ACCOUNT_ID}`)
        const storage = openChatStorage(ACCOUNT_ID)
        const chat = useChatStore()
        chat.resetForAccount(ACCOUNT_ID)

        chat.setDraft('c1', '尚未发送的草稿')
        await vi.waitFor(async () => {
            expect((await storage.listDrafts()).map((draft) => draft.text)).toEqual(['尚未发送的草稿'])
        })
        chat.setDraft('c1', '')
        await vi.waitFor(async () => {
            expect(await storage.listDrafts()).toEqual([])
        })
    })
})
