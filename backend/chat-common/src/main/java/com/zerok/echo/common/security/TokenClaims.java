package com.zerok.echo.common.security;

public record TokenClaims(
        Long userId,
        String deviceId,
        String sessionId,
        long issuedAtEpochSeconds,
        long expiresAtEpochSeconds) {
}
