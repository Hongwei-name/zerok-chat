<script setup lang="ts">
import { ElButton } from 'element-plus'
import { useFriendRequestStore } from '../../core/stores/useFriendRequestStore'

const store = useFriendRequestStore()
</script>

<template>
    <div class="request-feedback" aria-live="polite">
        <p v-if="store.successMessage" role="status">{{ store.successMessage }}</p>
        <p v-if="store.actionError" role="alert">{{ store.actionError }}</p>
        <p v-if="store.status === 'loading' || store.status === 'idle'">加载中</p>
        <div v-else-if="store.status === 'error'" role="alert">
            <p>{{ store.errorMessage }}</p>
            <ElButton @click="store.loadRequests()">重试</ElButton>
        </div>
        <p v-else-if="store.requests.length === 0">暂无待处理的好友申请</p>
    </div>
</template>

<style scoped>
.request-feedback {
    color: var(--color-titanium);
    font-size: 14px;
    text-align: center;
}

.request-feedback p {
    margin: 16px 0;
    overflow-wrap: anywhere;
}
</style>
