package com.zerok.echo.common.core.result;

import java.util.List;

/** Page data and pagination metadata returned by list endpoints. */
public record PageResult<T>(List<T> records, long total, long page, long size) {
    public PageResult {
        records = List.copyOf(records);
    }
}
