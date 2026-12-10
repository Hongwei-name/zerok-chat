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
  color: #63636a;
  font-size: 13px;
  font-weight: 550;
}

.register-form :deep(.el-input__wrapper) {
  min-height: 52px;
  border-radius: 16px;
  background: #f4f4f6;
  box-shadow: 0 0 0 1px rgb(17 17 20 / 5%) inset;
}

.register-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px rgb(17 17 20 / 34%) inset;
}

.submit-button {
  width: 100%;
  height: 52px;
  margin-top: 3px;
  border: 0;
  border-radius: 999px;
  background: #111114;
  box-shadow: 0 6px 16px rgb(17 17 20 / 12%);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  transition: background-color 0.18s ease, box-shadow 0.18s ease;
}

.submit-button:hover {
  background: #29292d;
  box-shadow: 0 8px 18px rgb(17 17 20 / 16%);
}

.form-hint {
  margin: 13px 0 0;
  color: #9c9ca3;
  font-size: 12px;
  line-height: 1.7;
  text-align: center;
}
</style>
