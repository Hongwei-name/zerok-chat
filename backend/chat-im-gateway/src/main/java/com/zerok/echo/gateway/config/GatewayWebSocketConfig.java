package com.zerok.echo.gateway.config;

import com.zerok.echo.gateway.handler.InboundMessageHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class GatewayWebSocketConfig implements WebSocketConfigurer {
    private final InboundMessageHandler handler;
    private final String[] origins;

    public GatewayWebSocketConfig(InboundMessageHandler handler,
            @Value("${auth.allowed-origins}") String origins) {
        this.handler = handler;
        this.origins = origins.split(",");
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws").setAllowedOrigins(origins);
    }
}
