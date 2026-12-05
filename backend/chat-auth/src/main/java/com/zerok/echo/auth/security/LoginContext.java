package com.zerok.echo.auth.security;

/** 附加到当前请求上下文中的已认证主体数据。 */
public record LoginContext(Long userId, String deviceId) {
}
