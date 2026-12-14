import { watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../core/stores/useAuthStore'
import { useFriendRequestStore } from '../../core/stores/useFriendRequestStore'

export function useFriendRequests() {
    const store = useFriendRequestStore()
    const authStore = useAuthStore()
    const router = useRouter()

    watch(() => authStore.userId, (userId) => {
        if (store.ownerId !== userId) {
            store.clear()
        }
        if (userId !== null) {
            void store.loadRequests()
        }
    }, { immediate: true })

    watch(() => authStore.isAuthenticated, (authenticated) => {
        if (authenticated === false) {
            store.clear()
            void router.replace('/auth')
        }
    })

    return store
}
