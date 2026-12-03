package com.zerok.echo.gateway.protocol;

/** Transport-neutral representation of a decoded gateway frame. */
public record ProtocolFrame(String type, String payload) {
}
