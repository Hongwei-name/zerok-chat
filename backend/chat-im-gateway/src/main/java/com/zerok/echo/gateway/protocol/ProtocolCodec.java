package com.zerok.echo.gateway.protocol;

/** 用于线格式编码和解码的契约。 */
public interface ProtocolCodec {
    ProtocolFrame decode(byte[] payload);

    byte[] encode(ProtocolFrame frame);
}
