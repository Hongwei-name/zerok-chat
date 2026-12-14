import { decodeResult, request, RequestException } from '../http/request'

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
