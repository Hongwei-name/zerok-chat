import { createPinia, setActivePinia } from 'pinia'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { useAuthStore } from '../stores/useAuthStore'
import { authenticatedRequest } from './authenticatedRequest'
import { RequestException } from './request'

afterEach(() => vi.unstubAllGlobals())

function createSession() {
    return {
        accessToken: 'old-token' as string | null,
        refreshSession: vi.fn(async () => true),
        clearAuthenticatedUser: vi.fn(),
    }
}

function refreshedPayload() {
    return Response.json({
        success: true, code: '0', message: 'Success',
        data: {
            accessToken: 'new-token', expiresInSeconds: 900,
            user: { userId: '42', displayName: '用户', avatarUrl: null },
        },
    })
}

describe('authenticatedRequest', () => {
    it('does not send a request when no access token is available', async () => {
        const session = createSession()
        session.accessToken = null
        const send = vi.fn()
        await expect(authenticatedRequest(session, send)).rejects.toMatchObject({ status: 401 })
        expect(send).not.toHaveBeenCalled()
        expect(session.refreshSession).not.toHaveBeenCalled()
    })

    it.each([403, 500])('does not refresh or replay HTTP %i', async (status) => {
        const session = createSession()
        const send = vi.fn().mockRejectedValue(new RequestException('http', status))
        await expect(authenticatedRequest(session, send)).rejects.toMatchObject({ status })
        expect(send).toHaveBeenCalledTimes(1)
        expect(session.refreshSession).not.toHaveBeenCalled()
    })

    it('clears authentication after a second 401 without looping', async () => {
        const session = createSession()
        session.refreshSession.mockImplementation(async () => {
            session.accessToken = 'new-token'
            return true
        })
        const send = vi.fn().mockRejectedValue(new RequestException('http', 401))
        await expect(authenticatedRequest(session, send)).rejects.toMatchObject({ status: 401 })
        expect(send.mock.calls).toEqual([['old-token'], ['new-token']])
        expect(session.refreshSession).toHaveBeenCalledTimes(1)
        expect(session.clearAuthenticatedUser).toHaveBeenCalledTimes(1)
    })

    it('does not replay when refresh fails', async () => {
        const session = createSession()
        session.refreshSession.mockResolvedValue(false)
        const send = vi.fn().mockRejectedValue(new RequestException('http', 401))
        await expect(authenticatedRequest(session, send)).rejects.toMatchObject({ status: 401 })
        expect(send).toHaveBeenCalledTimes(1)
    })

    it('shares a rotating-cookie refresh between concurrent 401s', async () => {
        setActivePinia(createPinia())
        const store = useAuthStore()
        store.setAuthenticatedUser('42', 'old-token', '用户', null)
        const fetchMock = vi.fn().mockResolvedValue(refreshedPayload())
        vi.stubGlobal('fetch', fetchMock)
        const send = vi.fn(async (token: string) => {
            if (token === 'old-token') {
                throw new RequestException('http', 401)
            }
            return token
        })
        await expect(Promise.all([
            authenticatedRequest(store, send), authenticatedRequest(store, send),
        ])).resolves.toEqual(['new-token', 'new-token'])
        expect(fetchMock).toHaveBeenCalledTimes(1)
    })

    it('reuses an already refreshed token after a late old-token 401', async () => {
        const session = createSession()
        const send = vi.fn(async (token: string) => {
            if (token === 'old-token') {
                session.accessToken = 'new-token'
                throw new RequestException('http', 401)
            }
            return token
        })
        await expect(authenticatedRequest(session, send)).resolves.toBe('new-token')
        expect(session.refreshSession).not.toHaveBeenCalled()
    })

    it('keeps refresh state isolated between Pinia instances', async () => {
        const first = useAuthStore(createPinia())
        const second = useAuthStore(createPinia())
        const fetchMock = vi.fn().mockImplementation(async () => refreshedPayload())
        vi.stubGlobal('fetch', fetchMock)
        await Promise.all([first.refreshSession(), second.refreshSession()])
        expect(fetchMock).toHaveBeenCalledTimes(2)
    })
})
