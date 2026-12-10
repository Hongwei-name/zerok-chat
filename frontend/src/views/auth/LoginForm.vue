<script setup lang="ts">
import { reactive, ref } from 'vue'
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
import { useAuthStore } from '../../core/stores/useAuthStore'

const LOGIN_ENDPOINT = 'http://localhost:2003/api/v1/auth/login'
const DEVICE_ID_STORAGE_KEY = 'echo.deviceId'
const ACCOUNT_MAX_LENGTH = 64
const CREDENTIAL_MAX_LENGTH = 72

interface LoginResponse {
  success: boolean
  message: string
  data: {
    accessToken: string
    user: {
      userId: number
    }
  } | null
}

const router = useRouter()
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

async function submitLogin() {
  if (!formRef.value || isSubmitting.value) {
    return
  }

  const isValid = await formRef.value.validate()
  if (!isValid) {
    return
  }

  isSubmitting.value = true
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
    const result = await response.json() as LoginResponse
    if (response.ok && result.success && result.data) {
      authStore.setAuthenticatedUser(String(result.data.user.userId), result.data.accessToken)
      ElMessage.success('登录成功')
      await router.replace('/chat')
      return
    }

    throw new Error(result.message || '登录失败，请检查账号和密码')
  } catch (error) {
    const message = error instanceof Error ? error.message : '登录失败，请稍后重试'
    ElMessage.error(message)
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
      登录回声
    </ElButton>
    <p class="form-hint">登录即表示你同意以友善、尊重的方式参与对话。</p>
  </ElForm>
</template>

<style scoped>
.login-form :deep(.el-form-item) {
  margin-bottom: 21px;
}

.login-form :deep(.el-form-item__label) {
  padding-bottom: 7px;
  color: #465368;
  font-size: 13px;
  font-weight: 600;
}

.login-form :deep(.el-input__wrapper) {
  min-height: 46px;
  border-radius: 10px;
  background: #f8faff;
  box-shadow: 0 0 0 1px #e8edf5 inset;
  transition: box-shadow 0.2s ease, background 0.2s ease;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px #409eff inset, 0 0 0 3px rgb(64 158 255 / 10%);
}

.login-form :deep(.el-input__inner) {
  color: #273449;
  font-size: 14px;
}

.login-form :deep(.el-input__inner::placeholder) {
  color: #aab3c0;
}

.submit-button {
  width: 100%;
  height: 46px;
  margin-top: 4px;
  border: 0;
  border-radius: 10px;
  background: linear-gradient(105deg, #409eff, #477ee8);
  box-shadow: 0 8px 18px rgb(64 139 239 / 22%);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 1px;
}

.submit-button:hover {
  background: linear-gradient(105deg, #5aabff, #5b8bed);
}

.form-hint {
  margin: 15px 0 0;
  color: #9aa3b0;
  font-size: 11px;
  line-height: 1.7;
  text-align: center;
}
</style>
