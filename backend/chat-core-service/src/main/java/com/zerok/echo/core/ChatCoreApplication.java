package com.zerok.echo.core;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 核心领域服务入口。 */
@SpringBootApplication(scanBasePackages = "com.zerok.echo")
@MapperScan("com.zerok.echo.core.mapper")
public class ChatCoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatCoreApplication.class, args);
    }
}
