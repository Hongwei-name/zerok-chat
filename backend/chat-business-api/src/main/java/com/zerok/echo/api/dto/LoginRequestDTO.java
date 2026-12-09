package com.zerok.echo.api.dto;

/** 登录凭据及发起登录的设备信息。 */
public record LoginRequestDTO(
        String account,
        String credential,
        String deviceId,
        String platform,
        String clientVersion) {
}
