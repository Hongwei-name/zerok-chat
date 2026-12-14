<script setup lang="ts">
import { useDirectContact } from '../shared/useDirectContact'

const { contacts, targetId, validTarget, contact, title, load } = useDirectContact()
</script>

<template>
    <section class="direct-page" aria-label="一对一会话">
        <header>
            <RouterLink to="/m/tabs/contacts" aria-label="返回通讯录">返回</RouterLink>
            <h1>{{ title }}</h1>
        </header>
        <div class="direct-content" aria-live="polite">
            <img v-if="contact?.avatarUrl" :src="contact.avatarUrl" alt="" loading="lazy" />
            <p class="target">用户ID：{{ targetId }}</p>
            <p v-if="validTarget === false">无效的用户ID</p>
            <p v-else-if="contacts.status === 'loading'">加载中</p>
            <template v-else-if="contacts.status === 'error'">
                <p>好友加载失败</p><button type="button" @click="load">重试</button>
            </template>
            <p v-else-if="contact === undefined">该用户不在通讯录中</p>
            <p v-else>消息服务尚未接通</p>
        </div>
    </section>
</template>

<style scoped>
.direct-page {
    display: grid;
    height: 100%;
    min-width: 0;
    grid-template-rows: auto minmax(0, 1fr);
    padding-top: env(safe-area-inset-top, 0px);
    padding-bottom: env(safe-area-inset-bottom, 0px);
}

header {
    display: flex;
    min-height: 64px;
    align-items: center;
    gap: 12px;
    padding: 8px 16px;
    background: var(--color-surface);
}

a {
    display: grid;
    min-width: 44px;
    min-height: 44px;
    place-items: center;
    color: var(--color-ink);
}

h1 {
    overflow: hidden;
    margin: 0;
    font-size: 18px;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.direct-content {
    padding: 20px;
    overflow-y: auto;
    text-align: center;
    color: var(--color-titanium);
}

.target {
    margin-bottom: 36px;
    overflow-wrap: anywhere;
    font-size: 13px;
}

img {
    width: 48px;
    height: 48px;
    border-radius: var(--radius-circle);
    object-fit: cover;
}

button {
    min-height: 44px;
    padding: 0 20px;
    border: 1px solid var(--color-hairline);
    border-radius: var(--radius-control);
    background: var(--color-surface);
    color: var(--color-ink);
}
</style>
