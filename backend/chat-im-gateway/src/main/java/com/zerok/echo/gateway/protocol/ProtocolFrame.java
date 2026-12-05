package com.zerok.echo.gateway.protocol;

/** 解码后网关帧的传输无关表示。 */
public record ProtocolFrame(String type, String payload) {
}
