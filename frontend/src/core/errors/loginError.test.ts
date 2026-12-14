import { afterEach, describe, expect, it, vi } from 'vitest'
import { getLoginErrorMessage } from './loginError'
import { RequestException } from '../http/request'
import { logFrontendEvent } from '../logging/logger'

afterEach(() => vi.restoreAllMocks())

describe('login error handling', () => {
    it.each([
        [400, '登录信息无效，请检查账号和密码'],
        [401, '账号或密码错误'],
        [403, '登录请求未获授权，请刷新页面后重试'],
        [404, '登录服务暂不可用，请稍后重试'],
        [429, '尝试次数过多，请稍后重试'],
        [503, '登录服务暂时不可用，请稍后重试'],
    ])('maps HTTP %i to a safe message', (status, message) => {
        expect(getLoginErrorMessage(new RequestException('http', status))).toBe(message)
    })

    it('distinguishes invalid responses from unavailable networks', () => {
        expect(getLoginErrorMessage(new RequestException('invalidResponse', 200)))
            .toBe('登录服务响应异常，请稍后重试')
        expect(getLoginErrorMessage(new RequestException('network', 0)))
            .toBe('无法连接登录服务，请检查网络后重试')
    })

    it('does not display server business messages or exception details', () => {
        expect(getLoginErrorMessage(new RequestException('business', 200, 'PRIVATE_CODE')))
            .toBe('登录失败，请稍后重试')
        expect(getLoginErrorMessage(new Error('private details'))).toBe('登录时发生错误，请稍后重试')
    })

    it('logs the actor, action, and outcome as structured fields', () => {
        const infoSpy = vi.spyOn(console, 'info').mockImplementation(() => {})
        logFrontendEvent({
            actor: { type: 'user', id: '42' }, action: 'auth.login', outcome: 'succeeded',
        })
        expect(infoSpy).toHaveBeenCalledWith('[Echo]', expect.objectContaining({
            actor: { type: 'user', id: '42' }, action: 'auth.login',
            outcome: 'succeeded', timestamp: expect.any(String),
        }))
    })
})
