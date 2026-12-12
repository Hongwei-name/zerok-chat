package com.zerok.echo.auth.controller;

import com.zerok.echo.api.dto.LoginRequestDTO;
import com.zerok.echo.api.vo.LoginResultVO;
import com.zerok.echo.auth.dto.RegisterRequestDTO;
import com.zerok.echo.auth.service.AuthSession;
import com.zerok.echo.auth.service.AuthenticationService;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.common.core.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String REFRESH_TOKEN_COOKIE_NAME = "refreshToken";

    private final AuthenticationService authenticationService;
    private final boolean refreshCookieSecure;
    private final List<String> allowedOrigins;

    public AuthController(
            AuthenticationService authenticationService,
            @Value("${auth.refresh-cookie.secure:true}") boolean refreshCookieSecure,
            @Value("${auth.allowed-origins:http://localhost:5173}") List<String> allowedOrigins) {
        this.authenticationService = authenticationService;
        this.refreshCookieSecure = refreshCookieSecure;
        this.allowedOrigins = allowedOrigins;
    }

    @PostMapping("/login")
    public ResponseEntity<Result<LoginResultVO>> login(
            @RequestBody LoginRequestDTO request,
            HttpServletRequest servletRequest) {
        verifyOrigin(servletRequest);
        AuthSession session = authenticationService.login(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken(),
                        session.refreshExpiresInSeconds()).toString())
                .body(Result.success(session.loginResult()));
    }

    @PostMapping("/register")
    public ResponseEntity<Result<Void>> register(
            @RequestBody RegisterRequestDTO request,
            HttpServletRequest servletRequest) {
        verifyOrigin(servletRequest);
        authenticationService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.ok());
    }

    @PostMapping("/refresh")
    public ResponseEntity<Result<LoginResultVO>> refresh(
            @CookieValue(name = REFRESH_TOKEN_COOKIE_NAME, required = false) String refreshToken,
            HttpServletRequest servletRequest) {
        verifyOrigin(servletRequest);
        AuthSession session = authenticationService.refresh(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken(),
                        session.refreshExpiresInSeconds()).toString())
                .body(Result.success(session.loginResult()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Result<Void>> logout(
            @CookieValue(name = REFRESH_TOKEN_COOKIE_NAME, required = false) String refreshToken,
            HttpServletRequest servletRequest) {
        verifyOrigin(servletRequest);
        authenticationService.logout(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", 0).toString())
                .body(Result.ok());
    }

    private ResponseCookie refreshCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .build();
    }

    private void verifyOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin == null) {
            return;
        }
        if (allowedOrigins.contains(origin)) {
            return;
        }
        throw new BizException(ErrorCode.FORBIDDEN);
    }
}
