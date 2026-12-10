package com.zerok.echo.api.dto;


public record LoginRequestDTO(
        String account,
        String credential,
        String deviceId,
        String platform,
        String clientVersion) {
}
