package com.zerok.echo.audit;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 管理、内容审核和审计服务入口。 */
@SpringBootApplication(scanBasePackages = "com.zerok.echo")
@MapperScan("com.zerok.echo.audit.mapper")
public class ChatAdminAuditApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChatAdminAuditApplication.class, args);
    }
}
