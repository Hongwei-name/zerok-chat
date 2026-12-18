<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { MAX_MESSAGE_TEXT_LENGTH } from '../../core/validation/message'

const { t } = useI18n()

const props = defineProps<{
  modelValue: string
  placeholder?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
  send: []
}>()

const MAX_INPUT_HEIGHT = 112
const textareaRef = ref<HTMLTextAreaElement | null>(null)
const tooLong = computed(() => props.modelValue.length > MAX_MESSAGE_TEXT_LENGTH)

function updateDraft(event: Event) {
  const textarea = event.currentTarget as HTMLTextAreaElement
  emit('update:modelValue', textarea.value)
  textarea.style.height = 'auto'
  textarea.style.height = `${Math.min(textarea.scrollHeight, MAX_INPUT_HEIGHT)}px`
}

watch(
  () => props.modelValue,
  (value) => {
    if (value.length === 0 && textareaRef.value !== null) {
      textareaRef.value.style.height = 'auto'
    }
  },
)

function handleKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && event.shiftKey === false && event.isComposing === false) {
    event.preventDefault()
    submit()
  }
}

function submit() {
  if (tooLong.value || props.modelValue.trim().length === 0) {
    return
  }
  emit('send')
}
</script>

<template>
  <form class="composer" @submit.prevent="submit">
    <textarea
      ref="textareaRef"
      :value="props.modelValue"
      :maxlength="MAX_MESSAGE_TEXT_LENGTH"
      :placeholder="props.placeholder ?? t('chat.placeholder')"
      rows="1"
      aria-label="消息内容"
      :aria-invalid="tooLong"
      @input="updateDraft"
      @keydown="handleKeydown"
    />
    <span v-if="tooLong" class="composer-error" role="alert">{{ t('chat.tooLong') }}</span>
    <button
      type="submit"
      class="composer-send"
      :disabled="props.modelValue.trim().length === 0 || tooLong"
      :aria-label="t('chat.send')"
    >
      <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
        <path d="M12 19V5M6 11l6-6 6 6" />
      </svg>
    </button>
  </form>
</template>

<style scoped>
.composer {
  display: flex;
  min-height: 52px;
  align-items: flex-end;
  gap: 10px;
  padding: 7px 8px 7px 18px;
  border-radius: var(--radius-pill);
  background: var(--color-surface);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
}

textarea {
  width: 100%;
  min-height: 36px;
  max-height: 112px;
  align-self: center;
  padding: 7px 0;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--color-ink);
  font: inherit;
  font-size: 15px;
  line-height: 22px;
  resize: none;
}

textarea::placeholder {
  color: var(--color-titanium-secondary);
}

.composer-error {
  align-self: center;
  color: var(--color-titanium);
  font-size: 11px;
  white-space: nowrap;
}

.composer-send {
  display: grid;
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  place-items: center;
  border: 0;
  border-radius: var(--radius-circle);
  background: var(--color-ink);
  color: var(--color-inverse-text);
  cursor: pointer;
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.composer-send:disabled {
  opacity: 0.32;
  cursor: default;
}

.composer-send:focus-visible {
  outline: 2px solid var(--color-focus-outline);
  outline-offset: 3px;
}

.composer-send svg {
  width: 19px;
  height: 19px;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.8;
}
</style>
