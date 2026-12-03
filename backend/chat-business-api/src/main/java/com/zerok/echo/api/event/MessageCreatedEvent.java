package com.zerok.echo.api.event;

import java.time.Instant;

/** MQ event emitted after a message is persisted by the core service. */
public record MessageCreatedEvent(
        String eventId,
        String messageId,
        String conversationId,
        Long senderId,
        Instant occurredAt) {
}
