import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useContactStore } from '../../core/stores/useContactStore'
import { useAuthStore } from '../../core/stores/useAuthStore'

const MAX_USER_ID = 9223372036854775807n

export function useDirectContact() {
    const route = useRoute()
    const router = useRouter()
    const contacts = useContactStore()
    const auth = useAuthStore()
    const targetId = computed(() => typeof route.params.userId === 'string' ? route.params.userId : '')
    const validTarget = computed(() => /^[1-9]\d{0,18}$/.test(targetId.value)
        && BigInt(targetId.value) <= MAX_USER_ID)
    const contact = computed(() => contacts.contacts.find((item) => item.userId === targetId.value))
    const title = computed(() => contact.value?.nickname ?? `用户 ${targetId.value}`)

    async function load() {
        if (validTarget.value === false) {
            return
        }
        await contacts.loadContacts()
        if (auth.isAuthenticated === false) {
            await router.replace('/auth')
        }
    }

    watch([() => auth.userId, targetId], () => { void load() }, { immediate: true })

    return { contacts, targetId, validTarget, contact, title, load }
}
