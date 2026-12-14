<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import ContactList from '../shared/ContactList.vue'
import AddFriendModal from '../shared/AddFriendModal.vue'
import { useDebouncedSearch } from '../shared/useDebouncedSearch'
import { useContactStore } from '../../core/stores/useContactStore'
import { useAuthStore } from '../../core/stores/useAuthStore'
import { useOpenConversation } from '../shared/useOpenConversation'
import { useI18n } from 'vue-i18n'

const emit = defineEmits<{ requests: [] }>()
const router = useRouter()
const store = useContactStore()
const auth = useAuthStore()
const { t } = useI18n()
const { opening, failed, openConversation } = useOpenConversation()
const search = ref('')
const query = useDebouncedSearch(search)
const adding = ref(false)
const filtered = computed(() => {
    const term = query.value.trim().toLocaleLowerCase()
    return store.contacts.filter((contact) =>
        `${contact.nickname} ${contact.userId}`.toLocaleLowerCase().includes(term),
    )
})

async function load() {
    await store.loadContacts(true)
    if (auth.isAuthenticated === false) {
        await router.replace('/auth')
    }
}

watch(() => auth.userId, () => { void load() }, { immediate: true })
</script>

<template>
    <section class="desktop-contacts" aria-label="联系人">
        <header>
            <input v-model="search" type="search" placeholder="搜索好友" aria-label="搜索好友" />
            <button type="button" aria-label="添加朋友" @click="adding = true">添加</button>
        </header>
        <div class="contacts-scroll" :aria-busy="opening">
            <p v-if="failed" role="alert">{{ t('chat.openFailed') }}</p>
            <button type="button" class="requests-entry" @click="emit('requests')">
                好友申请 <span aria-hidden="true">›</span>
            </button>
            <ContactList
                :contacts="filtered"
                :status="store.status"
                :error-code="store.errorCode"
                :searching="query.trim().length > 0"
                @retry="load"
                @select="openConversation"
            />
        </div>
        <AddFriendModal v-model:open="adding" @submitted="load" />
    </section>
</template>

<style scoped>
.desktop-contacts {
    display: grid;
    min-height: 0;
    height: 100%;
    grid-template-rows: 64px minmax(0, 1fr);
}

header {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 0 14px;
    border-bottom: 1px solid var(--color-hairline);
}

input {
    width: 100%;
    min-width: 0;
    height: 36px;
    padding: 0 12px;
    border: 0;
    border-radius: var(--radius-pill);
    background: var(--color-tile);
    color: var(--color-ink);
    font: inherit;
}

button {
    flex-shrink: 0;
    min-height: 38px;
    border: 0;
    border-radius: var(--radius-control);
    background: transparent;
    color: var(--color-ink);
    cursor: pointer;
    font: inherit;
}

button:hover {
    background: var(--color-tile);
}

.contacts-scroll {
    min-height: 0;
    overflow-y: auto;
    padding: 8px;
}

.requests-entry {
    display: flex;
    width: 100%;
    align-items: center;
    justify-content: space-between;
    padding: 0 12px;
    border-bottom: 1px solid var(--color-hairline);
    font-size: 13px;
}
</style>
