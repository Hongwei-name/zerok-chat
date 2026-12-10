export interface LoginApiResponse {
  success: boolean
  code: string
  message: string
  data: {
    accessToken: string
    expiresInSeconds: number
    user: {
      userId: string | number
      displayName: string
      avatarUrl: string | null
    }
  } | null
}

export async function readLoginResponse(response: Response): Promise<LoginApiResponse | null> {
  let payload: unknown
  try {
    payload = await response.json()
  } catch {
    return null
  }

  if (!isLoginApiResponse(payload)) {
    return null
  }

  return payload
}

export function getLoginErrorMessage(
  response: Response,
  result: LoginApiResponse | null,
): string {
  if (response.status === 400) {
    return '登录信息无效，请检查账号和密码'
  }

  if (response.status === 401) {
    return '账号或密码错误'
  }

  if (response.status === 403) {
    return '登录请求未获授权，请刷新页面后重试'
  }

  if (response.status === 404) {
    return '登录服务暂不可用，请稍后重试'
  }

  if (response.status === 429) {
    return '尝试次数过多，请稍后重试'
  }

  if (response.status >= 500) {
    return '登录服务暂时不可用，请稍后重试'
  }

  if (!result) {
    return '登录服务响应异常，请稍后重试'
  }

  return '登录失败，请稍后重试'
}

function isLoginApiResponse(payload: unknown): payload is LoginApiResponse {
  if (!isRecord(payload)) {
    return false
  }

  if (
    typeof payload.success !== 'boolean'
    || typeof payload.code !== 'string'
    || typeof payload.message !== 'string'
  ) {
    return false
  }

  if (payload.data === null) {
    return true
  }

  if (!isRecord(payload.data)) {
    return false
  }

  if (
    typeof payload.data.accessToken !== 'string'
    || typeof payload.data.expiresInSeconds !== 'number'
    || !Number.isSafeInteger(payload.data.expiresInSeconds)
    || payload.data.expiresInSeconds <= 0
    || !isRecord(payload.data.user)
  ) {
    return false
  }

  const { userId, displayName, avatarUrl } = payload.data.user
  const isValidUserId = typeof userId === 'string'
    ? /^\d+$/.test(userId)
    : typeof userId === 'number' && Number.isSafeInteger(userId) && userId > 0

  return isValidUserId
    && typeof displayName === 'string'
    && (avatarUrl === null || typeof avatarUrl === 'string')
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}
