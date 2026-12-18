package com.zerok.echo.core.service.message;

import com.zerok.echo.core.mapper.MessageOutboxRepository;
import com.zerok.echo.core.mapper.MessageOutboxRepository.OutboxEvent;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageEventDispatcherTest {
    private static final String CHANNEL = "echo:chat:message";
    private static final long MESSAGE_ID = 101L;
    private static final long CONVERSATION_ID = 11L;
    private static final String PAYLOAD = "{\"message\":{\"msgId\":\"101\"}}";
    @Mock
    private MessageOutboxRepository outbox;
    @Mock
    private StringRedisTemplate redis;
    @InjectMocks
    private MessageEventDispatcher dispatcher;
    private OutboxEvent event;

    @BeforeEach
    void setUp() {
        event = new OutboxEvent(MESSAGE_ID, CONVERSATION_ID, PAYLOAD);
    }

    @Test
    void marksPendingEventPublishedAfterRedisAcceptsIt() {
        when(outbox.listPending(100)).thenReturn(List.of(event));

        dispatcher.retryPending();

        verify(redis).convertAndSend(CHANNEL, PAYLOAD);
        verify(outbox).markPublished(eq(MESSAGE_ID), any(Instant.class));
        verify(outbox, never()).incrementAttempts(anyLong());
    }

    @Test
    void keepsEventPendingAfterPublishFailureAndRetriesItOnNextPoll() {
        when(outbox.listPending(100)).thenReturn(List.of(event));
        when(redis.convertAndSend(CHANNEL, PAYLOAD))
                .thenThrow(new IllegalStateException("redis unavailable"))
                .thenReturn(1L);

        dispatcher.retryPending();
        verify(outbox).incrementAttempts(MESSAGE_ID);
        verify(outbox, never()).markPublished(anyLong(), any(Instant.class));

        dispatcher.retryPending();
        verify(redis, times(2)).convertAndSend(CHANNEL, PAYLOAD);
        verify(outbox).markPublished(eq(MESSAGE_ID), any(Instant.class));
    }

    @Test
    void doesNotRepublishAnEventAlreadyMarkedPublished() {
        when(outbox.getPending(MESSAGE_ID)).thenReturn(null);

        dispatcher.publishNow(MESSAGE_ID);

        verify(redis, never()).convertAndSend(any(String.class), any(Object.class));
        verify(outbox, never()).markPublished(anyLong(), any(Instant.class));
    }
}
