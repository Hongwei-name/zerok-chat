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

const { isMobile } = useDeviceShell()
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const chat = useChatStore()
const messages = useMessageStore()
const shell = computed(() => isMobile.value ? MobileShell : DesktopShell)

watch(() => auth.userId, (userId) => {
    stopChatSocket()
    chat.clear()
    messages.clear()
    useContactStore().clear()
    useFriendRequestStore().clear()
    if (userId === null) {
        void router.replace('/auth')
        return
    }
    void chat.loadConversations()
    startChatSocket(messages.handleFrame, messages.connectionChanged)
}, { immediate: true })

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

onBeforeUnmount(stopChatSocket)
</script>

<template>
    <component :is="shell" />
</template>
