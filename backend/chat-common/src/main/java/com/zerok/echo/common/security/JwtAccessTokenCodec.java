package com.zerok.echo.common.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "auth.access-token.secret")
public class JwtAccessTokenCodec {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final int MIN_SECRET_KEY_LENGTH = 32;
    private static final int MAX_TOKEN_LENGTH = 4096;
    private static final String JWT_HEADER = encode(
            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private static final TypeReference<Map<String, Object>> CLAIMS_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;
    private final SecretKeySpec signingKey;
    private final Clock clock;

    @Autowired
    public JwtAccessTokenCodec(
            ObjectMapper objectMapper,
            @Value("${auth.access-token.secret}") String secret) {
        this(objectMapper, secret, Clock.systemUTC());
    }

    JwtAccessTokenCodec(ObjectMapper objectMapper, String secret, Clock clock) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < MIN_SECRET_KEY_LENGTH) {
            throw new IllegalArgumentException("AUTH_ACCESS_TOKEN_SECRET must contain at least 32 bytes");
        }
        this.objectMapper = objectMapper;
        this.signingKey = new SecretKeySpec(key, HMAC_ALGORITHM);
        this.clock = clock;
    }

    public String issue(Long userId, String deviceId, String sessionId, long lifetimeSeconds) {
        if (userId == null || userId <= 0 || deviceId == null || deviceId.isBlank()
                || sessionId == null || sessionId.isBlank() || lifetimeSeconds <= 0) {
            throw new IllegalArgumentException(
                    "A positive user ID, device ID, session ID, and token lifetime are required");
        }

        long issuedAt = clock.instant().getEpochSecond();
        long expiresAt = Math.addExact(issuedAt, lifetimeSeconds);
        try {
            String payload = encode(objectMapper.writeValueAsBytes(Map.of(
                    "sub", userId.toString(),
                    "deviceId", deviceId,
                    "sid", sessionId,
                    "iat", issuedAt,
                    "exp", expiresAt)));
            String signingInput = JWT_HEADER + "." + payload;
            return signingInput + "." + encode(sign(signingInput));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not encode access token claims", exception);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not sign access token", exception);
        }
    }

    public TokenClaims verify(String token) {
        if (token == null || token.length() > MAX_TOKEN_LENGTH) {
            throw unauthorized();
        }
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                throw unauthorized();
            }
            validateSupportedHeader(parts[0]);

            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSignature = sign(signingInput);
            byte[] suppliedSignature = Base64.getUrlDecoder().decode(parts[2]);
            validateSignature(expectedSignature, suppliedSignature);

            Map<String, Object> claims = objectMapper.readValue(
                    Base64.getUrlDecoder().decode(parts[1]), CLAIMS_TYPE);
            if (claims == null) {
                throw unauthorized();
            }
            long userId = Long.parseLong(String.valueOf(claims.get("sub")));
            String deviceId = stringClaim(claims, "deviceId");
            String sessionId = stringClaim(claims, "sid");
            long issuedAt = numberClaim(claims, "iat");
            long expiresAt = numberClaim(claims, "exp");
            long now = clock.instant().getEpochSecond();

            if (userId <= 0 || deviceId.isBlank() || sessionId.isBlank()
                    || issuedAt > now || expiresAt <= now || expiresAt <= issuedAt) {
                throw unauthorized();
            }
            return new TokenClaims(userId, deviceId, sessionId, issuedAt, expiresAt);
        } catch (BizException exception) {
            throw exception;
        } catch (IOException | IllegalArgumentException | GeneralSecurityException exception) {
            throw unauthorized();
        }
    }

    private boolean isSupportedHeader(String encodedHeader) throws IOException {
        Map<String, Object> header = objectMapper.readValue(
                Base64.getUrlDecoder().decode(encodedHeader), CLAIMS_TYPE);
        return header != null && "HS256".equals(header.get("alg")) && "JWT".equals(header.get("typ"));
    }

    private void validateSupportedHeader(String encodedHeader) throws IOException {
        if (isSupportedHeader(encodedHeader)) {
            return;
        }
        throw unauthorized();
    }

    private static void validateSignature(byte[] expectedSignature, byte[] suppliedSignature) {
        if (MessageDigest.isEqual(expectedSignature, suppliedSignature)) {
            return;
        }
        throw unauthorized();
    }

    private static String stringClaim(Map<String, Object> claims, String name) {
        Object value = claims.get(name);
        if (value instanceof String stringValue) {
            return stringValue;
        }
        throw unauthorized();
    }

    private static long numberClaim(Map<String, Object> claims, String name) {
        Object value = claims.get(name);
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw unauthorized();
    }

    private byte[] sign(String value) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(signingKey);
        return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String encode(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private static BizException unauthorized() {
        return new BizException(ErrorCode.UNAUTHORIZED);
    }
}
