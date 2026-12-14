<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import ChatConversationList from '../shared/ChatConversationList.vue'
import ContactList from '../shared/ContactList.vue'
import MobileFriendRequests from './MobileFriendRequests.vue'
import type { ChatConversation } from '../shared/chatTypes'
import { useDebouncedSearch } from '../shared/useDebouncedSearch'
import { useContactStore } from '../../core/stores/useContactStore'
import { useAuthStore } from '../../core/stores/useAuthStore'
import { useFriendRequestStore } from '../../core/stores/useFriendRequestStore'

type MobileTab = 'sessions' | 'contacts' | 'profile'

const route = useRoute()
const router = useRouter()
const { t } = useI18n()
const authStore = useAuthStore()
const contactStore = useContactStore()
const conversations = ref<ChatConversation[]>([])
const searchQuery = ref('')
const debouncedSearchQuery = useDebouncedSearch(searchQuery)
const isLoggingOut = ref(false)
const friendRequestsOpen = ref(false)

const activeTab = computed<MobileTab>(() => {
  if (route.path === '/m/tabs/contacts') {
    return 'contacts'
  }
  if (route.path === '/m/tabs/profile') {
    return 'profile'
  }

  return 'sessions'
})

const activeConversationId = computed(() => {
  if (route.path.startsWith('/m/chat/') && typeof route.params.convId === 'string') {
    return route.params.convId
  }

  return null
})

const activeConversation = computed<ChatConversation | null>(
  () => conversations.value.find((conversation) => conversation.convId === activeConversationId.value)
    ?? null,
)

const filteredConversations = computed(() => {
  const query = debouncedSearchQuery.value.trim()
  if (query.length === 0) {
    return conversations.value
  }

  const normalizedQuery = query.toLocaleLowerCase()
  return conversations.value.filter((conversation) =>
    `${conversation.title} ${conversation.lastMessage}`.toLocaleLowerCase().includes(normalizedQuery),
  )
})

const pageTitle = computed(() => {
  if (activeTab.value === 'contacts') {
    return '通讯录'
  }
  if (activeTab.value === 'profile') {
    return '我的'
  }

  return '消息'
})

watch(
  activeTab,
  (tab) => {
    if (tab === 'contacts') {
      void loadContacts()
    }
  },
  { immediate: true },
)

async function loadContacts() {
  await contactStore.loadContacts()
  if (!authStore.isAuthenticated) {
    await router.replace('/auth')
  }
}

async function openConversation(conversationId: string) {
  await router.push(`/m/chat/${encodeURIComponent(conversationId)}`)
}

async function returnToSessions() {
  await router.push('/m/tabs/sessions')
}

async function selectTab(tab: MobileTab) {
  friendRequestsOpen.value = false
  await router.push(`/m/tabs/${tab}`)
}

async function logout() {
  if (isLoggingOut.value) {
    return
  }

  isLoggingOut.value = true
  try {
    await authStore.logout()
    contactStore.clear()
    useFriendRequestStore().clear()
    await router.replace('/auth')
  } catch {
    ElMessage.error('退出失败，请重试')
  } finally {
    isLoggingOut.value = false
  }
}
</script>

<template>
  <main class="mobile-shell">
    <section v-if="activeConversation" class="mobile-chat-page">
      <header class="mobile-chat-header">
        <button type="button" class="mobile-back" aria-label="返回消息" @click="returnToSessions">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="m15 18-6-6 6-6" />
          </svg>
        </button>
        <div class="mobile-chat-person">
          <span class="mobile-chat-avatar" aria-hidden="true">
            {{ activeConversation.avatar }}
          </span>
          <span class="mobile-chat-person-copy">
            <span class="mobile-chat-name">{{ activeConversation.title }}</span>
            <span class="mobile-chat-status">{{ activeConversation.status }}</span>
          </span>
        </div>
      </header>

      <div class="mobile-message-scroll"></div>
    </section>

    <MobileFriendRequests
      v-else-if="activeTab === 'contacts' && friendRequestsOpen"
      @back="friendRequestsOpen = false"
    />

    <template v-else>
      <section class="mobile-root-page" :class="{ 'without-search': activeTab !== 'sessions' }">
        <header class="mobile-page-header">
          <h1>{{ pageTitle }}</h1>
          <span v-if="activeTab === 'sessions'" class="session-count">
            {{ conversations.length }}
          </span>
        </header>

        <label v-if="activeTab === 'sessions'" class="mobile-search">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <circle cx="10.8" cy="10.8" r="6.8" />
            <path d="m16 16 4.5 4.5" />
          </svg>
          <input
            v-model="searchQuery"
            type="search"
            placeholder="搜索会话"
            aria-label="搜索会话"
          />
        </label>

        <div class="mobile-main-scroll">
          <ChatConversationList
            v-if="activeTab === 'sessions'"
            :conversations="filteredConversations"
            :active-conversation-id="null"
            variant="mobile"
            @select="openConversation"
          />
          <template v-else-if="activeTab === 'contacts'">
            <button type="button" class="friend-requests-entry" @click="friendRequestsOpen = true">
              <span>好友申请</span>
              <span aria-hidden="true">›</span>
            </button>
            <ContactList
              :contacts="contactStore.contacts"
              :status="contactStore.status"
              :error-code="contactStore.errorCode"
              @retry="loadContacts"
            />
          </template>
          <section v-else class="mobile-profile-card">
            <span class="profile-avatar" aria-hidden="true">
              <img v-if="authStore.avatarUrl" :src="authStore.avatarUrl" alt="" />
              <span v-else>{{ authStore.displayName?.slice(0, 1) ?? '回' }}</span>
            </span>
            <span class="profile-copy">
              <span class="profile-label">
                {{ authStore.displayName ?? t('profile.unknownName') }}
              </span>
              <span class="profile-user-id">
                {{ t('profile.account') }} · {{ authStore.userId }}
              </span>
            </span>
            <button
              type="button"
              class="profile-logout"
              :disabled="isLoggingOut"
              @click="logout"
            >
              退出登录
            </button>
          </section>
        </div>
      </section>

      <nav class="mobile-tabs" aria-label="主导航">
        <button
          type="button"
          :class="['mobile-tab', { 'is-active': activeTab === 'sessions' }]"
          :aria-current="activeTab === 'sessions' ? 'page' : undefined"
          @click="selectTab('sessions')"
        >
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="M20 11.5a7.5 7.5 0 0 1-7.5 7.5H7l-4 2 1.4-4.1A7.5 7.5 0 1 1 20 11.5Z" />
          </svg>
          <span>消息</span>
        </button>
        <button
          type="button"
          :class="['mobile-tab', { 'is-active': activeTab === 'contacts' }]"
          :aria-current="activeTab === 'contacts' ? 'page' : undefined"
          @click="selectTab('contacts')"
        >
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <circle cx="9" cy="8" r="3" />
            <path d="M3.5 20v-1a5.5 5.5 0 0 1 11 0v1Zm13-10a3 3 0 1 0 0-6m1 9a5.5 5.5 0 0 1 3 5v1" />
          </svg>
          <span>通讯录</span>
        </button>
        <button
          type="button"
          :class="['mobile-tab', { 'is-active': activeTab === 'profile' }]"
          :aria-current="activeTab === 'profile' ? 'page' : undefined"
          @click="selectTab('profile')"
        >
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <circle cx="12" cy="8" r="3.5" />
            <path d="M4.5 20a7.5 7.5 0 0 1 15 0" />
          </svg>
          <span>我的</span>
        </button>
      </nav>
    </template>
  </main>
</template>

<style scoped>
.mobile-shell {
  position: relative;
  width: 100%;
  height: 100dvh;
  overflow: hidden;
  background:
    radial-gradient(ellipse at 12% 10%, var(--color-air-ice-glow), transparent 36%),
    radial-gradient(ellipse at 88% 90%, var(--color-air-mint-glow), transparent 34%),
    var(--color-air);
  color: var(--color-ink);
  font-family: var(--font-family-system);
}

.mobile-root-page {
  display: grid;
  height: 100%;
  grid-template-rows: auto auto minmax(0, 1fr);
  padding-top: max(12px, env(safe-area-inset-top, 0px));
}

.mobile-root-page.without-search {
    grid-template-rows: auto minmax(0, 1fr);
}

.mobile-page-header {
  display: flex;
  align-items: baseline;
  gap: 9px;
  padding: 18px 20px 14px;
}

.mobile-page-header h1 {
  margin: 0;
  font-size: 32px;
  font-weight: 700;
}

.session-count {
  color: var(--color-titanium-secondary);
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}

.mobile-search {
  display: flex;
  height: 42px;
  align-items: center;
  gap: 9px;
  margin: 0 16px 16px;
  padding: 0 13px;
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  color: var(--color-titanium);
}

.mobile-search svg {
  width: 16px;
  height: 16px;
  flex: 0 0 16px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-width: 1.6;
}

.mobile-search input {
  width: 100%;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--color-ink);
  font: inherit;
  font-size: 14px;
}

.mobile-search input::placeholder {
  color: var(--color-titanium-secondary);
}

.mobile-main-scroll {
  min-height: 0;
  overflow-y: auto;
  padding: 6px 16px 112px;
}

.mobile-profile-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px;
  border-radius: var(--radius-card-compact);
  background: var(--color-surface);
  box-shadow: var(--shadow-card);
}

.friend-requests-entry {
    display: flex;
    width: 100%;
    min-height: 52px;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
    padding: 0 16px;
    border: 1px solid var(--color-hairline);
    border-radius: var(--radius-control);
    background: var(--color-surface);
    color: var(--color-ink);
    font: inherit;
    cursor: pointer;
}

.profile-avatar {
  display: grid;
  width: 52px;
  height: 52px;
  flex: 0 0 52px;
  place-items: center;
  border-radius: var(--radius-circle);
  background: var(--color-tile);
  color: var(--color-ink);
  font-size: 21px;
  font-weight: 600;
}

.profile-avatar img {
  width: 100%;
  height: 100%;
  border-radius: var(--radius-circle);
  object-fit: cover;
}

.profile-copy {
  display: grid;
  min-width: 0;
  flex: 1;
  gap: 4px;
}

.profile-logout {
  min-height: 40px;
  padding: 0 12px;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-control);
  background: var(--color-surface-solid);
  color: var(--color-ink);
  cursor: pointer;
  font: inherit;
  font-size: 13px;
}

.profile-logout:disabled {
  cursor: wait;
  opacity: 0.6;
}

.profile-label {
  color: var(--color-ink);
  font-size: 16px;
  font-weight: 600;
}

.profile-user-id {
  color: var(--color-titanium);
  font-size: 13px;
}

.mobile-tabs {
  position: absolute;
  z-index: 2;
  right: 16px;
  bottom: max(12px, env(safe-area-inset-bottom, 0px));
  left: 16px;
  display: flex;
  min-height: 62px;
  align-items: center;
  gap: 5px;
  padding: 5px;
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  backdrop-filter: blur(24px);
  -webkit-backdrop-filter: blur(24px);
}

.mobile-tab {
  display: flex;
  min-width: 0;
  min-height: 50px;
  flex: 1;
  align-items: center;
  justify-content: center;
  gap: 7px;
  border: 0;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--color-titanium);
  cursor: pointer;
  font: inherit;
  font-size: 12px;
  font-weight: 550;
}

.mobile-tab.is-active {
  background: var(--color-ink);
  color: var(--color-inverse-text);
}

.mobile-tab svg {
  width: 17px;
  height: 17px;
  flex: 0 0 17px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.6;
}

.mobile-chat-page {
  display: grid;
  height: 100%;
  grid-template-rows: auto minmax(0, 1fr) auto;
  padding-top: env(safe-area-inset-top, 0px);
  padding-bottom: env(safe-area-inset-bottom, 0px);
}

.mobile-chat-header {
  display: flex;
  min-height: 60px;
  align-items: center;
  gap: 10px;
  padding: 6px 14px;
  background: var(--color-surface);
  backdrop-filter: blur(22px);
  -webkit-backdrop-filter: blur(22px);
}

.mobile-back {
  display: grid;
  width: 44px;
  height: 44px;
  flex: 0 0 44px;
  place-items: center;
  border: 0;
  border-radius: var(--radius-circle);
  background: transparent;
  color: var(--color-ink);
  cursor: pointer;
}

.mobile-back svg {
  width: 21px;
  height: 21px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.8;
}

.mobile-chat-person {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 10px;
}

.mobile-chat-avatar {
  display: grid;
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  place-items: center;
  border-radius: var(--radius-circle);
  background: var(--color-tile);
  color: var(--color-ink);
  font-size: 14px;
  font-weight: 600;
}

.mobile-chat-person-copy {
  display: grid;
  min-width: 0;
  gap: 2px;
}

.mobile-chat-name {
  overflow: hidden;
  font-size: 15px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mobile-chat-status {
  color: var(--color-titanium);
  font-size: 12px;
}

.mobile-message-scroll {
  min-height: 0;
  overflow-y: auto;
}

.mobile-composer {
  padding: 10px 14px max(10px, env(safe-area-inset-bottom, 0px));
}
</style>
