package com.zerok.echo.gateway.protocol;


public interface ProtocolCodec {
    ProtocolFrame decode(byte[] payload);

    byte[] encode(ProtocolFrame frame);
}
