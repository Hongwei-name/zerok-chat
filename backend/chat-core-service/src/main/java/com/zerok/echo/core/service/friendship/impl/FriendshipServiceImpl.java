package com.zerok.echo.core.service.friendship.impl;

import com.zerok.echo.common.core.enums.FriendshipStatus;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.core.domain.dto.FriendRequestDTO;
import com.zerok.echo.core.domain.entity.FriendshipEntity;
import com.zerok.echo.core.mapper.FriendshipMapper;
import com.zerok.echo.core.service.friendship.FriendshipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;

@Service
@Transactional(rollbackFor = Exception.class)
@RequiredArgsConstructor
public class FriendshipServiceImpl implements FriendshipService {

    private final FriendshipMapper friendshipMapper;

    @Override
    public void sendFriendRequest(Long currentUserId, @Validated FriendRequestDTO friendRequest) {
        Long targetId = friendRequest.getTargetUserId();
        if (currentUserId.equals(targetId)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能添加自己为好友");
        }
        long lowId = Math.min(currentUserId, targetId);
        long highId = Math.max(currentUserId, targetId);

        FriendshipEntity existing = friendshipMapper.selectByLowHigh(lowId, highId);
        if (existing == null) {
            insertPendingRequest(currentUserId, lowId, highId);
            return;
        }
        if (existing.getBlockedByUserId() != null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "你已被对方拉黑，无法申请");
        }
        if (FriendshipStatus.ACCEPTED == existing.getStatus()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "你们已经是好友了");
        }
        if (FriendshipStatus.PENDING == existing.getStatus()) {
            // 对方已经发过申请，双向申请直接升级为好友
            if (currentUserId.equals(existing.getRequestedBy())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "已发送申请，请等待对方同意");
            }
            friendshipMapper.acceptReverseRequest(lowId, highId,
                    FriendshipStatus.ACCEPTED.getValue(), FriendshipStatus.PENDING.getValue());
        }
    }

    /**
     * @param currentUserId 当前登录用户
     * @param lowId 两人中较小的用户ID
     * @param highId 两人中较大的用户ID
     */
    private void insertPendingRequest(Long currentUserId, long lowId, long highId) {
        LocalDateTime now = LocalDateTime.now();
        FriendshipEntity friendship = new FriendshipEntity();
        friendship.setUserLowId(lowId);
        friendship.setUserHighId(highId);
        friendship.setRequestedBy(currentUserId);
        friendship.setStatus(FriendshipStatus.PENDING);
        friendship.setCreatedAt(now);
        friendship.setUpdatedAt(now);
        friendshipMapper.insert(friendship);
    }
}
