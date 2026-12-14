<script setup lang="ts">
import { useDirectContact } from '../shared/useDirectContact'

const { contacts, targetId, validTarget, contact, title, load } = useDirectContact()
</script>

<template>
    <section class="direct-stage" aria-label="一对一会话">
        <header>
            <RouterLink to="/chat/contacts">返回</RouterLink>
            <img v-if="contact?.avatarUrl" :src="contact.avatarUrl" alt="" loading="lazy" />
            <div><h1>{{ title }}</h1><p>用户ID：{{ targetId }}</p></div>
        </header>
        <div class="direct-state" aria-live="polite">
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
.direct-stage {
    display: grid;
    min-width: 0;
    min-height: 0;
    grid-template-rows: auto minmax(0, 1fr);
}

header {
    display: flex;
    align-items: center;
    gap: 18px;
    padding: 18px 24px;
    border-bottom: 1px solid var(--color-hairline);
}

header div {
    min-width: 0;
    overflow-wrap: anywhere;
}

h1 {
    margin: 0;
    font-size: 17px;
}

p {
    color: var(--color-titanium);
    font-size: 14px;
}

header p {
    margin: 5px 0 0;
}

img {
    width: 44px;
    height: 44px;
    border-radius: var(--radius-circle);
    object-fit: cover;
}

a, button {
    color: var(--color-ink);
}

button {
    padding: 8px 16px;
    border: 1px solid var(--color-hairline);
    background: var(--color-tile);
    border-radius: var(--radius-control);
    cursor: pointer;
}

.direct-state {
    align-self: center;
    text-align: center;
    padding: 24px;
}
</style>
