package com.zerok.echo.common.core.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.Getter;

@Getter
public enum UserStatus {
    ACTIVE("ACTIVE"),//正常
    BANNED("BANNED");//封禁

    @EnumValue
    private final String value;

    UserStatus(String value) {
        this.value = value;
    }
}
