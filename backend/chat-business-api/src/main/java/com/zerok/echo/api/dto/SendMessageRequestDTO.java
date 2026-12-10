package com.zerok.echo.api.dto;


public record SendMessageRequestDTO(
        String conversationId,
        String clientMessageId,
        String content,
        String contentType) {
}
