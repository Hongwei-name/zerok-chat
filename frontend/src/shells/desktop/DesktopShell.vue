<script setup lang="ts">
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<template>
  <main class="desktop-shell">
    <nav class="desktop-nav" aria-label="主导航">
      <RouterLink to="/chat">消息</RouterLink>
      <RouterLink to="/contacts">通讯录</RouterLink>
      <RouterLink to="/settings">设置</RouterLink>
    </nav>
    <section class="desktop-content">
      <h1>{{ t('appName') }}</h1>
      <p>{{ t('desktopShellReady') }}</p>
      <p class="muted">会话列表与消息功能将在后续模块中实现。</p>
    </section>
  </main>
</template>

<style scoped>
.desktop-shell {
  display: grid;
  grid-template-columns: 220px 1fr;
  min-height: 100dvh;
}

.desktop-nav {
  display: grid;
  align-content: start;
  gap: 12px;
  padding: 24px;
  background: white;
  border-right: 1px solid var(--color-border);
}

.desktop-content {
  align-self: center;
  justify-self: center;
  text-align: center;
}

.muted {
  color: var(--color-muted);
}
</style>
