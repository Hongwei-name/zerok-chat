import { HTTP_UNAUTHORIZED, RequestException } from './request'

export interface RequestSession {
    accessToken: string | null
    refreshSession(): Promise<boolean>
    clearAuthenticatedUser(): void
}

export async function authenticatedRequest<T>(
    session: RequestSession,
    send: (accessToken: string) => Promise<T>,
): Promise<T> {
    const token = session.accessToken
    if (token === null) {
        throw new RequestException('http', HTTP_UNAUTHORIZED)
    }
    try {
        return await send(token)
    } catch (error) {
        if (isUnauthorized(error) === false) {
            throw error
        }
    }

    // 旧 token 的迟到 401 复用已完成的刷新，避免再次轮换 Cookie。
    const refreshed = session.accessToken !== null && session.accessToken !== token
        ? true
        : await session.refreshSession()
    if (refreshed === false || session.accessToken === null) {
        throw new RequestException('http', HTTP_UNAUTHORIZED)
    }
    try {
        // 仅重放一次，避免已吊销会话不断刷新。
        return await send(session.accessToken)
    } catch (error) {
        if (isUnauthorized(error)) {
            session.clearAuthenticatedUser()
        }
        throw error
    }
}

function isUnauthorized(error: unknown): boolean {
    return error instanceof RequestException && error.status === HTTP_UNAUTHORIZED
}
