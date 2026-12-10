<script setup lang="ts">
import { reactive, ref } from 'vue'
import {
  ElButton,
  ElForm,
  ElFormItem,
  ElInput,
  ElMessage,
  type FormInstance,
  type FormRules,
} from 'element-plus'
import 'element-plus/theme-chalk/el-button.css'
import 'element-plus/theme-chalk/el-form.css'
import 'element-plus/theme-chalk/el-input.css'
import 'element-plus/theme-chalk/el-message.css'

const ACCOUNT_MAX_LENGTH = 64
const CREDENTIAL_MAX_LENGTH = 72
const CREDENTIAL_MIN_LENGTH = 8

const formRef = ref<FormInstance>()
const form = reactive({
  account: '',
  credential: '',
  confirmCredential: '',
})

const rules: FormRules = {
  account: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { max: ACCOUNT_MAX_LENGTH, message: '账号长度不能超过 64 个字符', trigger: 'blur' },
  ],
  credential: [
    { required: true, message: '请设置密码', trigger: 'blur' },
    {
      min: CREDENTIAL_MIN_LENGTH,
      max: CREDENTIAL_MAX_LENGTH,
      message: '密码长度需为 8 至 72 个字符',
      trigger: 'blur',
    },
  ],
  confirmCredential: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        if (value === form.credential) {
          callback()
          return
        }
        callback(new Error('两次输入的密码不一致'))
      },
      trigger: 'blur',
    },
  ],
}

async function submitRegistration() {
  if (!formRef.value) {
    return
  }

  const isValid = await formRef.value.validate()
  if (isValid) {
    ElMessage.info('注册功能暂未开放')
  }
}
</script>

<template>
  <ElForm
    ref="formRef"
    :model="form"
    :rules="rules"
    label-position="top"
    class="register-form"
    @submit.prevent="submitRegistration"
  >
    <ElFormItem label="账号" prop="account">
      <ElInput
        v-model="form.account"
        autocomplete="username"
        placeholder="请输入账号"
        size="large"
        maxlength="64"
      />
    </ElFormItem>

    <ElFormItem label="设置密码" prop="credential">
      <ElInput
        v-model="form.credential"
        autocomplete="new-password"
        placeholder="至少 8 位字符"
        size="large"
        maxlength="72"
        show-password
        type="password"
      />
    </ElFormItem>

    <ElFormItem label="确认密码" prop="confirmCredential">
      <ElInput
        v-model="form.confirmCredential"
        autocomplete="new-password"
        placeholder="请再次输入密码"
        size="large"
        maxlength="72"
        show-password
        type="password"
      />
    </ElFormItem>

    <ElButton class="submit-button" native-type="submit" type="primary" size="large">
      创建账号
    </ElButton>
    <p class="form-hint">注册功能暂未开放。</p>
  </ElForm>
</template>

<style scoped>
.register-form :deep(.el-form-item) {
  margin-bottom: 17px;
}

.register-form :deep(.el-form-item__label) {
  padding-bottom: 6px;
  color: var(--color-titanium);
  font-size: 13px;
  font-weight: 550;
}

.register-form :deep(.el-input__wrapper) {
  min-height: 52px;
  border-radius: var(--radius-control);
  background: var(--color-tile);
  box-shadow: var(--shadow-inset-hairline);
}

.register-form :deep(.el-input__wrapper.is-focus) {
  background: var(--color-surface-solid);
  box-shadow: var(--shadow-inset-focus);
}

.submit-button {
  width: 100%;
  height: 52px;
  margin-top: 3px;
  border: 0;
  border-radius: var(--radius-pill);
  background: var(--color-ink);
  box-shadow: var(--shadow-action);
  color: var(--color-inverse-text);
  font-size: 14px;
  font-weight: 600;
  transition: background-color 0.18s ease, box-shadow 0.18s ease;
}

.submit-button:hover {
  background: var(--color-ink-hover);
  box-shadow: var(--shadow-action-hover);
}

.form-hint {
  margin: 13px 0 0;
  color: var(--color-titanium-secondary);
  font-size: 12px;
  line-height: 1.7;
  text-align: center;
}
</style>
