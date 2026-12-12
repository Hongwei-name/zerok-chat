import { defineStore } from 'pinia'
import { readLoginResponse } from '../errors/loginError'

type SessionError = 'unavailable' | 'invalidResponse'

let sessionInitializationPromise: Promise<boolean> | null = null

export const useAuthStore = defineStore('auth', {
  state: () => ({
    userId: null as string | null,
    displayName: null as string | null,
    avatarUrl: null as string | null,
    accessToken: null as string | null,
    isInitialized: false,
    sessionError: null as SessionError | null,
  }),
  getters: {
    isAuthenticated: (state) => state.userId !== null && state.accessToken !== null,
  },
  actions: {
    setAuthenticatedUser(
      userId: string,
      accessToken: string,
      displayName: string,
      avatarUrl: string | null,
    ) {
      this.userId = userId
      this.accessToken = accessToken
      this.displayName = displayName
      this.avatarUrl = avatarUrl
      this.isInitialized = true
      this.sessionError = null
    },
    clearAuthenticatedUser() {
      this.userId = null
      this.accessToken = null
      this.displayName = null
      this.avatarUrl = null
      this.isInitialized = true
    },
    clearSessionError() {
      this.sessionError = null
    },
    async logout() {
      const response = await fetch('/api/v1/auth/logout', {
        method: 'POST',
        credentials: 'include',
      })
      if (!response.ok) {
        throw new Error('Logout failed')
      }

      this.clearAuthenticatedUser()
      this.sessionError = null
    },
    async initializeSession() {
      if (this.isInitialized) {
        return
      }

      if (sessionInitializationPromise === null) {
        sessionInitializationPromise = this.refreshSession()
      }

      try {
        await sessionInitializationPromise
      } finally {
        this.isInitialized = true
        sessionInitializationPromise = null
      }
    },
    async refreshSession() {
      this.sessionError = null

      try {
        const response = await fetch('/api/v1/auth/refresh', {
          method: 'POST',
          credentials: 'include',
        })
        const result = await readLoginResponse(response)
        if (!response.ok || result?.success !== true || result.data === null) {
          this.clearAuthenticatedUser()
          if (response.status !== 401) {
            this.sessionError = result === null ? 'invalidResponse' : 'unavailable'
          }
          return false
        }

        const user = result.data.user
        this.setAuthenticatedUser(
          String(user.userId),
          result.data.accessToken,
          user.displayName,
          user.avatarUrl,
        )
        return true
      } catch {
        this.clearAuthenticatedUser()
        this.sessionError = 'unavailable'
        return false
      }
    },
  },
})
