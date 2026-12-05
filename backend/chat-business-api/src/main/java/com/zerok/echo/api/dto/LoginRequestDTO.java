package com.zerok.echo.api.dto;

/** 认证类 API 契约接受的凭据。 */
public record LoginRequestDTO(String account, String credential) {
}
