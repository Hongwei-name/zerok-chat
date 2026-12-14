package com.zerok.echo.core.service.conversation;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.core.domain.dto.ChatModels.Conversation;
import com.zerok.echo.core.domain.dto.ChatModels.ConversationPage;
import com.zerok.echo.core.mapper.ChatRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConversationService {
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;
    private final ChatRepository repository;

    public ConversationService(ChatRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Conversation saveDirect(Long userId, String peerUserId) {
        Long peerId = getPositiveId(peerUserId);
        if (userId.equals(peerId)) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        // 已存在的好友对行充当跨进程互斥锁，避免无 pair 索引时重复创建单聊。
        repository.getFriendshipLock(userId, peerId);
        Long convId = repository.getDirectId(userId, peerId);
        if (convId == null) {
            convId = IdWorker.getId();
            repository.insertDirect(convId, userId, peerId);
        }
        return repository.getConversation(userId, convId);
    }

    public Conversation getConversation(Long userId, String convId) {
        repository.getActiveUser(userId);
        return repository.getConversation(userId, getPositiveId(convId));
    }

    public ConversationPage listConversations(Long userId, String cursor, Integer requestedLimit) {
        repository.getActiveUser(userId);
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        Long beforeId = cursor == null ? Long.MAX_VALUE : getPositiveId(cursor);
        List<Conversation> rows = repository.listConversations(userId, beforeId, limit + 1);
        boolean more = rows.size() > limit;
        List<Conversation> conversations = more ? List.copyOf(rows.subList(0, limit)) : rows;
        String nextCursor = more ? conversations.getLast().convId() : null;
        return new ConversationPage(conversations, nextCursor);
    }

    public static Long getPositiveId(String value) {
        try {
            long parsed = Long.parseLong(value);
            if (parsed > 0L) {
                return parsed;
            }
        } catch (NumberFormatException exception) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        throw new BizException(ErrorCode.BAD_REQUEST);
    }
}
