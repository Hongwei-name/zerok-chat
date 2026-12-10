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
  padding: 48px 20px;
  background:
    radial-gradient(ellipse at 12% 18%, rgb(64 158 255 / 9%), transparent 34%),
    radial-gradient(ellipse at 88% 82%, rgb(109 135 255 / 8%), transparent 32%),
    #f5f7fb;
}

.auth-card {
  position: relative;
  z-index: 1;
  width: min(100%, 456px);
  padding: 38px 40px 24px;
  border: 1px solid rgb(226 232 241 / 90%);
  border-radius: 22px;
  background: rgb(255 255 255 / 94%);
  box-shadow: 0 24px 70px rgb(34 55 90 / 10%);
  backdrop-filter: blur(18px);
}

.brand {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 30px;
}

.brand-mark {
  display: grid;
  width: 48px;
  height: 48px;
  flex: 0 0 48px;
  place-items: center;
  border-radius: 15px;
  background: linear-gradient(145deg, #409eff, #4777e8);
  box-shadow: 0 9px 22px rgb(64 158 255 / 24%);
  color: #fff;
  font-size: 24px;
  font-weight: 700;
}

h1 {
  margin: 0;
  color: #202b3c;
  font-size: 24px;
  font-weight: 650;
  letter-spacing: 0.2px;
}

.auth-tabs :deep(.el-tabs__header) {
  margin-bottom: 23px;
}

.auth-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 1px;
  background: #edf0f5;
}

.auth-tabs :deep(.el-tabs__item) {
  height: 44px;
  color: #8993a2;
  font-size: 15px;
  font-weight: 550;
}

.auth-tabs :deep(.el-tabs__item.is-active) {
  color: #347fe0;
}

.auth-tabs :deep(.el-tabs__active-bar) {
  height: 2px;
  border-radius: 2px;
  background: #409eff;
}

@media (max-width: 520px) {
  .auth-page {
    padding: 24px 16px;
  }

  .auth-card {
    padding: 30px 24px 20px;
    border-radius: 18px;
  }

  .brand {
    gap: 13px;
  }

  h1 {
    font-size: 18px;
  }
}
</style>
