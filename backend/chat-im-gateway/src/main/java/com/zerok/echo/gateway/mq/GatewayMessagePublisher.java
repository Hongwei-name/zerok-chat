package com.zerok.echo.gateway.mq;

import com.zerok.echo.api.event.MessageCreatedEvent;

/** Publishes gateway-originated events to the configured message broker. */
public interface GatewayMessagePublisher {
    void publish(MessageCreatedEvent event);
}
