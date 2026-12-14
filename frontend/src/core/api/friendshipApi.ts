import { decodeResult, isRecord, request, RequestException } from '../http/request'

export interface FriendRequest {
    userId: string
    nickname: string
    avatarUrl: string | null
}

const MAX_USER_ID = 9223372036854775807n

export function listPendingFriendRequests(accessToken: string): Promise<FriendRequest[]> {
    return request('/api/v1/friendships/requests/pending', {
        headers: { Authorization: `Bearer ${accessToken}` },
    }, (payload, status) => {
        const data = decodeResult(payload, status)
        if (Array.isArray(data) === false) {
            throw new RequestException('invalidResponse', status)
        }
        return data.map((value: unknown) => decodeFriendRequest(value, status))
    })
}

export function acceptFriendRequest(userId: string, accessToken: string): Promise<void> {
    return resolveFriendRequest(userId, accessToken, 'accept')
}

export function rejectFriendRequest(userId: string, accessToken: string): Promise<void> {
    return resolveFriendRequest(userId, accessToken, 'reject')
}

function resolveFriendRequest(userId: string, accessToken: string, action: 'accept' | 'reject'): Promise<void> {
    const applicantUserId = decodeUserId(userId, 0)
    return request(`/api/v1/friendships/requests/${encodeURIComponent(applicantUserId)}/${action}`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${accessToken}` },
    }, decodeEmptyResult)
}

function decodeEmptyResult(payload: unknown, status: number): void {
    if (decodeResult(payload, status) !== null) {
        throw new RequestException('invalidResponse', status)
    }
}

function decodeFriendRequest(value: unknown, status: number): FriendRequest {
    if (isRecord(value) === false) {
        throw new RequestException('invalidResponse', status)
    }
    const userId = decodeUserId(value.userId, status)
    const nickname = decodeOptionalText(value.nickname, status)
    const username = decodeOptionalText(value.username, status)
    const avatarUrl = decodeOptionalText(value.avatarUrl, status)
    return { userId, nickname: nickname ?? username ?? `用户 ${userId}`, avatarUrl }
}

function decodeOptionalText(value: unknown, status: number): string | null {
    if (value === null || value === undefined) {
        return null
    }
    if (typeof value !== 'string') {
        throw new RequestException('invalidResponse', status)
    }
    return value.trim() || null
}

function decodeUserId(value: unknown, status: number): string {
    // JSON 数字在解码前可能已丢失精度，不能将不安全整数转换后用于审批。
    const safeNumber = typeof value === 'number' && Number.isSafeInteger(value) && value > 0
    const userId = safeNumber ? String(value) : value
    if (typeof userId !== 'string' || /^[1-9]\d{0,18}$/.test(userId) === false) {
        throw new RequestException('invalidResponse', status)
    }
    if (BigInt(userId) > MAX_USER_ID) {
        throw new RequestException('invalidResponse', status)
    }
    return userId
}

export function sendFriendRequest(targetUserId: string, accessToken: string): Promise<void> {
    return request('/api/v1/friendships/sendRequest', {
        method: 'POST',
        headers: { Authorization: `Bearer ${accessToken}` },
        // 用户 ID 可能超过 JavaScript 安全整数范围，保留十进制字符串供后端 Long 解析。
        json: { targetUserId },
    }, (payload, status) => {
        if (decodeResult(payload, status) !== null) {
            throw new RequestException('invalidResponse', status)
        }
    })
}
