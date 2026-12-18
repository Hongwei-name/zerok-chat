<script setup lang="ts">
import { computed, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DesktopShell from './desktop/DesktopShell.vue'
import MobileShell from './mobile/MobileShell.vue'
import { useDeviceShell } from '../core/composables/useDeviceShell'
import { useAuthStore } from '../core/stores/useAuthStore'
import { useChatStore } from '../core/stores/useChatStore'
import { useMessageStore } from '../core/stores/useMessageStore'
import { useContactStore } from '../core/stores/useContactStore'
import { useFriendRequestStore } from '../core/stores/useFriendRequestStore'
import { startChatSocket, stopChatSocket } from '../core/socket/chatSocket'
import { closeChatStorage, openChatStorage } from '../core/storage/chatStorageSession'

const { isMobile } = useDeviceShell()
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const chat = useChatStore()
const messages = useMessageStore()
const shell = computed(() => isMobile.value ? MobileShell : DesktopShell)
let activation = 0

watch(() => auth.userId, (userId) => {
    const current = ++activation
    stopChatSocket()
    chat.resetForAccount(userId)
    messages.resetForAccount(userId)
    useContactStore().clear()
    useFriendRequestStore().clear()
    closeChatStorage()
    if (userId === null) {
        void router.replace('/auth')
        return
    }
    const storage = openChatStorage(userId)
    void restoreAndConnect(userId, current, storage)
}, { immediate: true })

async function restoreAndConnect(userId: string, current: number,
        storage: ReturnType<typeof openChatStorage>) {
    try {
        const [storedMessages, outbox, drafts] = await Promise.all([
            storage.listMessages(),
            storage.listOutbox(),
            storage.listDrafts(),
        ])
        if (current !== activation || auth.userId !== userId) {
            return
        }
        messages.restore(storedMessages, outbox)
        chat.restoreDrafts(drafts)
    } catch {
        if (current !== activation || auth.userId !== userId) {
            return
        }
    }
    if (current !== activation || auth.userId !== userId) {
        return
    }
    void chat.loadConversations()
    startChatSocket(messages.handleFrame, messages.connectionChanged)
}

watch([isMobile, () => route.path], ([mobile]) => {
    const convId = typeof route.params.convId === 'string' ? encodeURIComponent(route.params.convId) : null
    let path = route.path
    if (mobile && route.path.startsWith('/m/') === false) {
        path = convId === null ? '/m/tabs/sessions' : `/m/chat/${convId}`
        if (route.path === '/contacts') {
            path = '/m/tabs/contacts'
        }
    }
    if (mobile === false && route.path.startsWith('/m/')) {
        path = convId === null ? '/chat' : `/chat/${convId}`
        if (route.path === '/m/tabs/contacts') {
            path = '/contacts'
        }
    }
    if (path !== route.path) {
        void router.replace({ path, query: route.query, hash: route.hash })
    }
}, { immediate: true })

onBeforeUnmount(() => {
    activation += 1
    stopChatSocket()
    closeChatStorage()
})
</script>

<template>
    <component :is="shell" />
</template>
