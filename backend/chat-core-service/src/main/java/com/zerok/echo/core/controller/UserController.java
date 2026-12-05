package com.zerok.echo.core.controller;


import com.zerok.echo.core.domain.vo.UserInfoVO;
import com.zerok.echo.core.service.user.UserService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    @Resource
    private UserService userService;
    @GetMapping("/{userId}")
    public UserInfoVO getUserInfo(@PathVariable("userId") Long userId) {
        return userService.getUserInfo(userId);
    }
}
