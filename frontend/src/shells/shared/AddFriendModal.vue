<script setup lang="ts">
import { ref } from 'vue'
import { ElButton, ElDialog, ElInput, ElMessage } from 'element-plus'

defineProps<{
  open: boolean
}>()

const emit = defineEmits<{
  'update:open': [value: boolean]
}>()

const userId = ref('')

const handleClose = () => {
  emit('update:open', false)
}

const handleSubmit = async () => {
  console.log('发送好友申请，目标用户ID：', userId.value)
  ElMessage.info('好友申请状态已更新，请刷新页面重试。')
  handleClose()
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
        placeholder="输入用户ID"
        aria-label="用户ID"
      />
    </div>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确认</el-button>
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