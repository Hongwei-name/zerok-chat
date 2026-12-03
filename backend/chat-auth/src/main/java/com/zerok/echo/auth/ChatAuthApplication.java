package com.zerok.echo.auth;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Authentication service entry point. */
@SpringBootApplication(scanBasePackages = "com.zerok.echo")
@MapperScan("com.zerok.echo.auth.mapper")
public class ChatAuthApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatAuthApplication.class, args);
    }
}
