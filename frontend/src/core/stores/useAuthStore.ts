import { defineStore } from 'pinia'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    userId: null as string | null,
    accessToken: null as string | null,
  }),
  actions: {
    setAuthenticatedUser(userId: string, accessToken: string) {
      this.userId = userId
      this.accessToken = accessToken
    },
  },
})
