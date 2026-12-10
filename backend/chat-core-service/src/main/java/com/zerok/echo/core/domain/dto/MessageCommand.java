package com.zerok.echo.core.domain.dto;


public record MessageCommand(
        String conversationId,
        Long senderId,
        String clientMessageId,
        String content) {
}
