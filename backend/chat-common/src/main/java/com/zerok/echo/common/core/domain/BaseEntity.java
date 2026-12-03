package com.zerok.echo.common.core.domain;

import java.time.LocalDateTime;
import lombok.Data;

/** Shared persistence fields inherited by module-owned entities. */
@Data
public abstract class BaseEntity {
    private Long id;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
