<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import ChatConversationList from '../shared/ChatConversationList.vue'
import ChatTimeline from '../shared/ChatTimeline.vue'
import ChatComposer from '../shared/ChatComposer.vue'
import { useChatSession } from '../../core/composables/useChatSession'
import { useI18n } from 'vue-i18n'
import { useDebouncedSearch } from '../shared/useDebouncedSearch'
import { useAuthStore } from '../../core/stores/useAuthStore'
import { useContactStore } from '../../core/stores/useContactStore'
import DesktopContacts from './DesktopContacts.vue'
import DesktopFriendRequests from './DesktopFriendRequests.vue'
import { useFriendRequestStore } from '../../core/stores/useFriendRequestStore'

type DesktopNavTab = 'messages' | 'contacts'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const contactStore = useContactStore()
const { chat, messages, convId, conversation, draft } = useChatSession()
const { t } = useI18n()
const conversations = computed(() => chat.sortedConversations)
const searchQuery = ref('')
const debouncedSearchQuery = useDebouncedSearch(searchQuery)
const isLoggingOut = ref(false)
const searchInput = ref<HTMLInputElement | null>(null)
const isDetailsOpen = ref(false)
const activeNav = computed<DesktopNavTab>(() => {
  const contactsRoute = route.path === '/contacts' || route.path === '/m/tabs/contacts'
  return contactsRoute ? 'contacts' : 'messages'
})
const friendRequestsOpen = ref(false)

watch(() => route.fullPath, () => { friendRequestsOpen.value = false })
watch(() => authStore.userId, () => {
  contactStore.clear()
  useFriendRequestStore().clear()
})

const activeConversationId = computed(() => {
  const routeConversationId = route.params.convId
  return typeof routeConversationId === 'string' ? routeConversationId : null
})

const activeConversation = conversation

const filteredConversations = computed(() => {
  const query = debouncedSearchQuery.value.trim()
  if (query.length === 0) {
    return conversations.value
  }

  const normalizedQuery = query.toLocaleLowerCase()
  return conversations.value.filter((conversation) =>
    `${conversation.title} ${conversation.lastMsgPreview ?? ''}`.toLocaleLowerCase().includes(normalizedQuery),
  )
})

function switchNav(tab: DesktopNavTab) {
  isDetailsOpen.value = false
  friendRequestsOpen.value = false
  void router.push(tab === 'contacts' ? '/contacts' : '/chat')
}

async function selectConversation(conversationId: string) {
  await router.push(`/chat/${encodeURIComponent(conversationId)}`)
}

function focusSearch() {
  searchInput.value?.focus()
}

async function openFriendRequests() {
  await router.push('/contacts')
  friendRequestsOpen.value = true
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
  <main class="desktop-shell">
    <section class="desktop-window" aria-label="回声消息">
      <nav class="desktop-rail" aria-label="主导航">
        <RouterLink to="/chat" class="rail-brand" aria-label="回声首页" @click="switchNav('messages')">
          回
        </RouterLink>
        <button
          type="button"
          class="rail-action"
          :class="{ 'is-active': activeNav === 'messages' }"
          aria-label="消息"
          @click="switchNav('messages')"
        >
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="M20 11.5a7.5 7.5 0 0 1-7.5 7.5H7l-4 2 1.4-4.1A7.5 7.5 0 1 1 20 11.5Z" />
          </svg>
        </button>
        <button
          type="button"
          class="rail-action"
          :class="{ 'is-active': activeNav === 'contacts' }"
          aria-label="联系人"
          @click="switchNav('contacts')"
        >
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
            <circle cx="9" cy="7" r="4" />
            <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
            <path d="M16 3.13a4 4 0 0 1 0 7.75" />
          </svg>
        </button>
        <button
          type="button"
          class="rail-account"
          :aria-label="authStore.displayName ?? '账户'"
          :title="authStore.displayName ?? undefined"
          :disabled="isLoggingOut"
          @click="logout"
        >
          <img v-if="authStore.avatarUrl" :src="authStore.avatarUrl" alt="" />
          <span v-else>{{ authStore.displayName?.slice(0, 1) ?? '回' }}</span>
        </button>
      </nav>

      <aside
        class="desktop-sessions" :class="{ 'contacts-mode': activeNav === 'contacts' }"
        :aria-label="activeNav === 'messages' ? '会话列表' : '联系人'"
      >
        <DesktopContacts v-if="activeNav === 'contacts'" @requests="openFriendRequests" />
        <template v-else>
        <header class="session-search-row">
          <label class="session-search">
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <circle cx="10.8" cy="10.8" r="6.8" />
              <path d="m16 16 4.5 4.5" />
            </svg>
            <input
              ref="searchInput"
              v-model="searchQuery"
              type="search"
              placeholder="搜索会话"
              aria-label="搜索会话"
            />
          </label>
        </header>

        <div v-if="activeNav === 'messages'" class="session-list-scroll">
          <ChatConversationList
            :conversations="filteredConversations"
            :active-conversation-id="activeConversationId"
            variant="desktop"
            :loading="chat.status === 'idle' || chat.status === 'loading'"
            :error="chat.status === 'error'"
            :has-more="chat.nextCursor !== null"
            :loading-more="chat.loadingMore"
            :load-more-error="chat.loadMoreError"
            @select="selectConversation"
            @retry="chat.loadConversations()"
            @load-more="chat.loadConversations(true)"
          />
        </div>

        </template>
      </aside>

      <section v-if="activeNav === 'contacts' && friendRequestsOpen" class="desktop-chat-stage" aria-label="好友申请">
        <header class="desktop-chat-header">
          <div class="header-person">
            <span class="header-person-copy">
              <span class="header-name">好友申请</span>
            </span>
          </div>
          <button type="button" class="header-action" @click="friendRequestsOpen = false">返回</button>
        </header>

        <DesktopFriendRequests />
      </section>

      <section v-else-if="activeNav === 'messages' && activeConversation" class="desktop-chat-stage">
        <header class="desktop-chat-header">
          <div class="header-person">
            <span class="header-avatar" aria-hidden="true">{{ activeConversation.title.slice(0, 1) }}</span>
            <span class="header-person-copy">
              <span class="header-name">{{ activeConversation.title }}</span>
              <span v-if="messages.connected === false" class="header-status">{{ t('chat.disconnected') }}</span>
            </span>
          </div>
          <div class="header-actions">
            <button type="button" class="header-action" aria-label="搜索会话" @click="focusSearch">
              <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <circle cx="10.8" cy="10.8" r="6.8" />
                <path d="m16 16 4.5 4.5" />
              </svg>
            </button>
            <button
              type="button"
              class="header-action"
              :aria-label="isDetailsOpen ? '关闭会话详情' : '打开会话详情'"
              @click="isDetailsOpen = !isDetailsOpen"
            >
              <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <circle cx="12" cy="12" r="9" />
                <path d="M12 11v5m0-8h.01" />
              </svg>
            </button>
          </div>
        </header>

        <ChatTimeline v-if="convId" :conv-id="convId" />
        <div v-if="convId" class="desktop-composer">
          <ChatComposer v-model="draft" @send="messages.sendText(convId)" />
        </div>
      </section>

      <section v-else class="desktop-empty-stage">
        <div>
          <p>{{ chat.detailError ? t('chat.loadFailed') : t('chat.select') }}</p>
          <button v-if="convId && chat.detailError" type="button" @click="chat.openConversation(convId)">
            {{ t('chat.retry') }}
          </button>
        </div>
      </section>

      <aside
        v-if="activeNav === 'messages' && isDetailsOpen && activeConversation"
        class="desktop-details"
        aria-label="会话详情"
      >
        <header class="details-heading">
          <h2>会话详情</h2>
          <button
            type="button"
            class="header-action"
            aria-label="关闭会话详情"
            @click="isDetailsOpen = false"
          >
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path d="m6 6 12 12M18 6 6 18" />
            </svg>
          </button>
        </header>
        <section class="details-person">
          <span class="details-avatar" aria-hidden="true">{{ activeConversation.title.slice(0, 1) }}</span>
          <h3>{{ activeConversation.title }}</h3>
          <p>{{ activeConversation.peerUserId }}</p>
        </section>
        <dl class="details-list">
          <div>
            <dt>会话</dt>
            <dd>{{ activeConversation.convId }}</dd>
          </div>
          <div>
            <dt>未读消息</dt>
            <dd>{{ activeConversation.unreadCount }}</dd>
          </div>
        </dl>
      </aside>
    </section>
  </main>
</template>

<style scoped>
.desktop-shell {
  display: grid;
  width: 100vw;
  height: 100vh;
  height: 100dvh;
  min-height: 100dvh;
  overflow: hidden;
  background: var(--color-surface-solid);
  color: var(--color-ink);
  font-family: var(--font-family-system);
}

.desktop-window {
  position: relative;
  display: grid;
  width: 100%;
  height: 100%;
  min-height: 0;
  grid-template-columns: 68px 300px minmax(0, 1fr);
  overflow: hidden;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-card);
  background: var(--color-surface-solid);
  box-shadow: var(--shadow-card);
}

.desktop-rail {
  display: flex;
  align-items: center;
  flex-direction: column;
  gap: 18px;
  padding: 20px 0;
  border-right: 1px solid var(--color-hairline);
  background: var(--color-air);
}

.rail-brand,
.rail-action,
.rail-account {
  display: grid;
  width: 40px;
  height: 40px;
  flex: 0 0 40px;
  place-items: center;
  border: 0;
  border-radius: var(--radius-control);
  color: var(--color-ink);
}

.rail-brand {
  margin-bottom: 8px;
  background: var(--color-tile);
  font-size: 19px;
  font-weight: 650;
}

.rail-action {
  background: transparent;
  cursor: pointer;
}

.rail-action.is-active {
  background: var(--color-tile);
}

.rail-action svg {
  width: 20px;
  height: 20px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.6;
}

.rail-account {
  margin-top: auto;
  padding: 0;
  overflow: hidden;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-circle);
  background: var(--color-surface-solid);
  font-size: 13px;
  font-weight: 600;
  cursor: default;
}

.rail-account img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.desktop-sessions {
  display: grid;
  min-width: 0;
  grid-template-rows: 64px minmax(0, 1fr);
  border-right: 1px solid var(--color-hairline);
  background: var(--color-surface);
}

.desktop-sessions.contacts-mode {
  grid-template-rows: minmax(0, 1fr);
}

.session-search-row {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 8px;
  padding: 0 14px;
  border-bottom: 1px solid var(--color-hairline);
}

.session-search {
  display: flex;
  width: 100%;
  height: 36px;
  align-items: center;
  gap: 8px;
  margin: 0;
  padding: 0 11px;
  border-radius: var(--radius-pill);
  background: var(--color-tile);
  color: var(--color-titanium);
}

.session-search svg {
  width: 15px;
  height: 15px;
  flex: 0 0 15px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-width: 1.6;
}

.session-search input {
  width: 100%;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--color-ink);
  font: inherit;
  font-size: 13px;
}

.session-search input::placeholder {
  color: var(--color-titanium-secondary);
}

.session-list-scroll {
  min-height: 0;
  overflow-y: auto;
  padding: 8px;
}

.desktop-chat-stage {
  display: grid;
  min-width: 0;
  min-height: 0;
  grid-template-rows: 64px minmax(0, 1fr) auto;
  background: var(--color-surface-solid);
}

.desktop-message-scroll {
  min-height: 0;
  overflow-y: auto;
}

.desktop-chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 22px;
  border-bottom: 1px solid var(--color-hairline);
  background: var(--color-surface);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
}

.header-person {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 11px;
}

.header-avatar,
.details-avatar {
  display: grid;
  flex: 0 0 auto;
  place-items: center;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-circle);
  background: var(--color-tile);
  color: var(--color-ink);
  font-weight: 600;
}

.header-avatar {
  width: 38px;
  height: 38px;
  font-size: 14px;
}

.header-person-copy {
  display: grid;
  min-width: 0;
  gap: 3px;
}

.header-name {
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.header-status {
  color: var(--color-titanium);
  font-size: 12px;
}

.header-actions {
  display: flex;
  flex: 0 0 auto;
  gap: 7px;
}

.header-action {
  display: grid;
  width: 38px;
  height: 38px;
  place-items: center;
  border: 0;
  border-radius: var(--radius-circle);
  background: transparent;
  color: var(--color-ink);
  cursor: pointer;
}

.header-action:hover {
  background: var(--color-tile);
}

.header-action svg {
  width: 19px;
  height: 19px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.6;
}

.desktop-composer {
  padding: 12px 24px 20px;
  border-top: 1px solid var(--color-hairline);
}

.desktop-composer :deep(.composer) {
  border: 1px solid var(--color-hairline);
  background: var(--color-tile);
}

.desktop-composer :deep(.composer:focus-within) {
  border-color: var(--color-focus);
}

.desktop-empty-stage {
  display: grid;
  place-items: center;
  color: var(--color-titanium);
}

.desktop-empty-stage p {
  margin: 0;
  font-size: 15px;
}

.desktop-details {
  position: absolute;
  z-index: 3;
  top: 0;
  right: 0;
  bottom: 0;
  width: 280px;
  padding: 18px;
  border-left: 1px solid var(--color-hairline);
  background: var(--color-surface-solid);
}

.details-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.details-heading h2 {
  margin: 0;
  color: var(--color-titanium);
  font-size: 13px;
  font-weight: 550;
}

.details-person {
  display: grid;
  justify-items: center;
  padding: 34px 0 24px;
  border-bottom: 1px solid var(--color-hairline);
  text-align: center;
}

.details-avatar {
  width: 64px;
  height: 64px;
  font-size: 23px;
}

.details-person h3 {
  margin: 12px 0 4px;
  font-size: 16px;
  font-weight: 600;
}

.details-person p {
  margin: 0;
  color: var(--color-titanium);
  font-size: 13px;
}

.details-list {
  display: grid;
  gap: 14px;
  margin: 0;
  padding: 20px 0;
}

.details-list div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 13px;
}

.details-list dt {
  color: var(--color-titanium);
}

.details-list dd {
  margin: 0;
  color: var(--color-ink);
}

@media (min-width: 768px) and (max-width: 1023px) {
  .desktop-window {
    grid-template-columns: 58px 260px minmax(0, 1fr);
  }

  .desktop-details {
    width: 250px;
  }
}
</style>
