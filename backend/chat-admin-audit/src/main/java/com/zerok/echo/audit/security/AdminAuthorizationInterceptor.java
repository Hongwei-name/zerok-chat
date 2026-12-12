package com.zerok.echo.audit.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.enums.UserStatus;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.common.core.result.Result;
import com.zerok.echo.common.security.DeviceSessionKeys;
import com.zerok.echo.common.security.JwtAccessTokenCodec;
import com.zerok.echo.common.security.TokenClaims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;


@Component
public class AdminAuthorizationInterceptor implements HandlerInterceptor {
    public static final String ADMIN_USER_ID_ATTRIBUTE = "adminUserId";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ADMIN_ROLE = "ADMIN";
    private static final String ACCOUNT_ROLE_QUERY =
            "SELECT account_role FROM users WHERE user_id = ? AND status = ?";

    private final JwtAccessTokenCodec tokenCodec;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;
    private final JdbcTemplate jdbcTemplate;

    public AdminAuthorizationInterceptor(
            JwtAccessTokenCodec tokenCodec,
            ObjectMapper objectMapper,
            StringRedisTemplate redisTemplate,
            JdbcTemplate jdbcTemplate) {
        this.tokenCodec = tokenCodec;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean preHandle(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authorization = request.getHeader("Authorization");
        if (hasBearerToken(authorization)) {
            return authenticate(request, response, authorization.substring(BEARER_PREFIX.length()).trim());
        }

        writeFailure(response, ErrorCode.UNAUTHORIZED);
        return false;
    }

    private boolean authenticate(HttpServletRequest request, HttpServletResponse response, String token)
            throws IOException {
        TokenClaims claims;
        try {
            claims = tokenCodec.verify(token);
        } catch (BizException exception) {
            writeFailure(response, ErrorCode.UNAUTHORIZED);
            return false;
        }

        String activeSessionId = redisTemplate.opsForValue().get(
                DeviceSessionKeys.redisKey(claims.userId(), claims.deviceId()));
        if (claims.sessionId().equals(activeSessionId)) {
            return authorizeRole(request, response, claims.userId());
        }

        writeFailure(response, ErrorCode.UNAUTHORIZED);
        return false;
    }

    private boolean authorizeRole(
            HttpServletRequest request,
            HttpServletResponse response,
            Long userId) throws IOException {
        String accountRole;
        try {
            accountRole = jdbcTemplate.queryForObject(ACCOUNT_ROLE_QUERY, String.class, userId,
                    UserStatus.ACTIVE.getValue());
        } catch (EmptyResultDataAccessException exception) {
            writeFailure(response, ErrorCode.UNAUTHORIZED);
            return false;
        }

        if (ADMIN_ROLE.equals(accountRole)) {
            request.setAttribute(ADMIN_USER_ID_ATTRIBUTE, userId);
            return true;
        }

        writeFailure(response, ErrorCode.FORBIDDEN);
        return false;
    }

    private boolean hasBearerToken(String authorization) {
        if (authorization == null) {
            return false;
        }
        if (authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            return authorization.substring(BEARER_PREFIX.length()).trim().length() > 0;
        }
        return false;
    }

    private void writeFailure(HttpServletResponse response, ErrorCode errorCode) throws IOException {
        response.setStatus(errorCode.getHttpStatus().value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), Result.failure(errorCode));
    }
}
