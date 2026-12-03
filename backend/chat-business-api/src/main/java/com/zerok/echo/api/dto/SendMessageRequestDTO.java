package com.zerok.echo.api.dto;

/** Cross-module command for submitting a message. */
public record SendMessageRequestDTO(
        String conversationId,
        String clientMessageId,
        String content,
        String contentType) {
}
