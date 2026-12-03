import { defineStore } from 'pinia'
import type { ChatMessage } from '../protocol/types'

export const useMessageStore = defineStore('messages', {
  state: () => ({
    byConversation: {} as Record<string, ChatMessage[]>,
  }),
  actions: {
    replaceConversationMessages(convId: string, messages: ChatMessage[]) {
      this.byConversation[convId] = messages
    },
  },
})
