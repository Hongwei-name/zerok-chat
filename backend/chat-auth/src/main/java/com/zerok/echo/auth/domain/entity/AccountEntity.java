package com.zerok.echo.auth.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 由 chat-auth 模块管理的持久化账户凭据和账户状态。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_account")
public class AccountEntity extends BaseEntity {
    private Long userId;
    private String account;
    private String passwordHash;
    private String status;








}
