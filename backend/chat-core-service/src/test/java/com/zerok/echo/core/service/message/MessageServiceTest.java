package com.zerok.echo.core.service.message;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.core.domain.dto.ChatModels.Conversation;
import com.zerok.echo.core.domain.dto.ChatModels.Message;
import com.zerok.echo.core.domain.dto.ChatModels.SendRequest;
import com.zerok.echo.core.mapper.ChatRepository;
import com.zerok.echo.core.mapper.MessageOutboxRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {
    private static final long USER_ID = 7L;
    private static final long PEER_ID = 8L;
    private static final long CONVERSATION_ID = 11L;
    private static final String CLIENT_MESSAGE_ID = "cmsg_client_11_1";
    @Mock
    private ChatRepository repository;
    @Mock
    private MessageOutboxRepository outbox;
    @Mock
    private MessageEventDispatcher dispatcher;
    private ObjectMapper json;
    private MessageService service;
    private Conversation conversation;

    @BeforeEach
    void setUp() {
        json = new ObjectMapper();
        service = new MessageService(repository, outbox, dispatcher, json);
        conversation = new Conversation("11", "SINGLE", "好友", "8", null, 5L,
                null, null, 0L, 5L, false, null);
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void clearSynchronization() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void writesMessageAndOutboxTogetherAndPublishesOnlyAfterCommit() throws Exception {
        when(repository.getConversation(USER_ID, CONVERSATION_ID)).thenReturn(conversation);
        when(repository.getSequenceLock(CONVERSATION_ID)).thenReturn(5L);
        when(repository.getExistingMessage(CONVERSATION_ID, USER_ID, CLIENT_MESSAGE_ID)).thenReturn(null);
        SendRequest request = new SendRequest(CLIENT_MESSAGE_ID, "TEXT",
                json.readTree("{\"text\":\"hello\"}"), null);

        Message result = service.saveMessage(USER_ID, "11", request);

        assertEquals(6L, result.seq());
        verify(repository).insertMessage(result, "hello");
        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(outbox).insert(eq(Long.valueOf(result.msgId())), eq(CONVERSATION_ID), payload.capture(),
                eq(Instant.ofEpochMilli(result.serverTime())));
        JsonNode event = json.readTree(payload.getValue());
        assertEquals("7", event.path("userIds").get(0).asText());
        assertEquals("8", event.path("userIds").get(1).asText());
        assertEquals("hello", event.path("message").path("content").path("text").asText());
        verify(dispatcher, never()).publishNow(anyLong());

        commit();
        verify(dispatcher).publishNow(Long.valueOf(result.msgId()));
    }

    @Test
    void schedulesDeliveryForAnIdempotentRetryWithoutInsertingAgain() {
        Message existing = new Message("100", "11", 5L, "7", CLIENT_MESSAGE_ID, "TEXT",
                json.createObjectNode().put("text", "already stored"), null, "SENT", 1, 1700000000000L);
        when(repository.getConversation(USER_ID, CONVERSATION_ID)).thenReturn(conversation);
        when(repository.getSequenceLock(CONVERSATION_ID)).thenReturn(5L);
        when(repository.getExistingMessage(CONVERSATION_ID, USER_ID, CLIENT_MESSAGE_ID)).thenReturn(existing);
        SendRequest request = new SendRequest(CLIENT_MESSAGE_ID, "TEXT",
                json.createObjectNode().put("text", "already stored"), null);

        Message result = service.saveMessage(USER_ID, "11", request);

        assertEquals(existing, result);
        verify(repository, never()).insertMessage(any(Message.class), anyString());
        verify(outbox, never()).insert(anyLong(), anyLong(), anyString(), any(Instant.class));
        verify(dispatcher, never()).publishNow(anyLong());
        commit();
        verify(dispatcher).publishNow(100L);
    }

    @Test
    void rejectsOversizedTextBeforeTouchingPersistence() {
        String oversized = "a".repeat(4001);
        SendRequest request = new SendRequest(CLIENT_MESSAGE_ID, "TEXT",
                json.createObjectNode().put("text", oversized), null);

        assertThrows(BizException.class, () -> service.saveMessage(USER_ID, "11", request));
        verifyNoInteractions(repository, outbox, dispatcher);
        assertTrue(TransactionSynchronizationManager.getSynchronizations().isEmpty());
    }

    private void commit() {
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        synchronizations.forEach(TransactionSynchronization::afterCommit);
    }
}
