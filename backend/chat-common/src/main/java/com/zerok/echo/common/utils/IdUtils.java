package com.zerok.echo.common.utils;

import java.util.UUID;

/** Utilities for identifiers that do not require database state. */
public final class IdUtils {
    private IdUtils() {
    }

    public static String newRequestId() {
        return UUID.randomUUID().toString();
    }
}
