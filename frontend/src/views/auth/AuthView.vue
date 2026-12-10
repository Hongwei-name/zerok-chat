<script setup lang="ts">
import { ref } from 'vue'
import { ElTabPane, ElTabs } from 'element-plus'
import 'element-plus/theme-chalk/el-tab-pane.css'
import 'element-plus/theme-chalk/el-tabs.css'
import LoginForm from './LoginForm.vue'
import RegisterForm from './RegisterForm.vue'

const activeTab = ref('login')
</script>

<template>
  <main class="auth-page">
    <div class="auth-glow auth-glow-primary" aria-hidden="true"></div>
    <div class="auth-glow auth-glow-secondary" aria-hidden="true"></div>

    <section class="auth-card" aria-labelledby="auth-title">
      <header class="brand">
        <div class="brand-mark" aria-hidden="true">回</div>
        <div>
          <p class="brand-kicker">ECHO · PRIVATE MESSAGING</p>
          <h1 id="auth-title">让每一次对话都有回声</h1>
          <p class="brand-description">安全、轻盈地连接彼此。</p>
        </div>
      </header>

      <ElTabs v-model="activeTab" class="auth-tabs" stretch>
        <ElTabPane label="登录" name="login">
          <LoginForm />
        </ElTabPane>
        <ElTabPane label="注册" name="register">
          <RegisterForm />
        </ElTabPane>
      </ElTabs>

      <footer class="auth-footer">
        <span class="status-dot"></span>
        <span>为你的每一段关系，留一处安心的空间</span>
      </footer>
    </section>

    <p class="page-caption">ECHO · CONNECT WITH CARE</p>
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
  align-items: flex-start;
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

.brand-kicker {
  margin: 1px 0 8px;
  color: #6d8fc8;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 1.7px;
}

h1 {
  margin: 0;
  color: #202b3c;
  font-size: 21px;
  font-weight: 650;
  letter-spacing: 0.2px;
}

.brand-description {
  margin: 8px 0 0;
  color: #7c8798;
  font-size: 13px;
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

.auth-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding-top: 20px;
  border-top: 1px solid #f0f2f6;
  color: #969eaa;
  font-size: 11px;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #409eff;
  box-shadow: 0 0 0 3px rgb(64 158 255 / 12%);
}

.page-caption {
  position: absolute;
  bottom: 20px;
  margin: 0;
  color: #a7afbb;
  font-size: 9px;
  letter-spacing: 2px;
}

.auth-glow {
  position: absolute;
  width: 380px;
  height: 380px;
  border-radius: 50%;
  filter: blur(1px);
  pointer-events: none;
}

.auth-glow-primary {
  top: -240px;
  left: -150px;
  border: 1px solid rgb(64 158 255 / 15%);
}

.auth-glow-secondary {
  right: -200px;
  bottom: -240px;
  border: 1px solid rgb(109 135 255 / 16%);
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

  .page-caption {
    bottom: 8px;
  }
}
</style>
