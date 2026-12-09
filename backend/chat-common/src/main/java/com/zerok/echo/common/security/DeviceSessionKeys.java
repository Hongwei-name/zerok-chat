package com.zerok.echo.common.security;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class DeviceSessionKeys {
    private DeviceSessionKeys() {
    }

    public static String redisKey(Long userId, String deviceId) {
        String encodedDeviceId = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(deviceId.getBytes(StandardCharsets.UTF_8));
        return "auth:device-session:" + userId + ":" + encodedDeviceId;
    }
}
