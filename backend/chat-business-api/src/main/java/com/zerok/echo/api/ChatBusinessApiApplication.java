package com.zerok.echo.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.zerok.echo")
public class ChatBusinessApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatBusinessApiApplication.class, args);
    }
}
