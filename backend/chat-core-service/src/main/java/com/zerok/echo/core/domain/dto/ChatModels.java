package com.zerok.echo.core.domain.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

public final class ChatModels {
    private ChatModels() {}

    public record DirectRequest(String userId) {}

    public record SendRequest(String clientMsgId, String contentType, JsonNode content, String replyToMsgId) {}

    public record Conversation(String convId, String type, String title, String peerUserId, String avatarUrl,
            Long lastSeq, String lastMsgPreview, Long lastMsgTime, Long unreadCount, Long lastReadSeq,
            Boolean pinned, JsonNode draft) {}

    public record ConversationPage(List<Conversation> conversations, String nextCursor) {}

    public record Message(String msgId, String convId, Long seq, String senderId, String clientMsgId,
            String contentType, JsonNode content, String replyToMsgId, String status, Integer version,
            Long serverTime) {}

    public record Cursor(Long beforeSeq, Long afterSeq) {}

    public record MessagePage(List<Message> messages, Boolean hasMoreBefore, Boolean hasMoreAfter,
            Cursor nextCursor, Boolean gapDetected) {}
}
