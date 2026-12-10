import { createPinia, setActivePinia } from 'pinia'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { useAuthStore } from './useAuthStore'

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('useAuthStore', () => {
  it('restores the authenticated user through the refresh cookie', async () => {
    setActivePinia(createPinia())
    const fetchMock = vi.fn().mockResolvedValue(
      Response.json({
        success: true,
        code: '0',
        message: 'Success',
        data: {
          accessToken: 'access-token',
          expiresInSeconds: 900,
          user: {
            userId: '9007199254740993',
            displayName: '回声用户',
            avatarUrl: 'https://example.test/avatar.png',
          },
        },
      }),
    )
    vi.stubGlobal('fetch', fetchMock)

    const authStore = useAuthStore()
    await authStore.initializeSession()

    expect(authStore.isAuthenticated).toBe(true)
    expect(authStore.userId).toBe('9007199254740993')
    expect(authStore.displayName).toBe('回声用户')
    expect(authStore.avatarUrl).toBe('https://example.test/avatar.png')
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/refresh', {
      method: 'POST',
      credentials: 'include',
    })
  })
})
