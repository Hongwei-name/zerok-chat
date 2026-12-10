package com.zerok.echo.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.common.core.result.Result;
import com.zerok.echo.common.security.DeviceSessionKeys;
import com.zerok.echo.common.security.JwtAccessTokenCodec;
import com.zerok.echo.common.security.TokenClaims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BearerAuthenticationFilter extends OncePerRequestFilter {
    public static final String AUTHENTICATED_USER_ID_ATTRIBUTE = "authenticatedUserId";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtAccessTokenCodec tokenCodec;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    public BearerAuthenticationFilter(
            JwtAccessTokenCodec tokenCodec,
            ObjectMapper objectMapper,
            StringRedisTemplate redisTemplate) {
        this.tokenCodec = tokenCodec;
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || !request.getRequestURI().startsWith("/api/v1/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null
                || authorization.length() <= BEARER_PREFIX.length()
                || !authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            writeUnauthorized(response);
            return;
        }

        try {
            TokenClaims claims = tokenCodec.verify(authorization.substring(BEARER_PREFIX.length()).trim());
            String activeSessionId = redisTemplate.opsForValue().get(
                    DeviceSessionKeys.redisKey(claims.userId(), claims.deviceId()));
            if (claims.sessionId().equals(activeSessionId)) {
                request.setAttribute(AUTHENTICATED_USER_ID_ATTRIBUTE, claims.userId());
            } else {
                writeUnauthorized(response);
                return;
            }
        } catch (BizException exception) {
            writeUnauthorized(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(ErrorCode.UNAUTHORIZED.getHttpStatus().value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), Result.failure(ErrorCode.UNAUTHORIZED));
    }
}
