package com.zerok.echo.gateway.mq;

import com.zerok.echo.api.event.MessageCreatedEvent;


public interface DownstreamEventRouter {
    void route(MessageCreatedEvent event);
}
