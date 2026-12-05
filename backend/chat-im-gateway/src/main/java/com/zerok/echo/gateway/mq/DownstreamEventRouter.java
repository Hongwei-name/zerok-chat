package com.zerok.echo.gateway.mq;

import com.zerok.echo.api.event.MessageCreatedEvent;

/** 将下游消息事件路由到已连接的客户端会话。 */
public interface DownstreamEventRouter {
    void route(MessageCreatedEvent event);
}
