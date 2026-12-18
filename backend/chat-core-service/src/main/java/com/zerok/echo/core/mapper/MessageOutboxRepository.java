package com.zerok.echo.core.mapper;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MessageOutboxRepository {
    private final JdbcTemplate jdbc;

    public MessageOutboxRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(Long msgId, Long convId, String payload, Instant createdAt) {
        jdbc.update("""
                INSERT INTO message_outbox (msg_id,conv_id,payload,created_at) VALUES (?,?,?,?)
                """, msgId, convId, payload, Timestamp.from(createdAt));
    }

    public OutboxEvent getPending(Long msgId) {
        List<OutboxEvent> rows = jdbc.query("""
                SELECT msg_id,conv_id,payload FROM message_outbox
                WHERE msg_id=? AND published_at IS NULL
                """, (row, index) -> new OutboxEvent(row.getLong("msg_id"), row.getLong("conv_id"),
                row.getString("payload")), msgId);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    public List<OutboxEvent> listPending(int limit) {
        return jdbc.query("""
                SELECT msg_id,conv_id,payload FROM message_outbox
                WHERE published_at IS NULL ORDER BY created_at,msg_id LIMIT ?
                """, (row, index) -> new OutboxEvent(row.getLong("msg_id"), row.getLong("conv_id"),
                row.getString("payload")), limit);
    }

    public void markPublished(Long msgId, Instant publishedAt) {
        jdbc.update("UPDATE message_outbox SET published_at=? WHERE msg_id=? AND published_at IS NULL",
                Timestamp.from(publishedAt), msgId);
    }

    public void incrementAttempts(Long msgId) {
        jdbc.update("""
                UPDATE message_outbox SET attempts=attempts+1 WHERE msg_id=? AND published_at IS NULL
                """, msgId);
    }

    public record OutboxEvent(Long msgId, Long convId, String payload) {
    }
}
