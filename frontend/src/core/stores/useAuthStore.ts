import { defineStore } from 'pinia'
import * as authApi from '../api/authApi'
import { HTTP_UNAUTHORIZED, RequestException } from '../http/request'

type SessionError = 'unavailable' | 'invalidResponse'

const sessionRefreshes = new WeakMap<object, Promise<boolean>>()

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
            await authApi.logout()
            this.clearAuthenticatedUser()
            this.sessionError = null
        },
        async initializeSession() {
            if (this.isInitialized) {
                return
            }
            await this.refreshSession()
            this.isInitialized = true
        },
        refreshSession(): Promise<boolean> {
            const pending = sessionRefreshes.get(this)
            if (pending !== undefined) {
                return pending
            }
            // 刷新 Cookie 会轮换，因此同一 store 的并发请求必须共用刷新。
            const refresh = this.restoreSession().finally(() => sessionRefreshes.delete(this))
            sessionRefreshes.set(this, refresh)
            return refresh
        },
        async restoreSession(): Promise<boolean> {
            this.sessionError = null
            try {
                const session = await authApi.refreshSession()
                const user = session.user
                this.setAuthenticatedUser(
                    String(user.userId), session.accessToken, user.displayName, user.avatarUrl,
                )
                return true
            } catch (error) {
                this.clearAuthenticatedUser()
                if (error instanceof RequestException && error.status === HTTP_UNAUTHORIZED) {
                    return false
                }
                this.sessionError = error instanceof RequestException && error.kind === 'invalidResponse'
                    ? 'invalidResponse'
                    : 'unavailable'
                return false
            }
        },
    },
})
