package com.zerok.echo.core.service.message;

import com.zerok.echo.core.mapper.MessageOutboxRepository;
import com.zerok.echo.core.mapper.MessageOutboxRepository.OutboxEvent;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MessageEventDispatcher {
    private static final Logger LOG = LoggerFactory.getLogger(MessageEventDispatcher.class);
    private static final String CHANNEL = "echo:chat:message";
    private static final int PENDING_BATCH_SIZE = 100;
    private final MessageOutboxRepository outbox;
    private final StringRedisTemplate redis;

    public MessageEventDispatcher(MessageOutboxRepository outbox, StringRedisTemplate redis) {
        this.outbox = outbox;
        this.redis = redis;
    }

    public synchronized void publishNow(Long msgId) {
        OutboxEvent event = outbox.getPending(msgId);
        if (event != null) {
            deliver(event);
        }
    }

    @Scheduled(fixedDelayString = "${chat.outbox.retry-delay-ms:1000}")
    public synchronized void retryPending() {
        List<OutboxEvent> events;
        try {
            events = outbox.listPending(PENDING_BATCH_SIZE);
        } catch (RuntimeException exception) {
            LOG.warn("message_outbox_query_failed", exception);
            return;
        }
        for (OutboxEvent event : events) {
            deliver(event);
        }
    }

    private void deliver(OutboxEvent event) {
        try {
            redis.convertAndSend(CHANNEL, event.payload());
            outbox.markPublished(event.msgId(), Instant.now());
        } catch (RuntimeException exception) {
            LOG.warn("message_outbox_delivery_failed msgId={}", event.msgId());
            recordFailure(event.msgId());
        }
    }

    private void recordFailure(Long msgId) {
        try {
            outbox.incrementAttempts(msgId);
        } catch (RuntimeException exception) {
            LOG.warn("message_outbox_attempt_record_failed msgId={}", msgId);
        }
    }
}
