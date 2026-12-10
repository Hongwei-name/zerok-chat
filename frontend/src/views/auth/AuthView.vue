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
  <main class="auth-page">
    <section class="auth-card" aria-labelledby="auth-title">
      <header class="brand">
        <div class="brand-mark" aria-hidden="true">回</div>
        <div>
          <h1 id="auth-title">回声</h1>
        </div>
      </header>

      <ElTabs v-model="activeTab" class="auth-tabs" stretch>
        <ElTabPane label="登录" name="login">
          <LoginForm />
        </ElTabPane>
        <ElTabPane label="注册" name="register" lazy>
          <RegisterForm />
        </ElTabPane>
      </ElTabs>
    </section>
  </main>
</template>

<style scoped>
.auth-page {
  position: relative;
  display: grid;
  min-height: 100dvh;
  place-items: center;
  overflow: hidden;
  padding: 40px 20px;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  background:
    radial-gradient(ellipse at 14% 12%, rgb(228 236 244 / 72%), transparent 38%),
    radial-gradient(ellipse at 86% 88%, rgb(227 240 234 / 54%), transparent 36%),
    #f3f4f6;
}

.auth-card {
  position: relative;
  z-index: 1;
  width: min(100%, 456px);
  padding: 34px 38px 28px;
  border: 1px solid rgb(17 17 20 / 5%);
  border-radius: 28px;
  background: rgb(255 255 255 / 91%);
  box-shadow: 0 18px 48px rgb(17 17 20 / 7%);
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 25px;
}

.brand-mark {
  display: grid;
  width: 48px;
  height: 48px;
  flex: 0 0 48px;
  place-items: center;
  border: 1px solid rgb(17 17 20 / 5%);
  border-radius: 17px;
  background: #f4f4f6;
  color: #111114;
  font-size: 22px;
  font-weight: 650;
}

h1 {
  margin: 0;
  color: #111114;
  font-size: 26px;
  font-weight: 650;
}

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
  border-radius: 999px;
  background: #f4f4f6;
}

.auth-tabs :deep(.el-tabs__item) {
  height: 40px;
  border-radius: 999px;
  color: #63636a;
  font-size: 14px;
  font-weight: 550;
  transition: color 0.18s ease, background-color 0.18s ease;
}

.auth-tabs :deep(.el-tabs__item.is-active) {
  border-radius: 999px;
  background: #111114;
  color: #fff;
}

.auth-tabs :deep(.el-tabs__active-bar) {
  display: none;
}

@media (max-width: 520px) {
  .auth-page {
    padding: 24px 16px;
  }

  .auth-card {
    padding: 28px 22px 24px;
    border-radius: 26px;
  }

  h1 {
    font-size: 24px;
  }
}
</style>
