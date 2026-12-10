package com.zerok.echo.media;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;


@SpringBootApplication(scanBasePackages = "com.zerok.echo")
@MapperScan("com.zerok.echo.media.mapper")
public class ChatMediaApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatMediaApplication.class, args);
    }
}
