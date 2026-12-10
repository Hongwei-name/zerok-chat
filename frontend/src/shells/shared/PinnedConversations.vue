<script setup lang="ts">
import type { ChatConversationPreview } from './chatFixtures'

defineProps<{
  conversations: ChatConversationPreview[]
  activeConversationId: string | null
}>()

const emit = defineEmits<{
  select: [conversationId: string]
}>()
</script>

<template>
  <section v-if="conversations.length > 0" class="pinned-section" aria-label="置顶会话">
    <h2>置顶</h2>
    <div class="pinned-list">
      <button
        v-for="conversation in conversations"
        :key="conversation.convId"
        type="button"
        class="pinned-item"
        :aria-current="conversation.convId === activeConversationId ? 'page' : undefined"
        @click="emit('select', conversation.convId)"
      >
        <span
          :class="[
            'pinned-avatar',
            { 'is-active': conversation.convId === activeConversationId },
          ]"
          aria-hidden="true"
        >
          {{ conversation.avatar }}
        </span>
        <span class="pinned-name">{{ conversation.title }}</span>
      </button>
    </div>
  </section>
</template>

<style scoped>
.pinned-section {
  display: grid;
  gap: 10px;
}

.pinned-section h2 {
  margin: 0;
  color: var(--color-titanium);
  font-size: 12px;
  font-weight: 500;
}

.pinned-list {
  display: flex;
  gap: 10px;
  overflow-x: auto;
  padding-bottom: 2px;
  scrollbar-width: none;
}

.pinned-list::-webkit-scrollbar {
  display: none;
}

.pinned-item {
  display: grid;
  flex: 0 0 54px;
  justify-items: center;
  gap: 5px;
  padding: 0;
  border: 0;
  background: transparent;
  color: var(--color-ink);
  cursor: pointer;
}

.pinned-avatar {
  display: grid;
  width: 42px;
  height: 42px;
  place-items: center;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-circle);
  background: var(--color-surface-solid);
  color: var(--color-ink);
  font-size: 14px;
  font-weight: 600;
}

.pinned-avatar.is-active {
  outline: 2px solid var(--color-ink);
  outline-offset: 2px;
}

.pinned-name {
  width: 100%;
  overflow: hidden;
  color: var(--color-titanium);
  font-size: 12px;
  text-align: center;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
