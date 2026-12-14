import { decodeResult, isRecord, request, RequestException } from '../http/request'

export interface AuthSessionData {
    accessToken: string
    expiresInSeconds: number
    user: {
        userId: string | number
        displayName: string
        avatarUrl: string | null
    }
}

export function login(credentials: {
    account: string
    credential: string
    deviceId: string
    platform: string
}): Promise<AuthSessionData> {
    return request('/api/v1/auth/login', {
        method: 'POST',
        credentials: 'include',
        json: credentials,
    }, decodeSession)
}

export function register(account: string, credential: string): Promise<void> {
    return request('/api/v1/auth/register', {
        method: 'POST',
        credentials: 'include',
        json: { account, credential },
    }, decodeEmptyResult)
}

export function refreshSession(): Promise<AuthSessionData> {
    return request('/api/v1/auth/refresh', {
        method: 'POST',
        credentials: 'include',
    }, decodeSession)
}

export function logout(): Promise<void> {
    return request('/api/v1/auth/logout', {
        method: 'POST',
        credentials: 'include',
    }, decodeEmptyResult)
}

function decodeEmptyResult(payload: unknown, status: number): void {
    if (decodeResult(payload, status) !== null) {
        throw new RequestException('invalidResponse', status)
    }
}

function decodeSession(payload: unknown, status: number): AuthSessionData {
    const data = decodeResult(payload, status)
    if (isRecord(data) === false) {
        throw new RequestException('invalidResponse', status)
    }
    if (typeof data.accessToken !== 'string' || data.accessToken.trim().length === 0) {
        throw new RequestException('invalidResponse', status)
    }
    if (typeof data.expiresInSeconds !== 'number'
        || Number.isSafeInteger(data.expiresInSeconds) === false || data.expiresInSeconds <= 0) {
        throw new RequestException('invalidResponse', status)
    }
    if (isRecord(data.user) === false) {
        throw new RequestException('invalidResponse', status)
    }
    const { userId, displayName, avatarUrl } = data.user
    const validUserId = typeof userId === 'string'
        ? /^\d+$/.test(userId)
        : typeof userId === 'number' && Number.isSafeInteger(userId) && userId > 0
    if (validUserId === false || typeof displayName !== 'string'
        || (avatarUrl !== null && typeof avatarUrl !== 'string')) {
        throw new RequestException('invalidResponse', status)
    }
    return {
        accessToken: data.accessToken,
        expiresInSeconds: data.expiresInSeconds,
        user: { userId: userId as string | number, displayName: displayName as string, avatarUrl },
    }
}
