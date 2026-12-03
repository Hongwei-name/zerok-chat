package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Core-service profile fields for a chat user. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_profile")
public class UserEntity extends BaseEntity {
    private String displayName;
    private String avatarUrl;
}
