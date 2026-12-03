package com.zerok.echo.push.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.zerok.echo.common.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** Registered device token used to address an offline push. */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("device_push_token")
public class DeviceTokenEntity extends BaseEntity {
    private Long userId;
    private String deviceId;
    private String provider;
    private String token;








}
