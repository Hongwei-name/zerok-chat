<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import type { ChatMessage } from '../../core/protocol/types'
import { MAX_MESSAGE_TEXT_LENGTH } from '../../core/validation/message'

const props = defineProps<{ messages: ChatMessage[]; userId: string | null }>()
const emit = defineEmits<{ retry: [clientMsgId: string]; resend: [clientMsgId: string, text: string] }>()
const { t } = useI18n()
const list = ref<HTMLElement | null>(null)
const newMessages = ref(false)
const editingId = ref<string | null>(null)
const editingText = ref('')
const BOTTOM_THRESHOLD = 120

async function scrollToLatest() {
    await nextTick()
    if (list.value === null) {
        return
    }
    list.value.scrollTop = list.value.scrollHeight
    newMessages.value = false
}

watch(() => props.messages.length, () => {
    const element = list.value
    const nearBottom = element === null
        || element.scrollHeight - element.scrollTop - element.clientHeight <= BOTTOM_THRESHOLD
    if (nearBottom) {
        void scrollToLatest()
        return
    }
    newMessages.value = true
}, { immediate: true })

function formatTime(time: number) {
    return new Intl.DateTimeFormat(undefined, {
        month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit',
    }).format(time)
}

function startEditing(message: ChatMessage) {
    editingId.value = message.clientMsgId
    editingText.value = message.content.text
}

function cancelEditing() {
    editingId.value = null
    editingText.value = ''
}

function resendEdited(message: ChatMessage) {
    const text = editingText.value.trim()
    if (text.length === 0 || text.length > MAX_MESSAGE_TEXT_LENGTH) {
        return
    }
    emit('resend', message.clientMsgId, text)
    cancelEditing()
}
</script>

<template>
    <div ref="list" class="message-list" :aria-label="t('chat.history')">
        <p v-if="messages.length === 0" class="empty">{{ t('chat.empty') }}</p>
        <article
            v-for="message in messages" :key="message.msgId ?? message.clientMsgId"
            class="message-row" :class="{ outgoing: message.senderId === userId }"
        >
            <form
                v-if="editingId === message.clientMsgId"
                class="edit-form"
                @submit.prevent="resendEdited(message)"
            >
                <textarea
                    v-model="editingText"
                    :maxlength="MAX_MESSAGE_TEXT_LENGTH"
                    rows="3"
                    :aria-label="t('chat.edit')"
                />
                <div class="edit-actions">
                    <button
                        type="submit"
                        :disabled="editingText.trim().length === 0 || editingText.length > MAX_MESSAGE_TEXT_LENGTH"
                    >
                        {{ t('chat.send') }}
                    </button>
                    <button type="button" @click="cancelEditing">{{ t('chat.cancel') }}</button>
                </div>
            </form>
            <p v-else class="bubble">{{ message.content.text }}</p>
            <div class="metadata">
                <time>{{ formatTime(message.serverTime) }}</time>
                <span v-if="message.senderId === userId">{{ t(`chat.${message.deliveryState.toLowerCase()}`) }}</span>
                <button
                    v-if="message.deliveryState === 'FAILED' && editingId !== message.clientMsgId"
                    type="button"
                    @click="emit('retry', message.clientMsgId)"
                >
                    {{ t('chat.retry') }}
                </button>
                <button
                    v-if="message.deliveryState === 'FAILED' && editingId !== message.clientMsgId"
                    type="button"
                    @click="startEditing(message)"
                >
                    {{ t('chat.edit') }}
                </button>
            </div>
        </article>
        <button v-if="newMessages" type="button" class="new-messages" @click="scrollToLatest">
            {{ t('chat.newMessages') }}
        </button>
    </div>
</template>

<style scoped>
.message-list {
    display: flex;
    height: 100%;
    min-height: 0;
    overflow-y: auto;
    flex-direction: column;
    gap: 18px;
    padding: 22px;
}
.message-row {
    display: flex;
    max-width: 80%;
    flex-direction: column;
    align-self: flex-start;
    gap: 5px;
}
.message-row.outgoing {
    align-self: flex-end;
    align-items: flex-end;
}
.bubble {
    margin: 0;
    padding: 11px 16px;
    border-radius: 18px 18px 18px 5px;
    background: var(--color-tile);
    color: var(--color-ink);
    font-size: 14px;
    line-height: 1.5;
    overflow-wrap: anywhere;
    white-space: pre-wrap;
}
.outgoing .bubble {
    border-radius: 18px 18px 5px 18px;
    background: var(--color-ink);
    color: white;
}
.metadata {
    display: flex;
    flex-wrap: wrap;
    gap: 7px;
    color: var(--color-titanium);
    font-size: 11px;
}
.metadata button, .new-messages {
    border: 0;
    border-radius: var(--radius-pill);
    background: var(--color-tile);
    color: var(--color-ink);
    cursor: pointer;
}
.edit-form {
    display: grid;
    gap: 6px;
    min-width: min(320px, 70vw);
}
.edit-form textarea {
    width: 100%;
    padding: 9px 12px;
    border: 1px solid var(--color-hairline);
    border-radius: var(--radius-control);
    outline: 0;
    background: var(--color-surface-solid);
    color: var(--color-ink);
    font: inherit;
    font-size: 14px;
    resize: vertical;
}
.edit-form textarea:focus-visible {
    border-color: var(--color-focus);
}
.edit-actions {
    display: flex;
    gap: 6px;
}
.edit-actions button:disabled {
    cursor: default;
    opacity: 0.5;
}
.empty {
    margin: auto;
    color: var(--color-titanium);
    font-size: 13px;
}
.new-messages {
    position: sticky;
    bottom: 0;
    align-self: center;
    padding: 9px 14px;
}
</style>
