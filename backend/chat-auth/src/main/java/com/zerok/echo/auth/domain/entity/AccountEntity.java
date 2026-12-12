package com.zerok.echo.auth.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import com.zerok.echo.common.core.enums.UserStatus;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.IdType;
import lombok.Data;
import lombok.EqualsAndHashCode;


@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_account")
public class AccountEntity extends BaseEntity {
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;
    private String account;
    private String passwordHash;
    private UserStatus status;
}
