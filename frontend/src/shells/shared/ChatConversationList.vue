<script setup lang="ts">
import { computed } from 'vue'
import type { ChatConversation } from '../../core/protocol/types'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()

function formatTime(time: number | null) {
    return time === null ? '' : new Intl.DateTimeFormat(undefined, {
        hour: '2-digit', minute: '2-digit',
    }).format(time)
}

const props = defineProps<{
    conversations: ChatConversation[]
    activeConversationId: string | null
    variant: 'desktop' | 'mobile'
    loading: boolean
    error: boolean
    hasMore: boolean
    loadingMore: boolean
    loadMoreError: boolean
}>()

const emit = defineEmits<{
    select: [conversationId: string]
    retry: []
    loadMore: []
}>()

const loadMoreLabel = computed(() => {
    if (props.loadingMore) {
        return t('chat.loading')
    }
    if (props.loadMoreError) {
        return t('chat.retry')
    }
    return t('chat.more')
})
</script>

<template>
  <div v-if="error" class="conversation-error" role="alert">
    <span>{{ t('chat.listLoadFailed') }}</span>
    <button type="button" @click="emit('retry')">{{ t('chat.retry') }}</button>
  </div>
  <div v-if="conversations.length > 0" class="conversation-list">
    <button
      v-for="conversation in conversations"
      :key="conversation.convId"
      type="button"
      :class="[
        'conversation-row',
        `conversation-row--${variant}`,
        { 'is-active': conversation.convId === activeConversationId },
      ]"
      :aria-current="conversation.convId === activeConversationId ? 'page' : undefined"
      @click="emit('select', conversation.convId)"
    >
      <span class="conversation-avatar" aria-hidden="true">
        <img v-if="conversation.avatarUrl" :src="conversation.avatarUrl" alt="" loading="lazy" />
        <span v-else>{{ conversation.title.slice(0, 1) }}</span>
      </span>
      <span class="conversation-copy">
        <span class="conversation-heading">
          <span class="conversation-title">{{ conversation.title }}</span>
          <time class="conversation-time">{{ formatTime(conversation.lastMsgTime) }}</time>
        </span>
        <span class="conversation-preview">{{ conversation.lastMsgPreview ?? t('chat.empty') }}</span>
      </span>
      <span
        v-if="conversation.unreadCount > 0"
        class="conversation-unread"
        :aria-label="`${conversation.unreadCount} 条未读消息`"
      >
        {{ conversation.unreadCount }}
      </span>
    </button>
  </div>

  <p v-else-if="loading" class="conversation-empty">{{ t('chat.loading') }}</p>
  <p v-else-if="error === false" class="conversation-empty">{{ t('chat.noConversations') }}</p>
  <div v-if="hasMore" class="conversation-footer">
    <button type="button" :disabled="loadingMore" @click="emit('loadMore')">
      {{ loadMoreLabel }}
    </button>
  </div>
</template>

<style scoped>
.conversation-list {
  display: grid;
  align-content: start;
  gap: 2px;
}

.conversation-row {
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr) auto;
  align-items: center;
  gap: 11px;
  min-width: 0;
  padding: 10px 11px;
  border: 0;
  border-radius: var(--radius-control);
  background: transparent;
  color: var(--color-ink);
  cursor: pointer;
  text-align: left;
  transition: background-color 0.16s ease;
}

.conversation-row:hover,
.conversation-row.is-active {
  background: var(--color-tile);
  color: var(--color-ink);
}

.conversation-row.is-active .conversation-preview,
.conversation-row.is-active .conversation-time {
    color: inherit;
}

.conversation-avatar img {
    width: 100%;
    height: 100%;
    border-radius: 50%;
    object-fit: cover;
}

.conversation-row--mobile {
  grid-template-columns: 48px minmax(0, 1fr) auto;
  gap: 12px;
  padding: 12px 4px;
  border-radius: var(--radius-none);
  border-bottom: 1px solid var(--color-hairline);
}

.conversation-row--mobile:hover,
.conversation-row--mobile.is-active {
  background: transparent;
}

.conversation-avatar {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-brand-mark);
  background: var(--color-surface-solid);
  color: var(--color-ink);
  font-size: 15px;
  font-weight: 600;
}

.conversation-row--mobile .conversation-avatar {
  width: 48px;
  height: 48px;
  border-radius: var(--radius-brand-mark);
  font-size: 16px;
}

.conversation-copy {
  display: grid;
  min-width: 0;
  gap: 4px;
}

.conversation-heading {
  display: flex;
  min-width: 0;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.conversation-title {
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conversation-time {
  flex: 0 0 auto;
  color: var(--color-titanium-secondary);
  font-size: 12px;
}

.conversation-preview {
  overflow: hidden;
  color: var(--color-titanium);
  font-size: 13px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conversation-unread {
  display: grid;
  min-width: 20px;
  height: 20px;
  place-items: center;
  padding: 0 6px;
  border-radius: var(--radius-pill);
  background: var(--color-tile);
  color: var(--color-titanium);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.conversation-empty {
  margin: 0;
  padding: 36px 12px;
  color: var(--color-titanium);
  font-size: 14px;
  text-align: center;
}
.conversation-error {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin: 6px 4px 10px;
  color: var(--color-titanium);
  font-size: 12px;
}
.conversation-error button,
.conversation-footer button {
  min-height: 32px;
  padding: 0 12px;
  border: 0;
  border-radius: var(--radius-pill);
  background: var(--color-tile);
  color: var(--color-ink);
  cursor: pointer;
  font: inherit;
  font-size: 12px;
}
.conversation-footer {
  display: flex;
  justify-content: center;
  padding: 8px 0;
}
.conversation-footer button:disabled {
  cursor: wait;
  opacity: 0.6;
}
</style>
