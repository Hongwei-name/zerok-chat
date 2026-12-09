package com.zerok.echo.auth.security;

import com.zerok.echo.common.security.JwtAccessTokenCodec;
import com.zerok.echo.common.security.TokenClaims;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService implements TokenService {
    private final JwtAccessTokenCodec tokenCodec;
    private final long accessTokenLifetimeSeconds;

    public JwtTokenService(
            JwtAccessTokenCodec tokenCodec,
            @Value("${auth.access-token.lifetime-seconds:900}") long accessTokenLifetimeSeconds) {
        this.tokenCodec = tokenCodec;
        this.accessTokenLifetimeSeconds = accessTokenLifetimeSeconds;
    }

    @Override
    public String issueToken(Long userId, String deviceId, String sessionId) {
        return tokenCodec.issue(userId, deviceId, sessionId, accessTokenLifetimeSeconds);
    }

    @Override
    public TokenClaims verifyToken(String token) {
        return tokenCodec.verify(token);
    }
}
