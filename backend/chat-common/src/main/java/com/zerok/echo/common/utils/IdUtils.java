package com.zerok.echo.common.utils;

import java.util.UUID;

/** 不需要数据库状态的标识符工具。 */
public final class IdUtils {
    private IdUtils() {
    }

    public static String newRequestId() {
        return UUID.randomUUID().toString();
    }
}
