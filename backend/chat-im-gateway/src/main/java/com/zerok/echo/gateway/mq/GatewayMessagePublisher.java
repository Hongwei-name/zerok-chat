package com.zerok.echo.gateway.mq;

import com.zerok.echo.api.event.MessageCreatedEvent;

/** 将网关产生的事件发布到已配置的消息代理。 */
public interface GatewayMessagePublisher {
    void publish(MessageCreatedEvent event);
}
