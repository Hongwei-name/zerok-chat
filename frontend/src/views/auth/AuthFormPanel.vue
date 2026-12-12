<script setup lang="ts">
import { defineAsyncComponent, ref } from 'vue'
import { ElTabPane, ElTabs } from 'element-plus'
import 'element-plus/theme-chalk/el-tab-pane.css'
import 'element-plus/theme-chalk/el-tabs.css'
import LoginForm from './LoginForm.vue'

const activeTab = ref('login')
const RegisterForm = defineAsyncComponent(() => import('./RegisterForm.vue'))
</script>

<template>
  <ElTabs v-model="activeTab" class="auth-tabs" stretch>
    <ElTabPane label="登录" name="login">
      <LoginForm />
    </ElTabPane>
    <ElTabPane label="注册" name="register" lazy>
      <RegisterForm @registered="activeTab = 'login'" />
    </ElTabPane>
  </ElTabs>
</template>

<style scoped>
.auth-tabs :deep(.el-tabs__header) {
  margin-bottom: 24px;
}

.auth-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 0;
  background: transparent;
}

.auth-tabs :deep(.el-tabs__nav) {
  width: 100%;
  padding: 4px;
  border: 0;
  border-radius: var(--radius-pill);
  background: var(--color-tile);
}

.auth-tabs :deep(.el-tabs__item) {
  height: 40px;
  border-radius: var(--radius-pill);
  color: var(--color-titanium);
  font-size: 14px;
  font-weight: 550;
  transition: color 0.18s ease, background-color 0.18s ease;
}

.auth-tabs :deep(.el-tabs__item.is-active) {
  border-radius: var(--radius-pill);
  background: var(--color-ink);
  color: var(--color-inverse-text);
}

.auth-tabs :deep(.el-tabs__active-bar) {
  display: none;
}
</style>
