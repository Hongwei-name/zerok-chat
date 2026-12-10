package com.zerok.echo.api.event;

import java.time.Instant;


public record MessageCreatedEvent(
        String eventId,
        String messageId,
        String conversationId,
        Long senderId,
        Instant occurredAt) {
}
