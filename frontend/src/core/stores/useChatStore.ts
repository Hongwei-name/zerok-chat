import { defineStore } from 'pinia'
import type { ChatConversation } from '../protocol/types'

export const useChatStore = defineStore('chat', {
  state: () => ({
    conversations: [] as ChatConversation[],
    activeConvId: null as string | null,
  }),
  actions: {
    setActiveConversation(convId: string | null) {
      this.activeConvId = convId
    },
    replaceConversations(conversations: ChatConversation[]) {
      this.conversations = conversations
    },
  },
})
