<script setup lang="ts">
import { ElButton } from 'element-plus'
import FriendRequestFeedback from '../shared/FriendRequestFeedback.vue'
import { useFriendRequests } from '../shared/useFriendRequests'

const emit = defineEmits<{ back: [] }>()
const store = useFriendRequests()
</script>

<template>
    <section class="mobile-requests" :aria-busy="store.status === 'loading'">
        <header class="request-header">
            <ElButton @click="emit('back')">返回</ElButton>
            <h1>好友申请</h1>
            <ElButton
                :disabled="store.status === 'loading' || store.processingUserId !== null"
                @click="store.loadRequests()"
            >刷新</ElButton>
        </header>
        <div class="request-scroll">
            <FriendRequestFeedback />
            <ul v-if="store.status === 'ready'" class="request-cards">
                <li v-for="request in store.requests" :key="request.userId" class="request-card">
                    <div class="request-person">
                        <img
                            v-if="request.avatarUrl"
                            :src="request.avatarUrl"
                            alt=""
                            loading="lazy"
                            class="avatar"
                        />
                        <span v-else class="avatar fallback" aria-hidden="true">
                            {{ request.nickname.slice(0, 1) }}
                        </span>
                        <div class="person-copy">
                            <h2>{{ request.nickname }}</h2>
                            <p>用户ID：{{ request.userId }}</p>
                        </div>
                    </div>
                    <div class="request-actions">
                        <ElButton
                            :disabled="store.processingUserId !== null"
                            @click="store.resolveRequest(request.userId, 'reject')"
                        >拒绝</ElButton>
                        <ElButton
                            :disabled="store.processingUserId !== null"
                            @click="store.resolveRequest(request.userId, 'accept')"
                        >接受</ElButton>
                    </div>
                </li>
            </ul>
        </div>
    </section>
</template>

<style scoped>
.mobile-requests {
    display: grid;
    height: 100%;
    grid-template-rows: auto minmax(0, 1fr);
    padding-top: env(safe-area-inset-top, 0px);
}

.request-header {
    display: flex;
    min-height: 64px;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 8px 16px;
    background: var(--color-surface);
}

.request-header h1 {
    margin: 0;
    font-size: 18px;
}

.request-header :deep(.el-button) {
    min-height: 44px;
}

.request-scroll {
    min-height: 0;
    overflow-y: auto;
    padding: 16px 16px max(16px, env(safe-area-inset-bottom, 0px));
}

.request-cards {
    display: grid;
    gap: 12px;
    margin: 0;
    padding: 0;
    list-style: none;
}

.request-card {
    padding: 16px;
    border: 1px solid var(--color-hairline);
    border-radius: var(--radius-card-compact);
    background: var(--color-surface);
}

.request-person {
    display: flex;
    align-items: center;
    gap: 12px;
}

.avatar {
    width: 44px;
    height: 44px;
    flex: 0 0 44px;
    border-radius: var(--radius-circle);
    object-fit: cover;
}

.fallback {
    display: grid;
    place-items: center;
    background: var(--color-tile);
}

.person-copy {
    min-width: 0;
    overflow-wrap: anywhere;
}

.person-copy h2 {
    margin: 0 0 6px;
    font-size: 16px;
}

.person-copy p {
    margin: 0;
    color: var(--color-titanium);
    font-size: 12px;
}

.request-actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 12px;
    margin-top: 16px;
}

.request-actions :deep(.el-button) {
    min-height: 44px;
    margin-left: 0;
}
</style>
