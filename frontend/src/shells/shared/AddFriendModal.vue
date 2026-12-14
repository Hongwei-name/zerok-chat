<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { ElButton, ElDialog, ElInput, ElMessage } from 'element-plus'
import { sendFriendRequest } from '../../core/api/friendshipApi'
import { authenticatedRequest } from '../../core/http/authenticatedRequest'
import { RequestException } from '../../core/http/request'
import { useAuthStore } from '../../core/stores/useAuthStore'

const props = defineProps<{
  open: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
  submitted: []
}>()

const userId = ref('')
const submitting = ref(false)
const authStore = useAuthStore()
const MAX_USER_ID = 9223372036854775807n
let revision = 0

watch(() => props.open, () => { userId.value = '' })
watch(() => authStore.userId, () => {
    revision += 1
    userId.value = ''
    handleClose()
})
onBeforeUnmount(() => { revision += 1 })

const handleClose = () => {
  emit('update:open', false)
}

const handleSubmit = async () => {
    if (submitting.value) {
        return
    }
    const targetUserId = userId.value.trim()
    if (/^[1-9]\d{0,18}$/.test(targetUserId) === false || BigInt(targetUserId) > MAX_USER_ID) {
        ElMessage.error('请输入有效的用户ID')
        return
    }
    if (targetUserId === authStore.userId) {
        ElMessage.error('不能添加自己为好友')
        return
    }
    submitting.value = true
    const submissionRevision = revision
    const ownerId = authStore.userId
    try {
        await authenticatedRequest(authStore, (token) => sendFriendRequest(targetUserId, token))
        if (submissionRevision !== revision || ownerId !== authStore.userId) {
            return
        }
        ElMessage.success('好友申请提交成功')
        userId.value = ''
        handleClose()
        emit('submitted')
    } catch (error) {
        if (submissionRevision !== revision || ownerId !== authStore.userId) {
            return
        }
        ElMessage.error(getSubmissionError(error))
    } finally {
        submitting.value = false
    }
}

function getSubmissionError(error: unknown): string {
    if (error instanceof RequestException === false) {
        return '发送失败，请稍后重试'
    }
    if (error.status === 401) {
        return '发送失败，登录已过期，请重新登录'
    }
    if (error.status === 400 || error.status === 409) {
        return '发送失败，请确认用户ID，检查是否已是好友或已发送申请'
    }
    if (error.status === 403) {
        return '发送失败，当前操作未获授权'
    }
    if (error.status === 404) {
        return '发送失败，用户不存在或好友服务不可用'
    }
    if (error.kind === 'network') {
        return '网络异常，无法确认结果，请查看好友申请后再操作'
    }
    if (error.kind === 'invalidResponse') {
        return '服务响应异常，无法确认结果，请查看好友申请后再操作'
    }
    return '发送失败，服务暂不可用，请稍后重试'
}
</script>

<template>
  <el-dialog
    :model-value="open"
    modal-class="echo-dialog-modal"
    title="添加朋友"
    width="400px"
    align-center
    @update:model-value="emit('update:open', $event)"
  >
    <div class="dialog-body">
      <el-input
        v-model="userId"
        inputmode="numeric"
        :disabled="submitting"
        placeholder="输入用户ID"
        aria-label="用户ID"
        @keyup.enter="handleSubmit"
      />
    </div>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">发送</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
.dialog-body {
  padding: 4px 0;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>

<style>
.echo-dialog-modal .el-dialog {
  width: min(400px, calc(100vw - 32px));
  --el-dialog-bg-color: var(--color-surface-solid);
  --el-text-color-primary: var(--color-ink);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-card-compact);
  background: var(--color-surface-solid);
  color: var(--color-ink);
  box-shadow: var(--shadow-card);
}

.echo-dialog-modal .el-dialog__body {
  padding-top: 12px;
  padding-bottom: 12px;
}

.echo-dialog-modal .el-input__wrapper {
  background-color: var(--color-tile);
  box-shadow: 0 0 0 1px var(--color-border) inset;
}

.echo-dialog-modal .el-input__wrapper.is-focus {
  box-shadow: 0 0 0 1px var(--color-focus) inset;
}

.echo-dialog-modal .el-input__inner {
  color: var(--color-ink);
}

.echo-dialog-modal .el-button--primary {
  --el-button-bg-color: var(--color-ink);
  --el-button-border-color: var(--color-ink);
  --el-button-hover-bg-color: var(--color-ink-hover);
  --el-button-hover-border-color: var(--color-ink-hover);
  color: var(--color-inverse-text);
}
</style>
