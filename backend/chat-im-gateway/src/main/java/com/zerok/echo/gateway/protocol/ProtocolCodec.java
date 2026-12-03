package com.zerok.echo.gateway.protocol;

/** Contract for wire-format encoding and decoding. */
public interface ProtocolCodec {
    ProtocolFrame decode(byte[] payload);

    byte[] encode(ProtocolFrame frame);
}
