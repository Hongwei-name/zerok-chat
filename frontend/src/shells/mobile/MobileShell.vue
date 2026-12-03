<script setup lang="ts">
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<template>
  <main class="mobile-shell">
    <section class="mobile-content">
      <h1>{{ t('appName') }}</h1>
      <p>{{ t('mobileShellReady') }}</p>
    </section>
    <nav class="mobile-tabs" aria-label="底部导航">
      <RouterLink to="/m/tabs/sessions">消息</RouterLink>
      <RouterLink to="/m/tabs/contacts">通讯录</RouterLink>
      <RouterLink to="/m/tabs/profile">我的</RouterLink>
    </nav>
  </main>
</template>

<style scoped>
.mobile-shell {
  display: grid;
  grid-template-rows: 1fr auto;
  min-height: 100dvh;
  padding-bottom: env(safe-area-inset-bottom, 0px);
}

.mobile-content {
  align-self: center;
  justify-self: center;
  text-align: center;
}

.mobile-tabs {
  display: flex;
  justify-content: space-around;
  padding: 16px 8px;
  background: white;
  border-top: 1px solid var(--color-border);
}
</style>
