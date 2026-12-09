package com.zerok.echo.auth.security;

import com.zerok.echo.common.security.TokenClaims;

/** 用于签发和校验认证令牌的契约。 */
public interface TokenService {
    String issueToken(Long userId, String deviceId, String sessionId);

    TokenClaims verifyToken(String token);
}
