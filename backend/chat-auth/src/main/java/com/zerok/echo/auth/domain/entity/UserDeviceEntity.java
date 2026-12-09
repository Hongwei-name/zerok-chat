package com.zerok.echo.auth.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user_devices")
public class UserDeviceEntity extends BaseEntity {
    private Long userId;
    private String deviceId;
    private String platform;
    private String clientVersion;
    private byte[] refreshTokenHash;
    private LocalDateTime refreshTokenExpiresAt;
    private LocalDateTime lastActiveAt;
    private LocalDateTime revokedAt;
}
