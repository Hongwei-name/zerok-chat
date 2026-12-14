<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import type { Contact, ContactErrorCode } from '../../core/stores/useContactStore'

const props = defineProps<{
  contacts: Contact[]
  status: 'idle' | 'loading' | 'ready' | 'error'
  errorCode: ContactErrorCode | null
  searching?: boolean
}>()

const emit = defineEmits<{
  retry: []
  select: [userId: string]
}>()

const { t } = useI18n()

const errorMessage = computed(() => {
  if (props.errorCode === 'unauthorized') {
    return t('contacts.errors.unauthorized')
  }
  if (props.errorCode === 'forbidden') {
    return t('contacts.errors.forbidden')
  }
  if (props.errorCode === 'invalidResponse') {
    return t('contacts.errors.invalidResponse')
  }
  if (props.errorCode === 'unavailable') {
    return t('contacts.errors.unavailable')
  }

  return ''
})
</script>

<template>
  <p v-if="status === 'loading' || status === 'idle'" class="contact-state">
    {{ t('contacts.loading') }}
  </p>
  <section v-else-if="errorCode" class="contact-error" role="alert">
    <p>{{ errorMessage }}</p>
    <button type="button" @click="emit('retry')">{{ t('contacts.retry') }}</button>
  </section>
  <p v-else-if="contacts.length === 0" class="contact-state">
    {{ searching ? '未找到好友' : t('contacts.empty') }}
  </p>
  <ul v-else class="contact-list" :aria-label="t('contacts.title')">
    <li v-for="contact in contacts" :key="contact.userId" class="contact-item">
      <button type="button" class="contact-button" @click="emit('select', contact.userId)">
        <img
          v-if="contact.avatarUrl"
          class="contact-avatar"
          :src="contact.avatarUrl"
          alt=""
          loading="lazy"
          decoding="async"
        />
        <span v-else class="contact-avatar contact-avatar--fallback" aria-hidden="true">
          {{ contact.nickname.slice(0, 1) || '友' }}
        </span>
        <span class="contact-nickname">{{ contact.nickname }}</span>
      </button>
    </li>
  </ul>
</template>

<style scoped>
.contact-list {
  display: grid;
  align-content: start;
  gap: 2px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.contact-item {
  border-bottom: 1px solid var(--color-hairline);
}

.contact-button {
  display: flex;
  width: 100%;
  min-width: 0;
  min-height: 64px;
  align-items: center;
  gap: 14px;
  padding: 8px 4px;
  border: 0;
  background: transparent;
  text-align: left;
  cursor: pointer;
  font: inherit;
}

.contact-button:hover,
.contact-button:focus-visible {
  background: var(--color-tile);
  outline: 2px solid var(--color-focus);
  outline-offset: -2px;
}

.contact-avatar {
  width: 44px;
  height: 44px;
  flex: 0 0 44px;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-circle);
  object-fit: cover;
}

.contact-avatar--fallback {
  display: grid;
  place-items: center;
  background: var(--color-tile);
  color: var(--color-ink);
  font-size: 15px;
  font-weight: 600;
}

.contact-nickname {
  overflow: hidden;
  color: var(--color-ink);
  font-size: 15px;
  font-weight: 550;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.contact-state,
.contact-error {
  margin: 0;
  padding: 28px 12px;
  color: var(--color-titanium);
  font-size: 14px;
  text-align: center;
}

.contact-error p {
  margin: 0 0 12px;
}

.contact-error button {
  padding: 7px 14px;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-pill);
  background: var(--color-surface-solid);
  color: var(--color-ink);
  cursor: pointer;
  font: inherit;
}
</style>
