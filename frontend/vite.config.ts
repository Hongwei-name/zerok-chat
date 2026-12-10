import tailwindcss from '@tailwindcss/vite'
import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue(), tailwindcss()],
  server: {
    allowedHosts: ['.app.github.dev'],
    proxy: {
      '/api/v1/contacts': {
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
