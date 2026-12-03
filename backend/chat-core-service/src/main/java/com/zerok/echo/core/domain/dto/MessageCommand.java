package com.zerok.echo.core.domain.dto;

/** Internal command passed from transport adapters to the message domain. */
public record MessageCommand(
        String conversationId,
        Long senderId,
        String clientMessageId,
        String content) {
}
