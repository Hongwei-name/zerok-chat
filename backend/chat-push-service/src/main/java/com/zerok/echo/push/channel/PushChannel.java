package com.zerok.echo.push.channel;

/** Provider adapter contract for a device push channel. */
public interface PushChannel {
    void send(String deviceToken, String title, String body);
}
