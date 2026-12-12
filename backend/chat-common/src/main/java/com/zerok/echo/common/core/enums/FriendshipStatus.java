package com.zerok.echo.common.core.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import lombok.Getter;

@Getter
public enum FriendshipStatus {
    PENDING("PENDING"),//申请中
    ACCEPTED("ACCEPTED"),//已接受
    REJECTED("REJECTED"),//已拒绝
    DELETED("DELETED");//已删除

    @EnumValue
    private final String value;

    FriendshipStatus(String value) {
        this.value = value;
    }
}
