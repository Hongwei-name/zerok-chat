package com.zerok.echo.common.utils;

import java.util.UUID;


public final class IdUtils {
    private IdUtils() {
    }

    public static String newRequestId() {
        return UUID.randomUUID().toString();
    }
}
