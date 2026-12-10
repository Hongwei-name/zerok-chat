package com.zerok.echo.gateway.mq;

import com.zerok.echo.api.event.MessageCreatedEvent;


public interface GatewayMessagePublisher {
    void publish(MessageCreatedEvent event);
}
