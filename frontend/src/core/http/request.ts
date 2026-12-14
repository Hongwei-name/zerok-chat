export type RequestErrorKind = 'http' | 'business' | 'invalidResponse' | 'network'

export class RequestException extends Error {
    constructor(
        public readonly kind: RequestErrorKind,
        public readonly status: number,
        public readonly code: string | null = null,
    ) {
        super(`Request failed: ${kind} (${status})`)
        this.name = 'RequestException'
    }
}

export type ResponseDecoder<T> = (payload: unknown, status: number) => T
export type RequestOptions = Omit<RequestInit, 'body'> & { json?: unknown }

const HTTP_UNAUTHORIZED = 401
export { HTTP_UNAUTHORIZED }

export async function request<T>(
    url: string,
    options: RequestOptions,
    decode: ResponseDecoder<T>,
): Promise<T> {
    const init = createRequestInit(options)
    let response: Response
    try {
        response = await fetch(url, init)
    } catch {
        throw new RequestException('network', 0)
    }

    const payload: unknown = await response.json().catch(() => undefined)
    if (response.ok === false) {
        const code = isRecord(payload) && typeof payload.code === 'string' ? payload.code : null
        throw new RequestException('http', response.status, code)
    }

    return decode(payload, response.status)
}

function createRequestInit(options: RequestOptions): RequestInit {
    const { json, ...init } = options
    if (json === undefined) {
        return init
    }
    const headers = new Headers(init.headers)
    headers.set('Content-Type', 'application/json')
    return {
        ...init,
        headers: Object.fromEntries(headers),
        body: JSON.stringify(json),
    }
}

export function decodeResult(payload: unknown, status: number): unknown {
    if (isRecord(payload) === false) {
        throw new RequestException('invalidResponse', status)
    }
    if (typeof payload.success !== 'boolean' || typeof payload.code !== 'string'
        || typeof payload.message !== 'string' || Object.hasOwn(payload, 'data') === false) {
        throw new RequestException('invalidResponse', status)
    }
    if (payload.success === false || payload.code !== '0') {
        throw new RequestException('business', status, payload.code)
    }
    return payload.data
}

export function isRecord(value: unknown): value is Record<string, unknown> {
    return typeof value === 'object' && value !== null && Array.isArray(value) === false
}
