package com.zerok.echo.api.dto;

/** Credentials accepted by authentication-facing API contracts. */
public record LoginRequestDTO(String account, String credential) {
}
