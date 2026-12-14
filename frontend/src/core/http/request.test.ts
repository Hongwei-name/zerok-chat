import { afterEach, describe, expect, it, vi } from 'vitest'
import { login, logout, register } from '../api/authApi'
import { listContacts } from '../api/contactApi'
import { decodeResult, request } from './request'

afterEach(() => vi.unstubAllGlobals())

const sessionPayload = {
    success: true, code: '0', message: 'Success',
    data: {
        accessToken: 'access-token', expiresInSeconds: 900,
        user: { userId: '9007199254740993', displayName: '用户', avatarUrl: null },
    },
}
const credentials = { account: 'user', credential: 'password', deviceId: 'device', platform: 'WEB' }

describe('request', () => {
    it('preserves HTTP status and business code before attempting success validation', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json({ code: 'AUTH_FAILED' }, { status: 401 })))
        await expect(request('/test', {}, decodeResult)).rejects.toMatchObject({
            kind: 'http', status: 401, code: 'AUTH_FAILED',
        })
    })

    it.each([401, 403, 503])('preserves status %i even for an HTML error', async (status) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('<html>error</html>', { status })))
        await expect(request('/test', {}, decodeResult)).rejects.toMatchObject({ kind: 'http', status })
    })

    it.each([
        { success: false, code: 'AUTH_FAILED', message: 'Failure', data: null },
        { success: true, code: 'AUTH_FAILED', message: 'Failure', data: null },
    ])('rejects business failure on HTTP success', async (payload) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json(payload)))
        await expect(request('/test', {}, decodeResult)).rejects.toMatchObject({
            kind: 'business', status: 200, code: 'AUTH_FAILED',
        })
    })

    it.each([new TypeError('offline'), new DOMException('aborted', 'AbortError')])(
        'normalizes network and cancellation failures', async (error) => {
            vi.stubGlobal('fetch', vi.fn().mockRejectedValue(error))
            await expect(request('/test', {}, decodeResult)).rejects.toMatchObject({ kind: 'network', status: 0 })
        },
    )

    it('rejects malformed JSON rather than reporting an outage', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{broken')))
        await expect(listContacts('token')).rejects.toMatchObject({ kind: 'invalidResponse', status: 200 })
    })

    it('serializes login credentials and retains cookies without exposing an authorization header', async () => {
        const fetchMock = vi.fn().mockResolvedValue(Response.json(sessionPayload))
        vi.stubGlobal('fetch', fetchMock)
        expect((await login(credentials)).user.userId).toBe('9007199254740993')
        expect(fetchMock).toHaveBeenCalledWith('/api/v1/auth/login', {
            method: 'POST', credentials: 'include', headers: { 'content-type': 'application/json' },
            body: JSON.stringify(credentials),
        })
    })

    it.each([
        {}, { ...sessionPayload, data: null },
        { ...sessionPayload, data: { ...sessionPayload.data, accessToken: '' } },
        { ...sessionPayload, data: { ...sessionPayload.data, expiresInSeconds: 0 } },
        { ...sessionPayload, data: { ...sessionPayload.data, user: { userId: {}, displayName: '用户' } } },
    ])('rejects malformed successful login data', async (payload) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json(payload)))
        await expect(login(credentials)).rejects.toMatchObject({ kind: 'invalidResponse' })
    })

    it('validates registration and logout business envelopes', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(Response.json({ success: false, code: 'DUPLICATE', message: '', data: null }))
            .mockResolvedValueOnce(Response.json({ success: true, code: '0', message: '', data: null }))
        vi.stubGlobal('fetch', fetchMock)
        await expect(register('user', 'password')).rejects.toMatchObject({ kind: 'business', code: 'DUPLICATE' })
        await expect(logout()).resolves.toBeUndefined()
    })

    it.each([
        new Headers({ 'X-Client': 'echo' }),
        [['X-Client', 'echo']] as [string, string][],
    ])('preserves supplied headers while encoding JSON', async (headers) => {
        const fetchMock = vi.fn().mockResolvedValue(
            Response.json({ success: true, code: '0', message: '', data: null }),
        )
        vi.stubGlobal('fetch', fetchMock)
        await request('/test', { headers, json: { value: true } }, decodeResult)
        expect(fetchMock).toHaveBeenCalledWith('/test', {
            headers: { 'content-type': 'application/json', 'x-client': 'echo' },
            body: JSON.stringify({ value: true }),
        })
    })

    it.each([{}, [null], [{ userId: 42, nickname: '用户' }]])('rejects malformed contacts', async (payload) => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(Response.json(payload)))
        await expect(listContacts('token')).rejects.toMatchObject({ kind: 'invalidResponse' })
    })
})
