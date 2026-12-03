package com.zerok.echo.auth.security;

/** Contract for issuing and validating authentication tokens. */
public interface TokenService {
    String issueToken(Long userId);

    Long verifyToken(String token);
}
