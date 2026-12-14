import { createPinia, setActivePinia } from 'pinia'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { useAuthStore } from './useAuthStore'
import { useContactStore } from './useContactStore'

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('useContactStore', () => {
  it('loads the authenticated user contact profiles', async () => {
    setActivePinia(createPinia())
    const authStore = useAuthStore()
    authStore.setAuthenticatedUser('42', 'access-token', '当前用户', null)
    const fetchMock = vi.fn().mockResolvedValue(
      Response.json([
        {
          userId: '84',
          nickname: '联系人',
          avatarUrl: null,
        },
      ]),
    )
    vi.stubGlobal('fetch', fetchMock)

    const contactStore = useContactStore()
    await contactStore.loadContacts()

    expect(fetchMock).toHaveBeenCalledWith('/api/v1/contacts', {
      headers: { Authorization: 'Bearer access-token' },
    })
    expect(contactStore.status).toBe('ready')
    expect(contactStore.contacts).toEqual([
      { userId: '84', nickname: '联系人', avatarUrl: null },
    ])
  })

  it('refreshes an expired access token before retrying contacts', async () => {
    setActivePinia(createPinia())
    const authStore = useAuthStore()
    authStore.setAuthenticatedUser('42', 'expired-token', '当前用户', null)
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(new Response(null, { status: 401 }))
      .mockResolvedValueOnce(
        Response.json({
          success: true,
          code: '0',
          message: 'Success',
          data: {
            accessToken: 'new-access-token',
            expiresInSeconds: 900,
            user: {
              userId: '42',
              displayName: '当前用户',
              avatarUrl: null,
            },
          },
        }),
      )
      .mockResolvedValueOnce(Response.json([]))
    vi.stubGlobal('fetch', fetchMock)

    await useContactStore().loadContacts()

    expect(fetchMock).toHaveBeenNthCalledWith(1, '/api/v1/contacts', {
      headers: { Authorization: 'Bearer expired-token' },
    })
    expect(fetchMock).toHaveBeenNthCalledWith(2, '/api/v1/auth/refresh', {
      method: 'POST',
      credentials: 'include',
    })
    expect(fetchMock).toHaveBeenNthCalledWith(3, '/api/v1/contacts', {
      headers: { Authorization: 'Bearer new-access-token' },
    })
    expect(authStore.accessToken).toBe('new-access-token')
  })

  it('reports malformed JSON as an invalid response', async () => {
    setActivePinia(createPinia())
    useAuthStore().setAuthenticatedUser('42', 'token', '用户', null)
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{broken')))
    const store = useContactStore()
    await store.loadContacts()
    expect(store.errorCode).toBe('invalidResponse')
    expect(store.status).toBe('error')
  })
})
