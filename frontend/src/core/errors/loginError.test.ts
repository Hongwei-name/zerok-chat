import { afterEach, describe, expect, it, vi } from 'vitest'
import { getLoginErrorMessage, readLoginResponse } from './loginError'
import { logFrontendEvent } from '../logging/logger'

afterEach(() => {
  vi.restoreAllMocks()
})

describe('login error handling', () => {
  it('accepts a large string user ID and the current user profile fields', async () => {
    const response = Response.json({
      success: true,
      code: '0',
      message: 'Success',
      data: {
        accessToken: 'access-token',
        expiresInSeconds: 900,
        user: {
          userId: '9007199254740993',
          displayName: '回声用户',
          avatarUrl: null,
        },
      },
    })

    const result = await readLoginResponse(response)

    expect(result?.data?.user.userId).toBe('9007199254740993')
  })

  it('uses a friendly message when the server returns an empty unauthorized response', async () => {
    const response = new Response('', { status: 401 })
    const result = await readLoginResponse(response)

    expect(result).toBeNull()
    expect(getLoginErrorMessage(response, result)).toBe('账号或密码错误')
  })

  it('handles an empty successful response without exposing a JSON parser error', async () => {
    const response = new Response('', { status: 200 })
    const result = await readLoginResponse(response)

    expect(result).toBeNull()
    expect(getLoginErrorMessage(response, result)).toBe('登录服务响应异常，请稍后重试')
  })

  it('rejects malformed login response data', async () => {
    const response = Response.json({ success: true, code: '0', message: 'Success', data: {} })

    expect(await readLoginResponse(response)).toBeNull()
  })

  it('reports server outages in user-facing language', () => {
    const response = new Response('', { status: 503 })

    expect(getLoginErrorMessage(response, null)).toBe('登录服务暂时不可用，请稍后重试')
  })

  it('logs the actor, action, and outcome as structured fields', () => {
    const infoSpy = vi.spyOn(console, 'info').mockImplementation(() => {})

    logFrontendEvent({
      actor: { type: 'user', id: '42' },
      action: 'auth.login',
      outcome: 'succeeded',
    })

    expect(infoSpy).toHaveBeenCalledWith(
      '[Echo]',
      expect.objectContaining({
        actor: { type: 'user', id: '42' },
        action: 'auth.login',
        outcome: 'succeeded',
        timestamp: expect.any(String),
      }),
    )
  })
})
