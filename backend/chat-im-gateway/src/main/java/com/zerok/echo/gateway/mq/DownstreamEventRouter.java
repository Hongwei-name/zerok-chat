package com.zerok.echo.gateway.mq;

import com.zerok.echo.api.event.MessageCreatedEvent;

/** Routes downstream message events to connected client sessions. */
public interface DownstreamEventRouter {
    void route(MessageCreatedEvent event);
}
