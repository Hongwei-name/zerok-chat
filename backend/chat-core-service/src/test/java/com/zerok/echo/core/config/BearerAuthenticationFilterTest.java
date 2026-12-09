package com.zerok.echo.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.security.DeviceSessionKeys;
import com.zerok.echo.common.security.JwtAccessTokenCodec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.FilterChain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BearerAuthenticationFilterTest {
    private static final String SECRET = "a-test-signing-secret-with-at-least-32-bytes";

    private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    private final ValueOperations<String, String> redisValues = mock(ValueOperations.class);
    private final JwtAccessTokenCodec tokenCodec = new JwtAccessTokenCodec(new ObjectMapper(), SECRET);
    private BearerAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(redisValues);
        filter = new BearerAuthenticationFilter(tokenCodec, new ObjectMapper(), redisTemplate);
    }

    @Test
    void rejectsApiRequestWithoutBearerToken() throws Exception {
        MockHttpServletRequest request = apiRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) -> {
            throw new AssertionError("Unauthenticated request reached the API");
        };

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        assertNull(request.getAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE));
    }

    @Test
    void allowsCorsPreflightWithoutBearerToken() throws Exception {
        MockHttpServletRequest request = apiRequest();
        request.setMethod("OPTIONS");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) ->
                servletRequest.setAttribute("chainInvoked", true);

        filter.doFilter(request, response, chain);

        assertTrue((Boolean) request.getAttribute("chainInvoked"));
        assertEquals(200, response.getStatus());
    }

    @Test
    void acceptsValidTokenOnlyForTheActiveDeviceSession() throws Exception {
        String token = tokenCodec.issue(42L, "device-1", "session-1", 900);
        when(redisValues.get(DeviceSessionKeys.redisKey(42L, "device-1"))).thenReturn("session-1");
        MockHttpServletRequest request = apiRequest();
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) ->
                servletRequest.setAttribute("chainInvoked", true);

        filter.doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertEquals(42L, request.getAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE));
        assertTrue((Boolean) request.getAttribute("chainInvoked"));
    }

    @Test
    void rejectsTokenWhoseDeviceSessionWasRevoked() throws Exception {
        String token = tokenCodec.issue(42L, "device-1", "session-1", 900);
        when(redisValues.get(anyString())).thenReturn(null);
        MockHttpServletRequest request = apiRequest();
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (servletRequest, servletResponse) -> {
            throw new AssertionError("Revoked session reached the API");
        };

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
    }

    private static MockHttpServletRequest apiRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/users/42");
        return request;
    }
}
