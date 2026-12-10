package com.zerok.echo.auth.security;

import com.zerok.echo.common.security.TokenClaims;


public interface TokenService {
    String issueToken(Long userId, String deviceId, String sessionId);

    TokenClaims verifyToken(String token);
}
