package com.zerok.echo.common.core.domain;

import java.time.LocalDateTime;
import lombok.Data;


@Data
public abstract class BaseEntity {

    private LocalDateTime createdAt;


    private LocalDateTime updatedAt;
}
