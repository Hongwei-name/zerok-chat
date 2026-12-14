package com.zerok.echo.core.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerok.echo.common.core.enums.FriendshipStatus;
import com.zerok.echo.common.core.enums.UserStatus;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.core.domain.dto.ChatModels.Conversation;
import com.zerok.echo.core.domain.dto.ChatModels.Message;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ChatRepository {
    private static final String SINGLE = "SINGLE";
    private static final String MESSAGE_COLUMNS = "msg_id, conv_id, seq, sender_id, client_msg_id, "
            + "content_type, content, reply_to_msg_id, status, version, created_at";
    private static final String SUMMARY_SQL = """
            SELECT c.*, peer.user_id peer_id, peer.nickname peer_name, peer.avatar_url,
                member.last_read_seq, member.pinned,
                (SELECT COUNT(*) FROM messages message WHERE message.conv_id=c.conv_id
                    AND message.seq>member.last_read_seq AND message.sender_id<>member.user_id
                    AND message.status='SENT') unread_count
            FROM conversations c
            JOIN conversation_members member ON member.conv_id=c.conv_id AND member.user_id=?
                AND member.left_at IS NULL
            JOIN conversation_members other ON other.conv_id=c.conv_id AND other.user_id<>member.user_id
                AND other.left_at IS NULL
            JOIN users peer ON peer.user_id=other.user_id
            WHERE c.conversation_type='SINGLE'
            """;

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public ChatRepository(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public void getFriendshipLock(Long userId, Long peerId) {
        long low = Math.min(userId, peerId);
        long high = Math.max(userId, peerId);
        List<Boolean> accepted = jdbc.query("""
                SELECT status, blocked_by_user_id FROM friendships
                WHERE user_low_id=? AND user_high_id=? FOR UPDATE
                """, (row, index) -> FriendshipStatus.ACCEPTED.name().equals(row.getString("status"))
                        && row.getObject("blocked_by_user_id") == null, low, high);
        if (accepted.isEmpty() || Boolean.FALSE.equals(accepted.getFirst())) {
            throw new BizException(ErrorCode.FRIENDSHIP_REQUIRED);
        }
        getActiveUser(userId);
        getActiveUser(peerId);
    }

    public void getActiveUser(Long userId) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE user_id=? AND status=?",
                Long.class, userId, UserStatus.ACTIVE.name());
        if (Long.valueOf(1L).equals(count)) {
            return;
        }
        throw new BizException(ErrorCode.FORBIDDEN);
    }

    public Long getDirectId(Long userId, Long peerId) {
        List<Long> ids = jdbc.query("""
                SELECT c.conv_id FROM conversations c
                JOIN conversation_members first ON first.conv_id=c.conv_id AND first.user_id=?
                    AND first.left_at IS NULL
                JOIN conversation_members second ON second.conv_id=c.conv_id AND second.user_id=?
                    AND second.left_at IS NULL
                WHERE c.conversation_type='SINGLE'
                    AND (SELECT COUNT(*) FROM conversation_members m
                        WHERE m.conv_id=c.conv_id AND m.left_at IS NULL)=2
                ORDER BY c.conv_id LIMIT 1
                """, (row, index) -> row.getLong("conv_id"), userId, peerId);
        return ids.isEmpty() ? null : ids.getFirst();
    }

    public void insertDirect(Long convId, Long userId, Long peerId) {
        jdbc.update("INSERT INTO conversations (conv_id,conversation_type,created_by) VALUES (?,?,?)",
                convId, SINGLE, userId);
        jdbc.update("INSERT INTO conversation_members (conv_id,user_id) VALUES (?,?),(?,?)",
                convId, userId, convId, peerId);
    }

    public Conversation getConversation(Long userId, Long convId) {
        List<Conversation> rows = jdbc.query(SUMMARY_SQL + " AND c.conv_id=?", this::getSummary, userId, convId);
        if (rows.size() == 1) {
            return rows.getFirst();
        }
        throw new BizException(ErrorCode.FORBIDDEN);
    }

    public List<Conversation> listConversations(Long userId, Long cursor, Integer limit) {
        if (Long.valueOf(Long.MAX_VALUE).equals(cursor)) {
            return jdbc.query(SUMMARY_SQL
                    + " ORDER BY COALESCE(c.last_msg_time,c.created_at) DESC,c.conv_id DESC LIMIT ?",
                    this::getSummary, userId, limit);
        }
        return jdbc.query(SUMMARY_SQL + """
                 AND (COALESCE(c.last_msg_time,c.created_at),c.conv_id)<
                    (SELECT COALESCE(anchor.last_msg_time,anchor.created_at),anchor.conv_id
                        FROM conversations anchor JOIN conversation_members anchor_member
                        ON anchor_member.conv_id=anchor.conv_id AND anchor_member.user_id=?
                        AND anchor_member.left_at IS NULL WHERE anchor.conv_id=?)
                 ORDER BY COALESCE(c.last_msg_time,c.created_at) DESC,c.conv_id DESC LIMIT ?
                """, this::getSummary, userId, userId, cursor, limit);
    }

    public Long getSequenceLock(Long convId) {
        return jdbc.queryForObject("SELECT last_seq FROM conversations WHERE conv_id=? FOR UPDATE",
                Long.class, convId);
    }

    public Message getExistingMessage(Long convId, Long senderId, String clientMsgId) {
        List<Message> rows = jdbc.query("SELECT " + MESSAGE_COLUMNS
                + " FROM messages WHERE conv_id=? AND sender_id=? AND client_msg_id=? FOR UPDATE",
                this::getMessage, convId, senderId, clientMsgId);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    public void insertMessage(Message message, String text) {
        Timestamp createdAt = Timestamp.valueOf(
                java.time.Instant.ofEpochMilli(message.serverTime()).atOffset(ZoneOffset.UTC).toLocalDateTime());
        jdbc.update("""
                INSERT INTO messages (msg_id,conv_id,seq,sender_id,client_msg_id,content_type,content,
                    status,version,created_at,updated_at) VALUES (?,?,?,?,?,?,?,'SENT',1,?,?)
                """, message.msgId(), message.convId(), message.seq(), message.senderId(), message.clientMsgId(),
                message.contentType(), message.content().toString(), createdAt, createdAt);
        jdbc.update("""
                UPDATE conversations SET last_seq=?,last_msg_id=?,last_msg_preview=?,last_msg_time=?
                WHERE conv_id=?
                """, message.seq(), message.msgId(), text, createdAt, message.convId());
        jdbc.update("UPDATE conversation_members SET last_read_seq=GREATEST(last_read_seq,?) "
                + "WHERE conv_id=? AND user_id=?", message.seq(), message.convId(), message.senderId());
    }

    public List<Message> listMessages(Long convId, Long before, Long after, Integer limit, Boolean ascending) {
        String order = Boolean.TRUE.equals(ascending) ? " ASC" : " DESC";
        return jdbc.query("SELECT " + MESSAGE_COLUMNS
                + " FROM messages WHERE conv_id=? AND seq<? AND seq>? ORDER BY seq" + order + " LIMIT ?",
                this::getMessage, convId, before, after, limit);
    }

    public Boolean getMessageExists(Long convId, Long after, Long before) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM messages WHERE conv_id=? AND seq>? AND seq<?",
                Long.class, convId, after, before);
        return count != null && count > 0L;
    }

    private Conversation getSummary(ResultSet row, int index) throws SQLException {
        return new Conversation(row.getString("conv_id"), SINGLE, row.getString("peer_name"),
                row.getString("peer_id"), row.getString("avatar_url"), row.getLong("last_seq"),
                row.getString("last_msg_preview"), getTime(row, "last_msg_time"), row.getLong("unread_count"),
                row.getLong("last_read_seq"), row.getBoolean("pinned"), null);
    }

    private Message getMessage(ResultSet row, int index) throws SQLException {
        try {
            return new Message(row.getString("msg_id"), row.getString("conv_id"), row.getLong("seq"),
                    row.getString("sender_id"), row.getString("client_msg_id"), row.getString("content_type"),
                    json.readTree(row.getString("content")), row.getString("reply_to_msg_id"),
                    row.getString("status"), row.getInt("version"), getTime(row, "created_at"));
        } catch (JsonProcessingException exception) {
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        }
    }

    private Long getTime(ResultSet row, String column) throws SQLException {
        Timestamp value = row.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime().toInstant(ZoneOffset.UTC).toEpochMilli();
    }
}
