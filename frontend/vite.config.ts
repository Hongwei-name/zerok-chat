import tailwindcss from '@tailwindcss/vite'
import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue(), tailwindcss()],
  server: {
    allowedHosts: ['.app.github.dev'],
    proxy: {
      '/ws': {
        target: 'ws://127.0.0.1:2005',
        ws: true,
        changeOrigin: true,
      },
      '/api/v1/conversations': {
        target: 'http://127.0.0.1:2004',
        changeOrigin: true,
      },
      '/api/v1/contacts': {
        target: 'http://127.0.0.1:2004',
        changeOrigin: true,
      },
      // 核心业务路由必须先匹配，避免落入认证服务的通用代理。
      '/api/v1/friendships': {
        target: 'http://127.0.0.1:2004',
        changeOrigin: true,
      },
      '/api/v1/users': {
        target: 'http://127.0.0.1:2004',
        changeOrigin: true,
      },
      '/api': {
        target: 'http://127.0.0.1:2003',
        changeOrigin: true,
      },
    },
  },
  test: {
    include: ['src/**/*.test.ts'],
  },
})
