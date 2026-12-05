package com.zerok.echo.auth.security;

/** 用于签发和校验认证令牌的契约。 */
public interface TokenService {
    String issueToken(Long userId);

    Long verifyToken(String token);
}
