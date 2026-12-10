package com.zerok.echo.api.vo;


public record LoginResultVO(String accessToken, long expiresInSeconds, LoginUserVO user) {
}
