package com.zerok.echo.auth.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.zerok.echo.common.core.enums.UserStatus;
import lombok.Data;

@Data
@TableName("users")
public class UserProfileEntity {
    @TableId(value = "user_id", type = IdType.ASSIGN_ID)
    private Long userId;
    private String username;
    private String nickname;
    private String avatarUrl;
    private UserStatus status;
}
