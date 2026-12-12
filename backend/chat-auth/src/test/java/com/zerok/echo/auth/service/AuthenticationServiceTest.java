package com.zerok.echo.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.zerok.echo.api.dto.LoginRequestDTO;
import com.zerok.echo.auth.dto.RegisterRequestDTO;
import com.zerok.echo.auth.domain.entity.AccountEntity;
import com.zerok.echo.auth.domain.entity.AccountEntity;
import com.zerok.echo.auth.domain.entity.UserDeviceEntity;
import com.zerok.echo.auth.domain.entity.UserProfileEntity;
import com.zerok.echo.auth.mapper.AccountMapper;
import com.zerok.echo.auth.mapper.UserDeviceMapper;
import com.zerok.echo.auth.mapper.UserProfileMapper;
import com.zerok.echo.auth.security.TokenService;
import com.zerok.echo.common.core.enums.UserStatus;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.security.DeviceSessionKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthenticationServiceTest {
    private final AccountMapper accountMapper = mock(AccountMapper.class);
    private final UserProfileMapper userProfileMapper = mock(UserProfileMapper.class);
    private final UserDeviceMapper userDeviceMapper = mock(UserDeviceMapper.class);
    private final TokenService tokenService = mock(TokenService.class);
    private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
    private final ValueOperations<String, String> redisValues = mock(ValueOperations.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final AccountEntity account = new AccountEntity();
    private final UserProfileEntity profile = new UserProfileEntity();
    private AuthenticationService service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(redisValues);
        account.setUserId(7L);
        account.setAccount("alice");
        account.setPasswordHash(passwordEncoder.encode("correct-password"));
        account.setStatus(UserStatus.ACTIVE);
        profile.setUserId(7L);
        profile.setUsername("alice");
        profile.setNickname("Alice");
        profile.setStatus(UserStatus.ACTIVE);
        when(accountMapper.selectOne(any(QueryWrapper.class))).thenReturn(account);
        when(userProfileMapper.selectById(7L)).thenReturn(profile);
        when(tokenService.issueToken(eq(7L), eq("device-1"), anyString())).thenReturn("access-token");
        service = new AuthenticationService(
                accountMapper,
                userProfileMapper,
                userDeviceMapper,
                passwordEncoder,
                tokenService,
                redisTemplate,
                900,
                3600);
    }

    @Test
    void loginIssuesAccessTokenAndStoresOnlyRefreshTokenHash() {
        when(userDeviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        when(userDeviceMapper.insert(any(UserDeviceEntity.class))).thenReturn(1);

        AuthSession session = service.login(loginRequest("correct-password"));

        assertEquals("access-token", session.loginResult().accessToken());
        assertEquals(900, session.loginResult().expiresInSeconds());
        assertEquals("7", session.loginResult().user().userId());
        assertNotNull(session.refreshToken());

        var deviceCaptor = org.mockito.ArgumentCaptor.forClass(UserDeviceEntity.class);
        verify(userDeviceMapper).insert(deviceCaptor.capture());
        UserDeviceEntity storedDevice = deviceCaptor.getValue();
        assertEquals(32, storedDevice.getRefreshTokenHash().length);
        assertNotEquals(session.refreshToken(),
                new String(storedDevice.getRefreshTokenHash(), java.nio.charset.StandardCharsets.UTF_8));

        String sessionId = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(storedDevice.getRefreshTokenHash());
        verify(redisValues).set(
                DeviceSessionKeys.redisKey(7L, "device-1"),
                sessionId,
                3600,
                java.util.concurrent.TimeUnit.SECONDS);
    }

    @Test
    void loginRejectsIncorrectCredentialsWithoutCreatingSession() {
        when(userDeviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

        assertThrows(BizException.class, () -> service.login(loginRequest("wrong-password")));

        verify(userDeviceMapper, never()).insert(any(UserDeviceEntity.class));
        verify(tokenService, never()).issueToken(any(), any(), any());
    }

    @Test
    void registerCreatesProfileAndBcryptAccount() {
        when(accountMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        when(userProfileMapper.selectCount(any(QueryWrapper.class))).thenReturn(0L);
        when(userProfileMapper.insert(any(UserProfileEntity.class))).thenAnswer(invocation -> {
            UserProfileEntity createdProfile = invocation.getArgument(0);
            createdProfile.setUserId(19L);
            return 1;
        });
        when(accountMapper.insert(any(AccountEntity.class))).thenReturn(1);

        service.register(new RegisterRequestDTO("new-user", "correct-password"));

        var profileCaptor = org.mockito.ArgumentCaptor.forClass(UserProfileEntity.class);
        verify(userProfileMapper).insert(profileCaptor.capture());
        assertEquals("new-user", profileCaptor.getValue().getUsername());
        assertEquals("new-user", profileCaptor.getValue().getNickname());

        var accountCaptor = org.mockito.ArgumentCaptor.forClass(AccountEntity.class);
        verify(accountMapper).insert(accountCaptor.capture());
        assertEquals(19L, accountCaptor.getValue().getUserId());
        assertEquals("new-user", accountCaptor.getValue().getAccount());
        assertEquals(UserStatus.ACTIVE, accountCaptor.getValue().getStatus());
        assertNotEquals("correct-password", accountCaptor.getValue().getPasswordHash());
        assertEquals(true, passwordEncoder.matches("correct-password", accountCaptor.getValue().getPasswordHash()));
    }

    @Test
    void registerRejectsDuplicateAccount() {
        when(accountMapper.selectOne(any(QueryWrapper.class))).thenReturn(account);

        assertThrows(BizException.class,
                () -> service.register(new RegisterRequestDTO("alice", "correct-password")));

        verify(userProfileMapper, never()).insert(any(UserProfileEntity.class));
        verify(accountMapper, never()).insert(any(AccountEntity.class));
    }

    @Test
    void registerRejectsShortPassword() {
        assertThrows(BizException.class,
                () -> service.register(new RegisterRequestDTO("new-user", "short")));

        verify(accountMapper, never()).selectOne(any(QueryWrapper.class));
    }

    @Test
    void loginDoesNotReturnTokensWhenDevicePersistenceFails() {
        when(userDeviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        when(userDeviceMapper.insert(any(UserDeviceEntity.class))).thenReturn(0);

        assertThrows(BizException.class, () -> service.login(loginRequest("correct-password")));

        verify(tokenService, never()).issueToken(any(), any(), any());
        verify(redisValues, never()).set(anyString(), anyString(), eq(3600L),
                eq(java.util.concurrent.TimeUnit.SECONDS));
    }

    @Test
    void refreshRotatesRefreshTokenAndInvalidatesPreviousAccessSessionId() {
        when(userDeviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        when(userDeviceMapper.insert(any(UserDeviceEntity.class))).thenReturn(1);
        AuthSession initial = service.login(loginRequest("correct-password"));
        UserDeviceEntity storedDevice = new UserDeviceEntity();
        storedDevice.setUserId(7L);
        storedDevice.setDeviceId("device-1");
        storedDevice.setPlatform("WEB");
        storedDevice.setRefreshTokenHash(hash(initial.refreshToken()));
        when(userDeviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(storedDevice);
        when(accountMapper.selectById(7L)).thenReturn(account);
        when(userDeviceMapper.update(any(), any())).thenReturn(1);

        AuthSession refreshed = service.refresh(initial.refreshToken());

        assertNotEquals(initial.refreshToken(), refreshed.refreshToken());
        verify(userDeviceMapper).update(any(), any());
        verify(redisValues, org.mockito.Mockito.times(2)).set(
                eq(DeviceSessionKeys.redisKey(7L, "device-1")), anyString(), eq(3600L),
                eq(java.util.concurrent.TimeUnit.SECONDS));
    }

    @Test
    void logoutRevokesDeviceSessionImmediately() {
        UserDeviceEntity storedDevice = new UserDeviceEntity();
        storedDevice.setUserId(7L);
        storedDevice.setDeviceId("device-1");
        when(userDeviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(storedDevice);
        when(userDeviceMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);

        service.logout("refresh-token");

        verify(redisTemplate).delete(DeviceSessionKeys.redisKey(7L, "device-1"));
    }

    private static LoginRequestDTO loginRequest(String password) {
        return new LoginRequestDTO("alice", password, "device-1", "WEB", "1.0");
    }

    private static byte[] hash(String value) {
        try {
            return java.security.MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
