<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Capacitor } from '@capacitor/core'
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
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { getLoginErrorMessage, readLoginResponse } from '../../core/errors/loginError'
import { logFrontendEvent } from '../../core/logging/logger'
import { useAuthStore } from '../../core/stores/useAuthStore'

const LOGIN_ENDPOINT = '/api/v1/auth/login'
const DEVICE_ID_STORAGE_KEY = 'echo.deviceId'
const ACCOUNT_MAX_LENGTH = 64
const CREDENTIAL_MAX_LENGTH = 72

const router = useRouter()
const { t } = useI18n()
const authStore = useAuthStore()
const formRef = ref<FormInstance>()
const isSubmitting = ref(false)
const form = reactive({
  account: '',
  credential: '',
})

const rules: FormRules = {
  account: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { max: ACCOUNT_MAX_LENGTH, message: '账号长度不能超过 64 个字符', trigger: 'blur' },
  ],
  credential: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { max: CREDENTIAL_MAX_LENGTH, message: '密码长度不能超过 72 个字符', trigger: 'blur' },
  ],
}

onMounted(() => {
  if (authStore.sessionError !== null) {
    ElMessage.error(t('auth.sessionRestoreFailed'))
    authStore.clearSessionError()
  }
})

async function submitLogin() {
  if (!formRef.value || isSubmitting.value) {
    return
  }

  const isValid = await formRef.value.validate()
  if (!isValid) {
    return
  }

  isSubmitting.value = true
  logFrontendEvent({
    actor: { type: 'anonymous' },
    action: 'auth.login',
    outcome: 'started',
  })

  let authenticatedUserId: string | null = null
  try {
    const response = await fetch(LOGIN_ENDPOINT, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({
        account: form.account,
        credential: form.credential,
        deviceId: getDeviceId(),
        platform: Capacitor.getPlatform().toUpperCase(),
      }),
    })
    const result = await readLoginResponse(response)
    if (!response.ok || !result?.success || !result.data) {
      logFrontendEvent({
        actor: { type: 'anonymous' },
        action: 'auth.login',
        outcome: 'failed',
        details: {
          reason: 'response_error',
          status: response.status,
          code: result?.code ?? 'invalid_response',
        },
      })
      ElMessage.error(getLoginErrorMessage(response, result))
      return
    }

    const userId = String(result.data.user.userId)
    authStore.setAuthenticatedUser(
      userId,
      result.data.accessToken,
      result.data.user.displayName,
      result.data.user.avatarUrl,
    )
    authenticatedUserId = userId
    logFrontendEvent({
      actor: { type: 'user', id: userId },
      action: 'auth.login',
      outcome: 'succeeded',
    })
    ElMessage.success('登录成功')
    await router.replace('/chat')
  } catch (error) {
    if (authenticatedUserId) {
      logFrontendEvent({
        actor: { type: 'user', id: authenticatedUserId },
        action: 'navigation.after_login',
        outcome: 'failed',
        details: { route: '/chat' },
      })
      ElMessage.error('登录成功，但页面跳转失败，请刷新页面')
    } else {
      logFrontendEvent({
        actor: { type: 'anonymous' },
        action: 'auth.login',
        outcome: 'failed',
        details: {
          reason: error instanceof TypeError ? 'network_error' : 'client_error',
        },
      })
      ElMessage.error(
        error instanceof TypeError
          ? '无法连接登录服务，请检查网络后重试'
          : '登录时发生错误，请稍后重试',
      )
    }
  } finally {
    isSubmitting.value = false
  }
}

function getDeviceId() {
  const existingDeviceId = window.localStorage.getItem(DEVICE_ID_STORAGE_KEY)
  if (existingDeviceId) {
    return existingDeviceId
  }

  const deviceId = window.crypto.randomUUID()
  window.localStorage.setItem(DEVICE_ID_STORAGE_KEY, deviceId)
  return deviceId
}
</script>

<template>
  <ElForm
    ref="formRef"
    :model="form"
    :rules="rules"
    label-position="top"
    class="login-form"
    @submit.prevent="submitLogin"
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

    <ElFormItem label="密码" prop="credential">
      <ElInput
        v-model="form.credential"
        autocomplete="current-password"
        placeholder="请输入密码"
        size="large"
        maxlength="72"
        show-password
        type="password"
      />
    </ElFormItem>

    <ElButton
      class="submit-button"
      native-type="submit"
      type="primary"
      size="large"
      :loading="isSubmitting"
    >
      登录
    </ElButton>
  </ElForm>
</template>

<style scoped>
.login-form :deep(.el-form-item) {
  margin-bottom: 19px;
}

.login-form :deep(.el-form-item__label) {
  padding-bottom: 6px;
  color: var(--color-titanium);
  font-size: 13px;
  font-weight: 550;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 52px;
  border-radius: var(--radius-control);
  background: var(--color-tile);
  box-shadow: var(--shadow-inset-hairline);
  transition: box-shadow 0.18s ease, background-color 0.18s ease;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  background: var(--color-surface-solid);
  box-shadow: var(--shadow-inset-focus);
}

.login-form :deep(.el-input__inner) {
  color: var(--color-ink);
  font-size: 14px;
}

.login-form :deep(.el-input__inner::placeholder) {
  color: var(--color-titanium-secondary);
}

.submit-button {
  width: 100%;
  height: 52px;
  margin-top: 4px;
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

.submit-button:focus-visible {
  outline: 2px solid var(--color-focus-outline);
  outline-offset: 3px;
}
</style>
