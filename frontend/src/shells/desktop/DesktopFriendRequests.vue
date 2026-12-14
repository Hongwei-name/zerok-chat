<script setup lang="ts">
import { ElButton } from 'element-plus'
import FriendRequestFeedback from '../shared/FriendRequestFeedback.vue'
import { useFriendRequests } from '../shared/useFriendRequests'

const store = useFriendRequests()
</script>

<template>
    <section class="desktop-requests" aria-label="待处理好友申请" :aria-busy="store.status === 'loading'">
        <header class="request-toolbar">
            <h2>待处理申请</h2>
            <ElButton
                :disabled="store.status === 'loading' || store.processingUserId !== null"
                @click="store.loadRequests()"
            >刷新</ElButton>
        </header>
        <FriendRequestFeedback />
        <ul v-if="store.status === 'ready'" class="request-list">
            <li v-for="request in store.requests" :key="request.userId" class="request-row">
                <img v-if="request.avatarUrl" :src="request.avatarUrl" alt="" loading="lazy" class="avatar" />
                <span v-else class="avatar fallback" aria-hidden="true">{{ request.nickname.slice(0, 1) }}</span>
                <div class="request-person">
                    <h3>{{ request.nickname }}</h3>
                    <p>用户ID：{{ request.userId }}</p>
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
    </section>
</template>

<style scoped>
.desktop-requests {
    min-height: 0;
    overflow-y: auto;
    padding: 20px 24px;
}

.request-toolbar,
.request-row {
    display: flex;
    align-items: center;
    gap: 14px;
}

.request-toolbar {
    justify-content: space-between;
}

.request-toolbar h2 {
    margin: 0;
    font-size: 14px;
}

.request-list {
    margin: 16px 0 0;
    padding: 0;
    list-style: none;
}

.request-row {
    padding: 18px 0;
    border-bottom: 1px solid var(--color-hairline);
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

.request-person {
    min-width: 0;
    flex: 1;
    overflow-wrap: anywhere;
}

.request-person h3 {
    margin: 0 0 6px;
    font-size: 15px;
}

.request-person p {
    margin: 0;
    color: var(--color-titanium);
    font-size: 12px;
}

.request-actions {
    display: flex;
    flex: 0 0 auto;
    gap: 8px;
}

.request-actions :deep(.el-button + .el-button) {
    margin-left: 0;
}
</style>
