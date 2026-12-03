package com.zerok.echo.auth.security;

/** Authenticated principal data attached to the current request context. */
public record LoginContext(Long userId, String deviceId) {
}
