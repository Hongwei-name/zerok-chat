package com.zerok.echo.core.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RelationStatusEnum {
    PENDING(0, "申请中"),
    ESTABLISHED(1, "已建立"),
    REJECTED(2,"已拒绝"),
    CANCELLED(3,"已过期");

    private final Integer code;
    private final String desc;

    // getByCode 方法
    public static RelationStatusEnum getByCode(Integer code) {
        for (RelationStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }
}