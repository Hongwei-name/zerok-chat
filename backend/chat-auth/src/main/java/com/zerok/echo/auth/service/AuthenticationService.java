package com.zerok.echo.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.zerok.echo.api.dto.LoginRequestDTO;
import com.zerok.echo.api.vo.LoginResultVO;
import com.zerok.echo.api.vo.LoginUserVO;
import com.zerok.echo.auth.dto.RegisterRequestDTO;
import com.zerok.echo.auth.domain.entity.AccountEntity;
import com.zerok.echo.auth.domain.entity.UserDeviceEntity;
import com.zerok.echo.auth.domain.entity.UserProfileEntity;
import com.zerok.echo.auth.mapper.AccountMapper;
import com.zerok.echo.auth.mapper.UserDeviceMapper;
import com.zerok.echo.auth.mapper.UserProfileMapper;
import com.zerok.echo.auth.security.TokenService;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.common.security.DeviceSessionKeys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Service
public class AuthenticationService {
    private static final String ACTIVE_STATUS = "ACTIVE";

    private final AccountMapper accountMapper;
    private final UserProfileMapper userProfileMapper;
    private final UserDeviceMapper userDeviceMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final StringRedisTemplate redisTemplate;
    private final long accessTokenLifetimeSeconds;
    private final long refreshTokenLifetimeSeconds;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String dummyPasswordHash;

    public AuthenticationService(
            AccountMapper accountMapper,
            UserProfileMapper userProfileMapper,
            UserDeviceMapper userDeviceMapper,
            PasswordEncoder passwordEncoder,
            TokenService tokenService,
            StringRedisTemplate redisTemplate,
            @Value("${auth.access-token.lifetime-seconds:900}") long accessTokenLifetimeSeconds,
            @Value("${auth.refresh-token.lifetime-seconds:2592000}") long refreshTokenLifetimeSeconds) {
        this.accountMapper = accountMapper;
        this.userProfileMapper = userProfileMapper;
        this.userDeviceMapper = userDeviceMapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.redisTemplate = redisTemplate;
        this.accessTokenLifetimeSeconds = accessTokenLifetimeSeconds;
        this.refreshTokenLifetimeSeconds = refreshTokenLifetimeSeconds;
        this.clock = Clock.systemUTC();
        this.dummyPasswordHash = passwordEncoder.encode("constant-time-login-check");
    }

    @Transactional
    public AuthSession login(LoginRequestDTO request) {
        validateLoginRequest(request);
        AccountEntity account = accountMapper.selectOne(
                new QueryWrapper<AccountEntity>().eq("account", request.account()));

        String passwordHash = account == null ? dummyPasswordHash : account.getPasswordHash();
        boolean passwordMatches = passwordEncoder.matches(request.credential(), passwordHash);
        validateCredentials(account, passwordMatches);

        UserProfileEntity profile = userProfileMapper.selectById(account.getUserId());
        validateActiveProfile(profile);

        String refreshToken = createRefreshToken();
        LocalDateTime now = now();
        UserDeviceEntity currentDevice = userDeviceMapper.selectOne(new QueryWrapper<UserDeviceEntity>()
                .eq("user_id", account.getUserId())
                .eq("device_id", request.deviceId())
                .last("FOR UPDATE"));
        if (currentDevice == null) {
            currentDevice = new UserDeviceEntity();
            currentDevice.setUserId(account.getUserId());
            currentDevice.setDeviceId(request.deviceId());
            currentDevice.setCreatedAt(now);
            currentDevice.setRevokedAt(null);
            insertDevice(updateDevice(currentDevice, request, refreshToken, now));
        } else {
            updateDeviceRecord(updateDevice(currentDevice, request, refreshToken, now),
                    account.getUserId(), request.deviceId());
        }

        activateSessionAfterCommit(account.getUserId(), request.deviceId(), sessionId(refreshToken));
        return session(account, profile, request.deviceId(), refreshToken);
    }

    @Transactional
    public void register(RegisterRequestDTO request) {
        validateRegistrationRequest(request);

        AccountEntity existingAccount = accountMapper.selectOne(
                new QueryWrapper<AccountEntity>().eq("account", request.account()));
        Long existingUsernameCount = userProfileMapper.selectCount(
                new QueryWrapper<UserProfileEntity>().eq("username", request.account()));
        if (existingAccount != null || existingUsernameCount > 0) {
            throw new BizException(ErrorCode.CONFLICT);
        }

        UserProfileEntity profile = new UserProfileEntity();
        profile.setUsername(request.account());
        profile.setNickname(request.account());
        profile.setStatus(ACTIVE_STATUS);

        AccountEntity account = new AccountEntity();
        account.setAccount(request.account());
        account.setPasswordHash(passwordEncoder.encode(request.credential()));
        account.setStatus(ACTIVE_STATUS);

        try {
            if (userProfileMapper.insert(profile) != 1) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
            account.setUserId(profile.getUserId());
            if (accountMapper.insert(account) != 1) {
                throw new BizException(ErrorCode.INTERNAL_ERROR);
            }
        } catch (DuplicateKeyException exception) {
            throw new BizException(ErrorCode.CONFLICT);
        }
    }

    @Transactional
    public AuthSession refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw unauthorized();
        }

        byte[] tokenHash = hashRefreshToken(refreshToken);
        LocalDateTime now = now();
        UserDeviceEntity device = userDeviceMapper.selectOne(new QueryWrapper<UserDeviceEntity>()
                .eq("refresh_token_hash", tokenHash)
                .isNull("revoked_at")
                .gt("refresh_token_expires_at", now)
                .last("FOR UPDATE"));
        if (device == null) {
            throw unauthorized();
        }

        AccountEntity account = accountMapper.selectById(device.getUserId());
        UserProfileEntity profile = userProfileMapper.selectById(device.getUserId());
        validateActiveAccount(account);
        validateActiveProfile(profile);

        String rotatedRefreshToken = createRefreshToken();
        int updated = userDeviceMapper.update(updateDevice(device, device.getPlatform(), device.getClientVersion(),
                        rotatedRefreshToken, now),
                new UpdateWrapper<UserDeviceEntity>()
                        .eq("user_id", device.getUserId())
                        .eq("device_id", device.getDeviceId())
                        .eq("refresh_token_hash", tokenHash)
                        .isNull("revoked_at"));
        if (updated != 1) {
            throw unauthorized();
        }

        activateSessionAfterCommit(device.getUserId(), device.getDeviceId(), sessionId(rotatedRefreshToken));
        return session(account, profile, device.getDeviceId(), rotatedRefreshToken);
    }

    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }

        byte[] tokenHash = hashRefreshToken(refreshToken);
        UserDeviceEntity device = userDeviceMapper.selectOne(new QueryWrapper<UserDeviceEntity>()
                .eq("refresh_token_hash", tokenHash)
                .last("FOR UPDATE"));
        if (device == null) {
            return;
        }

        userDeviceMapper.update(null, new UpdateWrapper<UserDeviceEntity>()
                .set("revoked_at", now())
                .eq("user_id", device.getUserId())
                .eq("device_id", device.getDeviceId())
                .eq("refresh_token_hash", tokenHash)
                .isNull("revoked_at"));
        deactivateSessionAfterCommit(device.getUserId(), device.getDeviceId());
    }

    private AuthSession session(
            AccountEntity account,
            UserProfileEntity profile,
            String deviceId,
            String refreshToken) {
        String displayName = profile.getNickname() == null || profile.getNickname().isBlank()
                ? profile.getUsername()
                : profile.getNickname();
        LoginResultVO result = new LoginResultVO(
                tokenService.issueToken(account.getUserId(), deviceId, sessionId(refreshToken)),
                accessTokenLifetimeSeconds,
                new LoginUserVO(
                        String.valueOf(profile.getUserId()),
                        displayName,
                        profile.getAvatarUrl()));
        return new AuthSession(result, refreshToken, refreshTokenLifetimeSeconds);
    }

    private UserDeviceEntity updateDevice(
            UserDeviceEntity device,
            LoginRequestDTO request,
            String refreshToken,
            LocalDateTime now) {
        return updateDevice(device, request.platform(), request.clientVersion(), refreshToken, now);
    }

    private void insertDevice(UserDeviceEntity device) {
        if (userDeviceMapper.insert(device) != 1) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }

    private void updateDeviceRecord(UserDeviceEntity device, Long userId, String deviceId) {
        int updated = userDeviceMapper.update(device, new UpdateWrapper<UserDeviceEntity>()
                .eq("user_id", userId)
                .eq("device_id", deviceId)
                .set("revoked_at", null));
        if (updated != 1) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }

    private UserDeviceEntity updateDevice(
            UserDeviceEntity device,
            String platform,
            String clientVersion,
            String refreshToken,
            LocalDateTime now) {
        device.setPlatform(platform);
        device.setClientVersion(clientVersion);
        device.setRefreshTokenHash(hashRefreshToken(refreshToken));
        device.setRefreshTokenExpiresAt(now.plusSeconds(refreshTokenLifetimeSeconds));
        device.setLastActiveAt(now);
        device.setRevokedAt(null);
        return device;
    }

    private void validateLoginRequest(LoginRequestDTO request) {
        boolean invalidRequest = request == null
                || blankOrTooLong(request.account(), 64)
                || blankOrTooLong(request.credential(), 72)
                || blankOrTooLong(request.deviceId(), 128)
                || blankOrTooLong(request.platform(), 24)
                || (request.clientVersion() != null && request.clientVersion().length() > 64);
        if (invalidRequest) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
    }

    private void validateRegistrationRequest(RegisterRequestDTO request) {
        boolean invalidRequest = request == null
                || blankOrTooLong(request.account(), 64)
                || blankOrTooLong(request.credential(), 72)
                || request.credential().length() < 8;
        if (invalidRequest) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
    }

    private void validateCredentials(AccountEntity account, boolean passwordMatches) {
        if (account == null) {
            throw unauthorized();
        }
        if (passwordMatches && ACTIVE_STATUS.equals(account.getStatus())) {
            return;
        }
        throw unauthorized();
    }

    private void validateActiveAccount(AccountEntity account) {
        if (account == null) {
            throw unauthorized();
        }
        if (ACTIVE_STATUS.equals(account.getStatus())) {
            return;
        }
        throw unauthorized();
    }

    private void validateActiveProfile(UserProfileEntity profile) {
        if (profile == null) {
            throw unauthorized();
        }
        if (ACTIVE_STATUS.equals(profile.getStatus())) {
            return;
        }
        throw unauthorized();
    }

    private static boolean blankOrTooLong(String value, int maxLength) {
        return value == null || value.isBlank() || value.length() > maxLength;
    }

    private String createRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] hashRefreshToken(String refreshToken) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(refreshToken.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static String sessionId(String refreshToken) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hashRefreshToken(refreshToken));
    }

    private void activateSessionAfterCommit(Long userId, String deviceId, String sessionId) {
        afterCommit(() -> redisTemplate.opsForValue().set(
                DeviceSessionKeys.redisKey(userId, deviceId),
                sessionId,
                refreshTokenLifetimeSeconds,
                TimeUnit.SECONDS));
    }

    private void deactivateSessionAfterCommit(Long userId, String deviceId) {
        afterCommit(() -> redisTemplate.delete(DeviceSessionKeys.redisKey(userId, deviceId)));
    }

    private static void afterCommit(Runnable action) {
        boolean synchronizationActive = TransactionSynchronizationManager.isSynchronizationActive();
        if (synchronizationActive) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static BizException unauthorized() {
        return new BizException(ErrorCode.UNAUTHORIZED);
    }
}
