<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import ChatMessageList from './ChatMessageList.vue'
import { useMessageStore } from '../../core/stores/useMessageStore'
import { useAuthStore } from '../../core/stores/useAuthStore'

const props = defineProps<{ convId: string }>()
const messages = useMessageStore()
const auth = useAuthStore()
const { t } = useI18n()

function retryLoad() {
    if ((messages.byConversation[props.convId] ?? []).length === 0) {
        void messages.loadHistory(props.convId)
        return
    }
    void messages.catchUp(props.convId)
}
</script>

<template>
    <section class="timeline" aria-live="polite">
        <div class="history-controls">
            <span v-if="messages.loading[convId]">{{ t('chat.loading') }}</span>
            <button v-else-if="messages.errors[convId]" type="button" @click="retryLoad">
                {{ t('chat.loadFailed') }} · {{ t('chat.retry') }}
            </button>
            <button
                v-else-if="messages.hasMoreBefore[convId]" type="button"
                @click="messages.loadHistory(props.convId, true)"
            >{{ t('chat.history') }}</button>
        </div>
        <ChatMessageList
            :key="convId" :messages="messages.byConversation[convId] ?? []" :user-id="auth.userId"
            @retry="messages.retry(props.convId, $event)"
        />
    </section>
</template>

<style scoped>
.timeline {
    display: grid;
    min-height: 0;
    grid-template-rows: auto minmax(0, 1fr);
    overflow: hidden;
}
.history-controls {
    min-height: 24px;
    text-align: center;
    color: var(--color-titanium);
    font-size: 12px;
}
.history-controls button {
    padding: 5px 12px;
    border: 0;
    background: transparent;
    color: var(--color-accent);
    cursor: pointer;
}
</style>
