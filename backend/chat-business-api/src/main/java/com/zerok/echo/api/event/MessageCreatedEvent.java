package com.zerok.echo.api.event;

import java.time.Instant;

/** 核心服务持久化消息后发出的 MQ 事件。 */
public record MessageCreatedEvent(
        String eventId,
        String messageId,
        String conversationId,
        Long senderId,
        Instant occurredAt) {
}
