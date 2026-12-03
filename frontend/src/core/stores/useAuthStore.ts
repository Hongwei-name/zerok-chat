import { defineStore } from 'pinia'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    userId: null as string | null,
    accessToken: null as string | null,
  }),
})
