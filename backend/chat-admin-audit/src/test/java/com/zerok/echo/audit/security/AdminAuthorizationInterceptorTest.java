package com.zerok.echo.audit.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.enums.UserStatus;
import com.zerok.echo.common.security.DeviceSessionKeys;
import com.zerok.echo.common.security.JwtAccessTokenCodec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminAuthorizationInterceptorTest {
    private static final Long USER_ID = 42L;
    private static final String SECRET = "a-test-signing-secret-with-at-least-32-bytes";
    private static final String DEVICE_ID = "device-1";
    private static final String SESSION_ID = "session-1";

    private final JwtAccessTokenCodec tokenCodec =
            new JwtAccessTokenCodec(new ObjectMapper(), SECRET);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    private final ValueOperations<String, String> redisValues = mock(ValueOperations.class);
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private AdminAuthorizationInterceptor interceptor;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(redisValues);
        when(redisValues.get(DeviceSessionKeys.redisKey(USER_ID, DEVICE_ID))).thenReturn(SESSION_ID);
        interceptor = new AdminAuthorizationInterceptor(
                tokenCodec,
                objectMapper,
                redisTemplate,
                jdbcTemplate);
    }

    @Test
    void allowsActiveAdministrator() throws Exception {
        when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq(USER_ID), eq(UserStatus.ACTIVE.getValue()))).thenReturn("ADMIN");
        MockHttpServletRequest request = request();
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertTrue(allowed);
        assertEquals(USER_ID, request.getAttribute(AdminAuthorizationInterceptor.ADMIN_USER_ID_ATTRIBUTE));
    }

    @Test
    void rejectsActiveRegularUser() throws Exception {
        when(jdbcTemplate.queryForObject(anyString(), eq(String.class), eq(USER_ID), eq(UserStatus.ACTIVE.getValue()))).thenReturn("USER");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request(), response, new Object());

        assertFalse(allowed);
        assertEquals(403, response.getStatus());
    }

    @Test
    void rejectsRevokedSessionBeforeRoleLookup() throws Exception {
        when(redisValues.get(DeviceSessionKeys.redisKey(USER_ID, DEVICE_ID))).thenReturn("revoked-session");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request(), response, new Object());

        assertFalse(allowed);
        assertEquals(401, response.getStatus());
        verify(jdbcTemplate, never()).queryForObject(anyString(), eq(String.class), eq(USER_ID), eq(UserStatus.ACTIVE.getValue()));
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + tokenCodec.issue(USER_ID, DEVICE_ID, SESSION_ID, 900));
        return request;
    }
}
