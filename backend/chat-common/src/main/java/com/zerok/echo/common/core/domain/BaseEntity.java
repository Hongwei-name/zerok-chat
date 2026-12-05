package com.zerok.echo.common.core.domain;

import java.time.LocalDateTime;
import lombok.Data;

/** 模块实体继承的共享持久化字段。 */
@Data
public abstract class BaseEntity {
    private Long id;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
