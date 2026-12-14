<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import ContactList from '../shared/ContactList.vue'
import AddFriendModal from '../shared/AddFriendModal.vue'
import MobileFriendRequests from './MobileFriendRequests.vue'
import { useDebouncedSearch } from '../shared/useDebouncedSearch'
import { useContactStore } from '../../core/stores/useContactStore'
import { useAuthStore } from '../../core/stores/useAuthStore'
import { useOpenConversation } from '../shared/useOpenConversation'
import { useI18n } from 'vue-i18n'

const router = useRouter()
const store = useContactStore()
const auth = useAuthStore()
const { t } = useI18n()
const { opening, failed, openConversation } = useOpenConversation()
const search = ref('')
const query = useDebouncedSearch(search)
const adding = ref(false)
const requests = ref(false)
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
    <MobileFriendRequests v-if="requests" @back="requests = false" />
    <section v-else class="mobile-contacts" aria-label="通讯录">
        <header>
            <h1>通讯录</h1>
            <button type="button" @click="adding = true">添加</button>
        </header>
        <label class="contacts-search">
            <input v-model="search" type="search" placeholder="搜索好友" aria-label="搜索好友" />
        </label>
        <div class="contacts-scroll" :aria-busy="opening">
            <p v-if="failed" role="alert">{{ t('chat.openFailed') }}</p>
            <button type="button" class="requests-entry" @click="requests = true">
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
.mobile-contacts {
    display: grid;
    height: 100%;
    min-height: 0;
    grid-template-rows: auto auto minmax(0, 1fr);
    padding-top: max(12px, env(safe-area-inset-top, 0px));
}

header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 20px;
}

h1 {
    margin: 0;
    font-size: 30px;
}

button {
    min-height: 44px;
    padding: 0 12px;
    border: 0;
    border-radius: var(--radius-control);
    background: transparent;
    color: var(--color-ink);
    cursor: pointer;
    font: inherit;
}

.contacts-search {
    display: block;
    padding: 0 16px 12px;
}

input {
    width: 100%;
    min-width: 0;
    height: 42px;
    padding: 0 14px;
    border: 0;
    border-radius: var(--radius-pill);
    background: var(--color-surface);
    color: var(--color-ink);
    font: inherit;
}

.contacts-scroll {
    min-height: 0;
    overflow-y: auto;
    padding: 0 16px 112px;
}

.requests-entry {
    display: flex;
    width: 100%;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 8px;
    border-bottom: 1px solid var(--color-hairline);
    font-size: 14px;
}
</style>
