package com.zerok.echo.audit.controller;

import com.zerok.echo.audit.security.AdminAuthorizationInterceptor;
import com.zerok.echo.common.core.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;


@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    @GetMapping("/me")
    public Result<Map<String, Long>> getCurrentAdmin(
            @RequestAttribute(AdminAuthorizationInterceptor.ADMIN_USER_ID_ATTRIBUTE) Long userId) {
        return Result.success(Map.of("userId", userId));
    }
}
