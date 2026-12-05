package com.zerok.echo.common.core.result;

import java.util.List;

/** 列表端点返回的分页数据和分页元数据。 */
public record PageResult<T>(List<T> records, long total, long page, long size) {
    public PageResult {
        records = List.copyOf(records);
    }
}
