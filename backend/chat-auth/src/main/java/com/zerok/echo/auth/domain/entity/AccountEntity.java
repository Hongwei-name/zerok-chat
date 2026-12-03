package com.zerok.echo.auth.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;

/** Persisted account credentials and account state owned by chat-auth. */
@TableName("user_account")
public class AccountEntity extends BaseEntity {
    private Long userId;
    private String account;
    private String passwordHash;
    private String status;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
