package com.zerok.echo.core.service.message;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.core.domain.dto.ChatModels.Conversation;
import com.zerok.echo.core.domain.dto.ChatModels.Cursor;
import com.zerok.echo.core.domain.dto.ChatModels.Message;
import com.zerok.echo.core.domain.dto.ChatModels.MessagePage;
import com.zerok.echo.core.domain.dto.ChatModels.SendRequest;
import com.zerok.echo.core.mapper.ChatRepository;
import com.zerok.echo.core.mapper.MessageOutboxRepository;
import com.zerok.echo.core.service.conversation.ConversationService;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class MessageService {
    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;
    private static final int MAX_TEXT_LENGTH = 4000;
    private static final int MAX_CLIENT_ID_LENGTH = 128;
    private static final int MAX_PREVIEW_LENGTH = 500;
    private static final String TEXT = "TEXT";
    private final ChatRepository repository;
    private final MessageOutboxRepository outbox;
    private final MessageEventDispatcher dispatcher;
    private final ObjectMapper json;

    public MessageService(ChatRepository repository, MessageOutboxRepository outbox,
            MessageEventDispatcher dispatcher, ObjectMapper json) {
        this.repository = repository;
        this.outbox = outbox;
        this.dispatcher = dispatcher;
        this.json = json;
    }

    @Transactional
    public Message saveMessage(Long userId, String conversationId, SendRequest request) {
        String text = getText(request);
        Long convId = ConversationService.getPositiveId(conversationId);
        Conversation conversation = repository.getConversation(userId, convId);
        repository.getFriendshipLock(userId, ConversationService.getPositiveId(conversation.peerUserId()));
        Long lastSeq = repository.getSequenceLock(convId);
        Message existing = repository.getExistingMessage(convId, userId, request.clientMsgId());
        if (existing != null) {
            scheduleDelivery(existing.msgId());
            return existing;
        }
        long nextSeq = Math.addExact(lastSeq, 1L);
        Message message = new Message(Long.toString(IdWorker.getId()), convId.toString(), nextSeq,
                userId.toString(), request.clientMsgId(), TEXT, json.valueToTree(Map.of("text", text)),
                null, "SENT", 1, Instant.now().toEpochMilli());
        repository.insertMessage(message, text.substring(0, Math.min(text.length(), MAX_PREVIEW_LENGTH)));
        String event = getEvent(message, conversation.peerUserId());
        outbox.insert(Long.valueOf(message.msgId()), convId, event, Instant.ofEpochMilli(message.serverTime()));
        scheduleDelivery(message.msgId());
        return message;
    }

    private void scheduleDelivery(String messageId) {
        Long msgId = Long.valueOf(messageId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                dispatcher.publishNow(msgId);
            }
        });
    }

    public MessagePage listMessages(Long userId, String conversationId, Long beforeSeq, Long afterSeq,
            Integer requestedLimit) {
        Long convId = ConversationService.getPositiveId(conversationId);
        repository.getActiveUser(userId);
        repository.getConversation(userId, convId);
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        long before = beforeSeq == null ? Long.MAX_VALUE : beforeSeq;
        long after = afterSeq == null ? 0L : afterSeq;
        if (limit < 1 || limit > MAX_LIMIT || before <= 0L || after < 0L || before <= after) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        List<Message> rows = repository.listMessages(convId, before, after, limit, afterSeq != null)
                .stream().sorted(Comparator.comparing(Message::seq)).toList();
        if (rows.isEmpty()) {
            return new MessagePage(rows, false, false, new Cursor(null, null), false);
        }
        long first = rows.getFirst().seq();
        long last = rows.getLast().seq();
        return new MessagePage(rows, repository.getMessageExists(convId, 0L, first),
                repository.getMessageExists(convId, last, before), new Cursor(first, last), false);
    }

    private String getText(SendRequest request) {
        if (request == null || request.clientMsgId() == null || request.clientMsgId().isBlank()
                || request.clientMsgId().length() > MAX_CLIENT_ID_LENGTH) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        boolean supported = TEXT.equals(request.contentType()) && request.replyToMsgId() == null
                && request.content() != null && request.content().isObject()
                && request.content().path("text").isTextual();
        if (supported == false) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        String text = request.content().path("text").textValue();
        if (text.isBlank() || text.length() > MAX_TEXT_LENGTH) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        return text;
    }

    private String getEvent(Message message, String peerId) {
        try {
            return json.writeValueAsString(Map.of("userIds", List.of(message.senderId(), peerId), "message", message));
        } catch (JsonProcessingException exception) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }
}
