package com.zerok.echo.core.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RelationTypeEnum {
    FRIEND(1, "好友"),
    BLOCKED(2, "拉黑"),
    FOLLOWING(3, "关注");

    private final Integer code;
    private final String desc;

    // 根据 code 获取枚举的静态方法
    public static RelationTypeEnum getByCode(Integer code) {
        for (RelationTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}