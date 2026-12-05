package com.zerok.echo.push;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 设备注册和推送服务入口。 */
@SpringBootApplication(scanBasePackages = "com.zerok.echo")
@MapperScan("com.zerok.echo.push.mapper")
public class ChatPushApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatPushApplication.class, args);
    }
}
