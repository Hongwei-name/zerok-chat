import { computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useChatStore } from '../stores/useChatStore'
import { useMessageStore } from '../stores/useMessageStore'

export function useChatSession() {
    const route = useRoute()
    const chat = useChatStore()
    const messages = useMessageStore()
    const convId = computed(() => typeof route.params.convId === 'string' ? route.params.convId : null)
    const conversation = computed(() => chat.conversations.find((item) => item.convId === convId.value))
    const draft = computed({
        get: () => chat.drafts[convId.value ?? ''] ?? '',
        set: (value: string) => {
            if (convId.value !== null) {
                chat.setDraft(convId.value, value)
            }
        },
    })
    watch(convId, (value) => {
        chat.activeConvId = value
        if (value === null) {
            return
        }
        void chat.openConversation(value)
        if (messages.byConversation[value] === undefined) {
            void messages.loadHistory(value)
            return
        }
        void messages.catchUp(value)
    }, { immediate: true })
    return { chat, messages, convId, conversation, draft }
}
