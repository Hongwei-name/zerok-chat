import { isRecord, request, RequestException } from '../http/request'

export interface Contact {
    userId: string
    nickname: string
    avatarUrl: string | null
}

export function listContacts(accessToken: string): Promise<Contact[]> {
    return request('/api/v1/contacts', {
        headers: { Authorization: `Bearer ${accessToken}` },
    }, decodeContacts)
}

function decodeContacts(payload: unknown, status: number): Contact[] {
    if (Array.isArray(payload) === false) {
        throw new RequestException('invalidResponse', status)
    }
    return payload.map((value: unknown) => decodeContact(value, status))
}

function decodeContact(value: unknown, status: number): Contact {
    if (isRecord(value) === false) {
        throw new RequestException('invalidResponse', status)
    }
    const { userId, nickname, avatarUrl } = value
    if (typeof userId !== 'string' || typeof nickname !== 'string') {
        throw new RequestException('invalidResponse', status)
    }
    const validAvatar = avatarUrl === null || avatarUrl === undefined || typeof avatarUrl === 'string'
    if (validAvatar === false) {
        throw new RequestException('invalidResponse', status)
    }
    return { userId, nickname, avatarUrl: typeof avatarUrl === 'string' ? avatarUrl : null }
}
