package com.zerok.echo.core.domain.vo;


import lombok.Data;

@Data
public class UserInfoVO {


    private Long userId;
    private String username;
    private String nickname;
    private String avatarUrl;
}
