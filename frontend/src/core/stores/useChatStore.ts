import { defineStore } from 'pinia'
import * as chatApi from '../api/chatApi'
import type { ChatConversation } from '../protocol/types'
import type { DraftRecord } from '../storage/ChatStorage'
import { getChatStorage } from '../storage/chatStorageSession'

type ConversationStatus = 'idle' | 'loading' | 'ready' | 'error'

function mergeConversation(current: ChatConversation, incoming: ChatConversation): ChatConversation {
    if (incoming.lastSeq >= current.lastSeq) {
        return incoming
    }
    return {
        ...current,
        title: incoming.title,
        peerUserId: incoming.peerUserId,
        avatarUrl: incoming.avatarUrl,
        pinned: incoming.pinned,
        draft: incoming.draft,
        lastReadSeq: Math.max(current.lastReadSeq, incoming.lastReadSeq),
    }
}

export const useChatStore = defineStore('chat', {
    state: () => ({
        conversations: [] as ChatConversation[],
        activeConvId: null as string | null,
        drafts: {} as Record<string, string>,
        status: 'idle' as ConversationStatus,
        nextCursor: null as string | null,
        loadingMore: false,
        loadMoreError: false,
        detailError: null as string | null,
        returnPath: '/m/tabs/sessions',
        ownerId: null as string | null,
        revision: 0,
    }),
    getters: {
        sortedConversations: (state) => [...state.conversations].sort((left, right) =>
            Number(right.pinned) - Number(left.pinned) || (right.lastMsgTime ?? 0) - (left.lastMsgTime ?? 0)),
    },
    actions: {
        resetForAccount(ownerId: string | null) {
            const revision = this.revision + 1
            this.$reset()
            this.revision = revision
            this.ownerId = ownerId
        },
        isCurrent(ownerId: string, revision: number): boolean {
            return this.ownerId === ownerId && this.revision === revision
        },
        upsertConversation(conversation: ChatConversation) {
            const index = this.conversations.findIndex((item) => item.convId === conversation.convId)
            if (index < 0) {
                this.conversations.push(conversation)
                return
            }
            this.conversations[index] = mergeConversation(this.conversations[index], conversation)
        },
        restoreDrafts(drafts: DraftRecord[]) {
            drafts.forEach((draft) => {
                if (draft.text.length > 0) {
                    this.drafts[draft.convId] = draft.text
                }
            })
        },
        async loadConversations(more = false) {
            if (this.ownerId === null) {
                return
            }
            if (more && (this.status !== 'ready' || this.loadingMore || this.nextCursor === null)) {
                return
            }
            if (more === false && this.status === 'loading') {
                return
            }
            const ownerId = this.ownerId
            const revision = this.revision
            const cursor = more ? this.nextCursor ?? undefined : undefined
            if (more) {
                this.loadingMore = true
                this.loadMoreError = false
            } else {
                this.status = 'loading'
            }
            try {
                const page = await chatApi.listConversations(cursor)
                if (this.isCurrent(ownerId, revision) === false) {
                    return
                }
                page.conversations.forEach((conversation) => this.upsertConversation(conversation))
                this.nextCursor = page.nextCursor
                this.status = 'ready'
                this.loadMoreError = false
            } catch {
                if (this.isCurrent(ownerId, revision) === false) {
                    return
                }
                if (more) {
                    this.loadMoreError = true
                } else {
                    this.status = 'error'
                }
            } finally {
                if (this.isCurrent(ownerId, revision)) {
                    this.loadingMore = false
                }
            }
        },
        async openConversation(convId: string) {
            if (this.ownerId === null) {
                return
            }
            const ownerId = this.ownerId
            const revision = this.revision
            this.activeConvId = convId
            this.detailError = null
            try {
                const conversation = await chatApi.getConversation(convId)
                if (this.isCurrent(ownerId, revision)) {
                    this.upsertConversation(conversation)
                }
            } catch {
                if (this.isCurrent(ownerId, revision)) {
                    this.detailError = convId
                }
            }
        },
        async createDirect(userId: string): Promise<string> {
            if (this.ownerId === null) {
                throw new Error('Chat session is not active')
            }
            const ownerId = this.ownerId
            const revision = this.revision
            const conversation = await chatApi.createDirectConversation(userId)
            if (this.isCurrent(ownerId, revision) === false) {
                throw new Error('Chat session changed')
            }
            this.upsertConversation(conversation)
            return conversation.convId
        },
        setDraft(convId: string, value: string) {
            if (this.ownerId === null) {
                return
            }
            const storage = getChatStorage(this.ownerId)
            if (value.length === 0) {
                delete this.drafts[convId]
            } else {
                this.drafts[convId] = value
            }
            const write = value.length === 0
                ? storage?.removeDraft(convId)
                : storage?.putDraft({ convId, text: value, updatedAt: Date.now() })
            void write?.catch(() => {})
        },
        clear() {
            this.resetForAccount(null)
        },
    },
})
