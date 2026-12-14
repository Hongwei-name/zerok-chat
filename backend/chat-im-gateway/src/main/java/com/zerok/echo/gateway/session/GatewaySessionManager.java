package com.zerok.echo.gateway.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.security.TokenClaims;
import com.zerok.echo.common.security.JwtAccessTokenCodec;
import com.zerok.echo.common.security.DeviceSessionKeys;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Component
public class GatewaySessionManager {
    public record Device(WebSocketSession socket, TokenClaims claims, String token) {
        @Override
        public String toString() {
            return "Device[sessionId=" + socket.getId() + "]";
        }
    }

    private final Map<String, Device> devices = new ConcurrentHashMap<>();
    private final ObjectMapper json;
    private final JwtAccessTokenCodec tokens;
    private final StringRedisTemplate redis;

    public GatewaySessionManager(ObjectMapper json, JwtAccessTokenCodec tokens, StringRedisTemplate redis) {
        this.json = json;
        this.tokens = tokens;
        this.redis = redis;
    }

    public void saveDevice(WebSocketSession socket, TokenClaims claims, String token) {
        devices.put(socket.getId(), new Device(socket, claims, token));
    }

    public Device getDevice(WebSocketSession socket) {
        return devices.get(socket.getId());
    }

    public void removeDevice(WebSocketSession socket) {
        devices.remove(socket.getId());
    }

    public Long countDevices(Long userId) {
        return devices.values().stream().filter(device -> userId.equals(device.claims().userId())).count();
    }

    public void sendFrame(WebSocketSession socket, String type, String reqId, Object data) throws IOException {
        String frame = json.writeValueAsString(Map.of("ver", 1, "type", type,
                "reqId", reqId == null ? "" : reqId, "ts", Instant.now().toEpochMilli(), "data", data));
        synchronized (socket) {
            if (socket.isOpen()) {
                socket.sendMessage(new TextMessage(frame));
            }
        }
    }

    public void sendPush(JsonNode event) {
        for (Device device : devices.values()) {
            sendDevicePush(device, event);
        }
    }

    private void sendDevicePush(Device device, JsonNode event) {
        String userId = device.claims().userId().toString();
        boolean recipient = false;
        for (JsonNode target : event.path("userIds")) {
            recipient = recipient || userId.equals(target.asText());
        }
        if (recipient == false) {
            return;
        }
        TokenClaims claims;
        try {
            claims = tokens.verify(device.token());
        } catch (RuntimeException exception) {
            removeDevice(device.socket());
            closeExpired(device);
            return;
        }
        String active;
        try {
            active = redis.opsForValue().get(DeviceSessionKeys.redisKey(claims.userId(), claims.deviceId()));
        } catch (RuntimeException exception) {
            // Redis 暂时不可用时保留连接，待恢复后由后续事件继续校验，避免误踢在线设备。
            return;
        }
        if (claims.sessionId().equals(active) == false) {
            removeDevice(device.socket());
            closeExpired(device);
            return;
        }
        try {
            sendFrame(device.socket(), "MSG_PUSH", "", event.path("message"));
        } catch (IOException exception) {
            removeDevice(device.socket());
        }
    }

    private void closeExpired(Device device) {
        try {
            device.socket().close(org.springframework.web.socket.CloseStatus.POLICY_VIOLATION);
        } catch (IOException exception) {
            removeDevice(device.socket());
        }
    }
}
