package com.zerok.echo.gateway.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.common.security.DeviceSessionKeys;
import com.zerok.echo.common.security.JwtAccessTokenCodec;
import com.zerok.echo.common.security.TokenClaims;
import com.zerok.echo.gateway.session.GatewaySessionManager;
import com.zerok.echo.gateway.session.GatewaySessionManager.Device;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class InboundMessageHandler extends TextWebSocketHandler {
    private static final int MAX_FRAME_SIZE = 32768;
    private static final int SENDS_PER_SECOND = 20;
    private static final int CONTROLS_PER_MINUTE = 60;
    private static final int PROTOCOL_VERSION = 1;
    private static final int MAX_REQUEST_ID_LENGTH = 128;
    private static final long AUTH_TIMEOUT_SECONDS = 10L;
    private static final long MINUTE_SECONDS = 60L;
    private final ObjectMapper json;
    private final JwtAccessTokenCodec tokens;
    private final StringRedisTemplate redis;
    private final GatewaySessionManager sessions;
    private final RestClient core;
    private final Map<String, Long> openedAt = new ConcurrentHashMap<>();

    public InboundMessageHandler(ObjectMapper json, JwtAccessTokenCodec tokens, StringRedisTemplate redis,
            GatewaySessionManager sessions, @Value("${chat.core-url}") String coreUrl) {
        this.json = json;
        this.tokens = tokens;
        this.redis = redis;
        this.sessions = sessions;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.core = RestClient.builder().baseUrl(coreUrl).requestFactory(factory).build();
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession socket) {
        socket.setTextMessageSizeLimit(MAX_FRAME_SIZE);
        openedAt.put(socket.getId(), Instant.now().getEpochSecond());
    }

    @Override
    protected void handleTextMessage(WebSocketSession socket, TextMessage message) throws IOException {
        String reqId = "";
        try {
            JsonNode frame = json.readTree(message.getPayload());
            reqId = frame.path("reqId").asText("");
            if (frame == null || frame.path("ver").asInt() != PROTOCOL_VERSION
                    || reqId.length() > MAX_REQUEST_ID_LENGTH) {
                throw new BizException(ErrorCode.BAD_REQUEST);
            }
            routeFrame(socket, frame, reqId);
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            sendError(socket, reqId, ErrorCode.BAD_REQUEST);
        } catch (BizException exception) {
            sendError(socket, reqId, exception.getErrorCode());
            if (ErrorCode.UNAUTHORIZED.equals(exception.getErrorCode())) {
                socket.close(CloseStatus.POLICY_VIOLATION);
            }
        } catch (RestClientResponseException exception) {
            sendCoreError(socket, reqId, exception);
        } catch (Exception exception) {
            sendError(socket, reqId, ErrorCode.INTERNAL_ERROR);
        }
    }

    private void routeFrame(WebSocketSession socket, JsonNode frame, String reqId) throws IOException {
        Device device = sessions.getDevice(socket);
        if (device == null) {
            saveAuthentication(socket, frame, reqId);
            return;
        }
        getActiveClaims(device.token());
        String type = frame.path("type").asText();
        if ("MSG_SEND".equals(type)) {
            getRatePermission(device.claims().userId().toString(), true);
            saveMessage(socket, device, frame.path("data"), reqId);
            return;
        }
        getRatePermission(socket.getId(), false);
        if ("PING".equals(type)) {
            sessions.sendFrame(socket, "PONG", reqId, Map.of("timestamp", Instant.now().toEpochMilli()));
            return;
        }
        throw new BizException(ErrorCode.BAD_REQUEST);
    }

    private void saveAuthentication(WebSocketSession socket, JsonNode frame, String reqId) throws IOException {
        long elapsed = Instant.now().getEpochSecond() - openedAt.get(socket.getId());
        JsonNode data = frame.path("data");
        boolean validAuth = "AUTH".equals(frame.path("type").asText())
                && data.path("protocolVersion").asInt() == PROTOCOL_VERSION && elapsed <= AUTH_TIMEOUT_SECONDS;
        if (validAuth == false) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        String token = data.path("token").asText();
        TokenClaims claims = getActiveClaims(token);
        if (claims.deviceId().equals(data.path("deviceId").asText()) == false) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        // 核心端校验真实用户状态，避免仅凭仍存活的设备缓存建立受禁账户连接。
        core.get().uri("/api/v1/conversations?limit=1").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .retrieve().toBodilessEntity();
        sessions.saveDevice(socket, claims, token);
        sessions.sendFrame(socket, "AUTH_OK", reqId, Map.of("protocolVersion", PROTOCOL_VERSION,
                "serverTime", Instant.now().toEpochMilli(), "onlineDevices", sessions.countDevices(claims.userId())));
    }

    private TokenClaims getActiveClaims(String token) {
        TokenClaims claims = tokens.verify(token);
        String active = redis.opsForValue().get(DeviceSessionKeys.redisKey(claims.userId(), claims.deviceId()));
        if (claims.sessionId().equals(active)) {
            return claims;
        }
        throw new BizException(ErrorCode.UNAUTHORIZED);
    }

    private void saveMessage(WebSocketSession socket, Device device, JsonNode data, String reqId) throws IOException {
        String convId = data.path("convId").asText();
        if (convId.matches("[1-9][0-9]{0,18}") == false) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        JsonNode result = core.post().uri("/api/v1/conversations/{convId}/messages", convId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + device.token())
                .body(data).retrieve().body(JsonNode.class);
        if (result == null || result.path("success").asBoolean() == false) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
        JsonNode stored = result.path("data");
        sessions.sendFrame(socket, "MSG_ACK", reqId, Map.of("convId", convId,
                "clientMsgId", stored.path("clientMsgId").asText(), "msgId", stored.path("msgId").asText(),
                "seq", stored.path("seq").longValue(), "serverTime", stored.path("serverTime").longValue()));
    }

    private void getRatePermission(String identity, Boolean message) {
        long now = Instant.now().getEpochSecond();
        long window = Boolean.TRUE.equals(message) ? now : now / MINUTE_SECONDS;
        String category = Boolean.TRUE.equals(message) ? "message" : "control";
        String key = "echo:gateway:rate:" + category + ":" + identity + ":" + window;
        Long count = redis.opsForValue().increment(key);
        if (Long.valueOf(1L).equals(count)) {
            redis.expire(key, Duration.ofMinutes(2));
        }
        int limit = Boolean.TRUE.equals(message) ? SENDS_PER_SECOND : CONTROLS_PER_MINUTE;
        if (count == null || count > limit) {
            throw new BizException(ErrorCode.RATE_LIMITED);
        }
    }

    public void sendPush(JsonNode event) {
        // 每次广播复验登录设备，退出/过期后不能继续被动接收消息。
        sessions.sendPush(event);
    }

    private void sendError(WebSocketSession socket, String reqId, ErrorCode error) throws IOException {
        sessions.sendFrame(socket, "ERROR", reqId, Map.of("reqId", reqId, "code", error.getCode(),
                "message", error.getMessage(), "retryable", error.getHttpStatus().is5xxServerError()));
    }

    private void sendCoreError(WebSocketSession socket, String reqId, RestClientResponseException error)
            throws IOException {
        JsonNode body;
        try {
            body = json.readTree(error.getResponseBodyAsByteArray());
        } catch (IOException exception) {
            sendError(socket, reqId, ErrorCode.INTERNAL_ERROR);
            return;
        }
        String code = body.path("code").asText(ErrorCode.INTERNAL_ERROR.getCode());
        String message = body.path("message").asText(ErrorCode.INTERNAL_ERROR.getMessage());
        sessions.sendFrame(socket, "ERROR", reqId, Map.of("reqId", reqId, "code", code,
                "message", message, "retryable", error.getStatusCode().is5xxServerError()));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession socket, CloseStatus status) {
        sessions.removeDevice(socket);
        openedAt.remove(socket.getId());
    }
}
