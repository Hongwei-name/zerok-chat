package com.zerok.echo.auth.service;

import com.zerok.echo.api.vo.LoginResultVO;

public record AuthSession(LoginResultVO loginResult, String refreshToken, long refreshExpiresInSeconds) {
}
