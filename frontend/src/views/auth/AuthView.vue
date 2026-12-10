<script setup lang="ts">
import { useDeviceShell } from '../../core/composables/useDeviceShell'
import AuthFormPanel from './AuthFormPanel.vue'

const { isMobile } = useDeviceShell()
</script>

<template>
  <main v-if="isMobile" class="auth-page mobile-auth-page">
    <header class="mobile-brand">
      <div class="brand-mark" aria-hidden="true">回</div>
      <h1>回声</h1>
    </header>

    <section class="mobile-form-card" aria-label="登录或注册">
      <AuthFormPanel />
    </section>
  </main>

  <main v-else class="auth-page desktop-auth-page">
    <section class="desktop-auth-shell">
      <aside class="desktop-brand-panel">
        <div class="desktop-brand">
          <div class="desktop-brand-mark" aria-hidden="true">回</div>
          <h1>回声</h1>
        </div>
      </aside>

      <section class="desktop-form-panel" aria-label="登录或注册">
        <div class="desktop-form-content">
          <AuthFormPanel />
        </div>
      </section>
    </section>
  </main>
</template>

<style scoped>
.auth-page {
  min-height: 100dvh;
  font-family: var(--font-family-system);
  background:
    radial-gradient(ellipse at 14% 12%, var(--color-air-ice-glow), transparent 38%),
    radial-gradient(ellipse at 86% 88%, var(--color-air-mint-glow), transparent 36%),
    var(--color-air);
}

.mobile-auth-page {
  display: grid;
  grid-template-rows: auto 1fr;
  align-content: start;
  gap: clamp(36px, 8vh, 64px);
  padding: max(32px, env(safe-area-inset-top, 0px)) 20px
    max(24px, env(safe-area-inset-bottom, 0px));
}

.mobile-brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-mark {
  display: grid;
  width: 42px;
  height: 42px;
  flex: 0 0 42px;
  place-items: center;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-brand-mark);
  background: var(--color-tile);
  color: var(--color-ink);
  font-size: 19px;
  font-weight: 650;
}

.mobile-brand h1,
.desktop-brand h1 {
  margin: 0;
  color: var(--color-ink);
  font-weight: 650;
}

.mobile-brand h1 {
  font-size: 22px;
}

.mobile-form-card {
  align-self: start;
  width: min(100%, 440px);
  justify-self: center;
  padding: 26px 22px 24px;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-card-compact);
  background: var(--color-surface);
  box-shadow: var(--shadow-card);
}

.desktop-auth-page {
  display: grid;
  place-items: center;
  padding: 48px;
}

.desktop-auth-shell {
  display: grid;
  grid-template-columns: minmax(0, 0.82fr) minmax(0, 1.18fr);
  width: min(100%, 1000px);
  min-height: 600px;
  overflow: hidden;
  border: 1px solid var(--color-hairline);
  border-radius: var(--radius-card);
  background: var(--color-surface);
  box-shadow: var(--shadow-card);
}

.desktop-brand-panel {
  display: grid;
  place-items: center;
  padding: 48px;
  background: var(--color-tile);
}

.desktop-brand {
  display: grid;
  justify-items: center;
  gap: 20px;
}

.desktop-brand-mark {
  display: grid;
  width: 84px;
  height: 84px;
  place-items: center;
  border: 1px solid var(--color-hairline);
  border-radius: 28px;
  background: var(--color-surface);
  color: var(--color-ink);
  font-size: 38px;
  font-weight: 650;
}

.desktop-brand h1 {
  font-size: 40px;
}

.desktop-form-panel {
  display: grid;
  align-items: center;
  padding: 56px clamp(40px, 7vw, 76px);
}

.desktop-form-content {
  width: 100%;
  max-width: 380px;
  margin-inline: auto;
}

@media (max-width: 900px) and (min-width: 768px) {
  .desktop-auth-page {
    padding: 32px;
  }

  .desktop-auth-shell {
    grid-template-columns: minmax(0, 0.72fr) minmax(0, 1.28fr);
    min-height: 540px;
  }

  .desktop-brand-panel {
    padding: 32px;
  }

  .desktop-form-panel {
    padding: 40px 32px;
  }
}
</style>
