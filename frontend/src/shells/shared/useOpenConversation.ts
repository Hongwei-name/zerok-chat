import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useChatStore } from '../../core/stores/useChatStore'
import { useDeviceShell } from '../../core/composables/useDeviceShell'

export function useOpenConversation() {
    const router = useRouter()
    const chat = useChatStore()
    const { isMobile } = useDeviceShell()
    const opening = ref(false)
    const failed = ref(false)
    async function openConversation(userId: string) {
        if (opening.value) {
            return
        }
        opening.value = true
        failed.value = false
        try {
            const convId = await chat.createDirect(userId)
            chat.returnPath = '/m/tabs/contacts'
            const prefix = isMobile.value ? '/m/chat' : '/chat'
            await router.push(`${prefix}/${encodeURIComponent(convId)}`)
        } catch {
            failed.value = true
        } finally {
            opening.value = false
        }
    }
    return { opening, failed, openConversation }
}
