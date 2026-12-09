package com.zerok.echo.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.exception.BizException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtAccessTokenCodecTest {
    private static final String SECRET = "a-test-signing-secret-with-at-least-32-bytes";
    private static final Instant NOW = Instant.parse("2026-12-09T13:00:00Z");

    @Test
    void verifiesIssuedTokenClaims() {
        JwtAccessTokenCodec codec = codec(Clock.fixed(NOW, ZoneOffset.UTC));

        TokenClaims claims = codec.verify(codec.issue(42L, "device-1", "session-1", 900));

        assertEquals(42L, claims.userId());
        assertEquals("device-1", claims.deviceId());
        assertEquals("session-1", claims.sessionId());
        assertEquals(NOW.getEpochSecond(), claims.issuedAtEpochSeconds());
        assertEquals(NOW.plusSeconds(900).getEpochSecond(), claims.expiresAtEpochSeconds());
    }

    @Test
    void rejectsExpiredToken() {
        JwtAccessTokenCodec issuer = codec(Clock.fixed(NOW, ZoneOffset.UTC));
        String token = issuer.issue(42L, "device-1", "session-1", 900);
        JwtAccessTokenCodec verifier = codec(Clock.fixed(NOW.plusSeconds(900), ZoneOffset.UTC));

        assertThrows(BizException.class, () -> verifier.verify(token));
    }

    @Test
    void rejectsTamperedToken() {
        JwtAccessTokenCodec codec = codec(Clock.fixed(NOW, ZoneOffset.UTC));
        String token = codec.issue(42L, "device-1", "session-1", 900);
        int signatureStart = token.lastIndexOf('.') + 1;
        char replacement = token.charAt(signatureStart) == 'A' ? 'B' : 'A';
        String tamperedToken = token.substring(0, signatureStart)
                + replacement
                + token.substring(signatureStart + 1);

        assertThrows(BizException.class, () -> codec.verify(tamperedToken));
    }

    @Test
    void rejectsShortSigningSecret() {
        assertThrows(IllegalArgumentException.class,
                () -> new JwtAccessTokenCodec(new ObjectMapper(), "too-short", Clock.systemUTC()));
    }

    private static JwtAccessTokenCodec codec(Clock clock) {
        return new JwtAccessTokenCodec(new ObjectMapper(), SECRET, clock);
    }
}
