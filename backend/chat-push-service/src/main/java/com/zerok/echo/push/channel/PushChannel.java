package com.zerok.echo.push.channel;

/** 设备推送渠道的服务商适配器契约。 */
public interface PushChannel {
    void send(String deviceToken, String title, String body);
}
