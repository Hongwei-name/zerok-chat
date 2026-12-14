import { defineStore } from 'pinia'
import * as chatApi from '../api/chatApi'
import type { ChatConversation } from '../protocol/types'

export const useChatStore = defineStore('chat', {
    state: () => ({
        conversations: [] as ChatConversation[],
        activeConvId: null as string | null,
        drafts: {} as Record<string, string>,
        status: 'idle' as 'idle' | 'loading' | 'ready' | 'error',
        nextCursor: null as string | null,
        detailError: null as string | null,
        returnPath: '/m/tabs/sessions',
    }),
    getters: {
        sortedConversations: (state) => [...state.conversations].sort((left, right) =>
            Number(right.pinned) - Number(left.pinned) || (right.lastMsgTime ?? 0) - (left.lastMsgTime ?? 0)),
    },
    actions: {
        upsertConversation(conversation: ChatConversation) {
            const index = this.conversations.findIndex((item) => item.convId === conversation.convId)
            if (index < 0) {
                this.conversations.push(conversation)
                return
            }
            this.conversations[index] = conversation
        },
        async loadConversations(more = false) {
            if (this.status === 'loading') {
                return
            }
            this.status = 'loading'
            try {
                const page = await chatApi.listConversations(more ? this.nextCursor ?? undefined : undefined)
                page.conversations.forEach(this.upsertConversation)
                this.nextCursor = page.nextCursor
                this.status = 'ready'
            } catch {
                this.status = 'error'
            }
        },
        async openConversation(convId: string) {
            this.activeConvId = convId
            this.detailError = null
            try {
                this.upsertConversation(await chatApi.getConversation(convId))
            } catch {
                this.detailError = convId
            }
        },
        async createDirect(userId: string): Promise<string> {
            const conversation = await chatApi.createDirectConversation(userId)
            this.upsertConversation(conversation)
            return conversation.convId
        },
        setDraft(convId: string, value: string) {
            this.drafts[convId] = value
        },
        clear() {
            this.$reset()
        },
    },
})
