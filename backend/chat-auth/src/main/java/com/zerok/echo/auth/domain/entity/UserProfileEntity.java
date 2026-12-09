package com.zerok.echo.auth.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("users")
public class UserProfileEntity {
    @TableId("user_id")
    private Long userId;
    private String username;
    private String nickname;
    private String avatarUrl;
    private String status;
}
