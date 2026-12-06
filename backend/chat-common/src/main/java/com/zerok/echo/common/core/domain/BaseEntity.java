package com.zerok.echo.common.core.domain;

import java.time.LocalDateTime;
import lombok.Data;

/** 模块实体共享的持久化字段；时间戳由数据库默认值维护。 */
@Data
public abstract class BaseEntity {
    /** 创建时间，由数据库 DEFAULT CURRENT_TIMESTAMP 填充。 */
    private LocalDateTime createdAt;

    /** 更新时间，由数据库 ON UPDATE CURRENT_TIMESTAMP 维护。 */
    private LocalDateTime updatedAt;
}
