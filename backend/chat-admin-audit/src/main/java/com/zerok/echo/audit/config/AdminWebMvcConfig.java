package com.zerok.echo.audit.config;

import com.zerok.echo.audit.security.AdminAuthorizationInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
public class AdminWebMvcConfig implements WebMvcConfigurer {
    private final AdminAuthorizationInterceptor adminAuthorizationInterceptor;

    public AdminWebMvcConfig(AdminAuthorizationInterceptor adminAuthorizationInterceptor) {
        this.adminAuthorizationInterceptor = adminAuthorizationInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAuthorizationInterceptor).addPathPatterns("/api/v1/admin/**");
    }
}
