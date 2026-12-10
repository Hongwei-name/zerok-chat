package com.zerok.echo.push.channel;


public interface PushChannel {
    void send(String deviceToken, String title, String body);
}
