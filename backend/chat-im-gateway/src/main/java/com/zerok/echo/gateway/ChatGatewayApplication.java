package com.zerok.echo.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.zerok.echo")
public class ChatGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatGatewayApplication.class, args);
    }
}
