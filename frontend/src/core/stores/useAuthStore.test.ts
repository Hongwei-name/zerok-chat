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

  it('clears the authenticated user after server logout succeeds', async () => {
    setActivePinia(createPinia())
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      Response.json({ success: true, code: '0', message: 'Success', data: null }),
    ))
    const authStore = useAuthStore()
    authStore.setAuthenticatedUser('42', 'access-token', '用户', null)

    await authStore.logout()

    expect(authStore.isAuthenticated).toBe(false)
    expect(authStore.isInitialized).toBe(true)
    expect(fetch).toHaveBeenCalledWith('/api/v1/auth/logout', {
      method: 'POST',
      credentials: 'include',
    })
  })

  it('keeps the authenticated user when server logout fails', async () => {
    setActivePinia(createPinia())
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 503 })))
    const authStore = useAuthStore()
    authStore.setAuthenticatedUser('42', 'access-token', '用户', null)

    await expect(authStore.logout()).rejects.toMatchObject({ kind: 'http', status: 503 })

    expect(authStore.isAuthenticated).toBe(true)
  })
})
