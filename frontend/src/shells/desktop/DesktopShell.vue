<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ChatComposer from '../shared/ChatComposer.vue'
import ChatConversationList from '../shared/ChatConversationList.vue'
import ChatMessageList from '../shared/ChatMessageList.vue'
import PinnedConversations from '../shared/PinnedConversations.vue'
import {
  appendLocalMessage,
  createChatPreviews,
  matchesConversationSearch,
  type ChatConversationPreview,
} from '../shared/chatFixtures'
import { useDebouncedSearch } from '../shared/useDebouncedSearch'

const route = useRoute()
const router = useRouter()
const conversations = ref(createChatPreviews())
const searchQuery = ref('')
const debouncedSearchQuery = useDebouncedSearch(searchQuery)
const draft = ref('')
const searchInput = ref<HTMLInputElement | null>(null)
const isDetailsOpen = ref(false)

const activeConversationId = computed(() => {
  const routeConversationId = route.params.convId
  if (typeof routeConversationId === 'string') {
    return routeConversationId
  }

  return conversations.value[0]?.convId ?? null
})

const activeConversation = computed<ChatConversationPreview | null>(
  () => conversations.value.find((conversation) => conversation.convId === activeConversationId.value)
    ?? null,
)

const filteredConversations = computed(() => {
  const query = debouncedSearchQuery.value.trim()
  if (query.length === 0) {
    return conversations.value
  }

  return conversations.value.filter((conversation) =>
    matchesConversationSearch(conversation, query),
  )
})

const pinnedConversations = computed(() =>
  filteredConversations.value.filter((conversation) => conversation.pinned),
)

async function selectConversation(conversationId: string) {
  await router.push(`/chat/${encodeURIComponent(conversationId)}`)
}

function focusSearch() {
  searchInput.value?.focus()
}

function sendMessage() {
  const conversation = activeConversation.value
  const message = draft.value.trim()
  if (conversation === null || message.length === 0) {
    return
  }

  appendLocalMessage(conversation, message)
  draft.value = ''
}
</script>

<template>
  <main class="desktop-shell">
    <section class="desktop-window" aria-label="回声消息">
      <nav class="desktop-rail" aria-label="主导航">
        <RouterLink to="/chat" class="rail-brand" aria-label="回声首页">回</RouterLink>
        <RouterLink to="/chat" class="rail-action is-active" aria-label="消息">
          <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="M20 11.5a7.5 7.5 0 0 1-7.5 7.5H7l-4 2 1.4-4.1A7.5 7.5 0 1 1 20 11.5Z" />
          </svg>
        </RouterLink>
        <span class="rail-account" aria-label="回声账户">回</span>
      </nav>

      <aside class="desktop-sessions" aria-label="会话列表">
        <header class="sessions-heading">
          <h1>消息</h1>
          <span>{{ conversations.length }}</span>
        </header>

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

        <div class="pinned-area">
          <PinnedConversations
            :conversations="pinnedConversations"
            :active-conversation-id="activeConversationId"
            @select="selectConversation"
          />
        </div>

        <div class="session-list-scroll">
          <ChatConversationList
            :conversations="filteredConversations"
            :active-conversation-id="activeConversationId"
            variant="desktop"
            @select="selectConversation"
          />
        </div>
      </aside>

      <section v-if="activeConversation" class="desktop-chat-stage">
        <header class="desktop-chat-header">
          <div class="header-person">
            <span class="header-avatar" aria-hidden="true">{{ activeConversation.avatar }}</span>
            <span class="header-person-copy">
              <span class="header-name">{{ activeConversation.title }}</span>
              <span class="header-status">{{ activeConversation.status }}</span>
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

        <div class="desktop-message-scroll">
          <ChatMessageList :messages="activeConversation.messages" />
        </div>
        <div class="desktop-composer">
          <ChatComposer v-model="draft" @send="sendMessage" />
        </div>
      </section>

      <section v-else class="desktop-empty-stage">
        <p>选择一个会话</p>
      </section>

      <aside
        v-if="isDetailsOpen && activeConversation"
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
          <span class="details-avatar" aria-hidden="true">{{ activeConversation.avatar }}</span>
          <h3>{{ activeConversation.title }}</h3>
          <p>{{ activeConversation.role }}</p>
        </section>
        <dl class="details-list">
          <div>
            <dt>状态</dt>
            <dd>{{ activeConversation.status }}</dd>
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
  min-height: 100dvh;
  place-items: center;
  padding: 24px;
  background:
    radial-gradient(ellipse at 12% 14%, var(--color-air-ice-glow), transparent 36%),
    radial-gradient(ellipse at 86% 88%, var(--color-air-mint-glow), transparent 34%),
    var(--color-air);
  color: var(--color-ink);
  font-family: var(--font-family-system);
}

.desktop-window {
  position: relative;
  display: grid;
  width: min(100%, 1240px);
  height: min(88dvh, 860px);
  min-height: 560px;
  grid-template-columns: 68px 300px minmax(0, 1fr);
  overflow: hidden;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-card-compact);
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
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-circle);
  background: var(--color-surface-solid);
  font-size: 13px;
  font-weight: 600;
}

.desktop-sessions {
  display: grid;
  min-width: 0;
  grid-template-rows: auto auto auto minmax(0, 1fr);
  border-right: 1px solid var(--color-hairline);
  background: var(--color-surface);
}

.sessions-heading {
  display: flex;
  align-items: baseline;
  gap: 9px;
  padding: 24px 18px 15px;
}

.sessions-heading h1 {
  margin: 0;
  font-size: 23px;
  font-weight: 650;
}

.sessions-heading span {
  color: var(--color-titanium-secondary);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.session-search {
  display: flex;
  height: 36px;
  align-items: center;
  gap: 8px;
  margin: 0 14px 14px;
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

.pinned-area {
  min-width: 0;
  padding: 0 14px 14px;
  border-bottom: 1px solid var(--color-hairline);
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
  .desktop-shell {
    padding: 16px;
  }

  .desktop-window {
    grid-template-columns: 58px 260px minmax(0, 1fr);
  }

  .desktop-details {
    width: 250px;
  }
}
</style>
