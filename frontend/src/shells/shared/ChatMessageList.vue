<script setup lang="ts">
import { nextTick, onMounted, ref, watch } from 'vue'
import type { ChatPreviewMessage } from './chatFixtures'

const props = defineProps<{
  messages: ChatPreviewMessage[]
}>()

const messageList = ref<HTMLElement | null>(null)

async function scrollToLatestMessage() {
  await nextTick()
  const element = messageList.value
  if (element === null) {
    return
  }

  element.scrollTop = element.scrollHeight
}

onMounted(scrollToLatestMessage)
watch(() => props.messages.length, scrollToLatestMessage, { flush: 'post' })
</script>

<template>
  <div ref="messageList" class="message-list" aria-label="聊天记录">
    <template v-for="message in messages" :key="message.id">
      <div v-if="message.kind === 'time'" class="message-time">
        <span>{{ message.text }}</span>
      </div>
      <div
        v-else
        :class="[
          'message-row',
          message.sender === 'me' ? 'message-row--outgoing' : 'message-row--incoming',
        ]"
      >
        <div v-if="message.kind === 'file'" class="message-bubble message-file">
          <span class="file-icon" aria-hidden="true">
            <svg viewBox="0 0 24 24" fill="none">
              <path d="M7 3.75h7l4.25 4.3v12.2H7a2 2 0 0 1-2-2v-12.5a2 2 0 0 1 2-2Z" />
              <path d="M14 4v4.5h4.5M8.5 13h7M8.5 16.5h7" />
            </svg>
          </span>
          <span class="file-copy">
            <span class="file-name">{{ message.fileName }}</span>
            <span class="file-size">{{ message.fileSize }}</span>
          </span>
        </div>
        <p v-else class="message-bubble">{{ message.text }}</p>
        <span
          v-if="message.kind === 'text' && message.sender === 'me' && message.read"
          class="message-read"
        >
          已读
        </span>
      </div>
    </template>
  </div>
</template>

<style scoped>
.message-list {
  display: flex;
  min-height: 100%;
  flex-direction: column;
  justify-content: end;
  gap: 14px;
  padding: 20px 24px;
}

.message-time {
  display: flex;
  justify-content: center;
  margin: 4px 0;
}

.message-time span {
  color: var(--color-titanium-secondary);
  font-size: 12px;
}

.message-row {
  display: flex;
  max-width: 78%;
  flex-direction: column;
  gap: 4px;
}

.message-row--incoming {
  align-self: flex-start;
}

.message-row--outgoing {
  align-self: flex-end;
  align-items: flex-end;
}

.message-bubble {
  margin: 0;
  padding: 11px 15px;
  border-radius:
    var(--radius-message) var(--radius-message) var(--radius-message) var(--radius-message-tail);
  background: var(--color-tile);
  color: var(--color-ink);
  font-size: 15px;
  line-height: 1.5;
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.message-row--outgoing .message-bubble {
  border-radius:
    var(--radius-message) var(--radius-message) var(--radius-message-tail) var(--radius-message);
  background: var(--color-ink);
  color: var(--color-inverse-text);
}

.message-file {
  display: flex;
  min-width: 220px;
  align-items: center;
  gap: 11px;
}

.file-icon {
  display: grid;
  width: 36px;
  height: 36px;
  flex: 0 0 36px;
  place-items: center;
  border-radius: var(--radius-control);
  background: var(--color-surface-solid);
  color: var(--color-ink);
}

.file-icon svg {
  width: 19px;
  height: 19px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.5;
}

.file-copy {
  display: grid;
  min-width: 0;
  gap: 3px;
}

.file-name,
.file-size {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-name {
  font-size: 13px;
  font-weight: 600;
}

.file-size {
  color: var(--color-titanium);
  font-size: 12px;
}

.message-row--outgoing .file-size {
  color: var(--color-inverse-text);
  opacity: 0.72;
}

.message-read {
  padding-right: 3px;
  color: var(--color-titanium-secondary);
  font-size: 12px;
}

@media (max-width: 767px) {
  .message-list {
    gap: 12px;
    padding: 18px 16px;
  }

  .message-row {
    max-width: 84%;
  }
}
</style>
