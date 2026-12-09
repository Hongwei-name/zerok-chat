package com.zerok.echo.auth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class AuthCorsConfig implements WebMvcConfigurer {
    private final List<String> allowedOrigins;

    public AuthCorsConfig(@Value("${auth.allowed-origins:http://localhost:5173}") List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/v1/auth/**")
                .allowedOrigins(allowedOrigins.toArray(String[]::new))
                .allowedMethods("POST")
                .allowedHeaders("Authorization", "Content-Type", "X-Trace-Id")
                .allowCredentials(true);
    }
}
