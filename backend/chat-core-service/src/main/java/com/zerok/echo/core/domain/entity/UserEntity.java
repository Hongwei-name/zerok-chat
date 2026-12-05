package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 核心服务中聊天用户的资料字段。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_profile")
public class UserEntity extends BaseEntity {
    private String displayName;
    private String avatarUrl;
}
