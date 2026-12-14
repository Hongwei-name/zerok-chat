package com.zerok.echo.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.gateway.handler.InboundMessageHandler;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
public class GatewayRedisConfig {
    @Bean
    public RedisMessageListenerContainer messageListener(RedisConnectionFactory factory,
            ObjectMapper json, InboundMessageHandler handler) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        container.addMessageListener((message, pattern) -> {
            try {
                handler.sendPush(json.readTree(message.getBody()));
            } catch (IOException exception) {
                org.slf4j.LoggerFactory.getLogger(GatewayRedisConfig.class).warn("invalid_message_event");
            }
        }, new ChannelTopic("echo:chat:message"));
        return container;
    }
}
