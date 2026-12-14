import { RequestException } from '../http/request'

export function getLoginErrorMessage(error: unknown): string {
    if (error instanceof RequestException === false) {
        return '登录时发生错误，请稍后重试'
    }
    if (error.kind === 'network') {
        return '无法连接登录服务，请检查网络后重试'
    }
    const messages: Record<number, string> = {
        400: '登录信息无效，请检查账号和密码',
        401: '账号或密码错误',
        403: '登录请求未获授权，请刷新页面后重试',
        404: '登录服务暂不可用，请稍后重试',
        429: '尝试次数过多，请稍后重试',
    }
    if (messages[error.status] !== undefined) {
        return messages[error.status]
    }
    if (error.status >= 500) {
        return '登录服务暂时不可用，请稍后重试'
    }
    if (error.kind === 'invalidResponse') {
        return '登录服务响应异常，请稍后重试'
    }
    return '登录失败，请稍后重试'
}
