package com.zerok.echo.core.service.friendship.impl;

import com.zerok.echo.common.core.enums.FriendshipStatus;
import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.core.domain.dto.FriendRequestDTO;
import com.zerok.echo.core.domain.entity.FriendshipEntity;
import com.zerok.echo.core.domain.vo.FriendRequestVO;
import com.zerok.echo.core.mapper.FriendshipMapper;
import com.zerok.echo.core.service.friendship.FriendshipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(rollbackFor = Exception.class)
@RequiredArgsConstructor
public class FriendshipServiceImpl implements FriendshipService {

    private final FriendshipMapper friendshipMapper;

    /**
     * @param currentUserId 当前登录用户 ID
     * @param friendRequest 好友申请请求参数
     */
    @Override
    public void sendFriendRequest(Long currentUserId, FriendRequestDTO friendRequest) {
        if (currentUserId == null || friendRequest == null || friendRequest.getTargetUserId() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "请求参数不能为空");
        }
        Long targetId = friendRequest.getTargetUserId();
        if (Objects.equals(currentUserId, targetId)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能添加自己为好友");
        }

        long lowId = Math.min(currentUserId, targetId);
        long highId = Math.max(currentUserId, targetId);
        FriendshipEntity existing = friendshipMapper.selectByLowHigh(lowId, highId);
        if (existing == null) {
            // 首次申请无历史记录，直接创建待处理关系
            insertPendingRequest(currentUserId, lowId, highId);
            return;
        }
        if (existing.getBlockedByUserId() != null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "存在拉黑记录，无法发送申请");
        }
        if (FriendshipStatus.ACCEPTED == existing.getStatus()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "双方已是好友");
        }
        if (FriendshipStatus.PENDING == existing.getStatus()) {
            if (Objects.equals(currentUserId, existing.getRequestedBy())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "已发送申请，请等待对方处理");
            }
            friendshipMapper.acceptReverseRequest(
                    lowId,
                    highId,
                    FriendshipStatus.ACCEPTED.getValue(),
                    FriendshipStatus.PENDING.getValue()
            );
            return;
        }
        if (FriendshipStatus.REJECTED == existing.getStatus()
                || FriendshipStatus.DELETED == existing.getStatus()) {
            friendshipMapper.updateStatusByLowHigh(lowId, highId, FriendshipStatus.PENDING.getValue());
        }
    }

    /**
     * @param currentUserId 当前登录用户 ID
     * @return 待处理好友申请列表
     */
    @Override
    public List<FriendRequestVO> getFriendRequest(Long currentUserId) {
        if (currentUserId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        List<FriendshipEntity> records = friendshipMapper.selectPendingReceivedByUserId(
                currentUserId,
                FriendshipStatus.PENDING.getValue()
        );
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        return records.stream()
                .map(this::toFriendRequestVO)
                .toList();
    }

    /**
     * @param currentUserId 当前登录用户 ID
     * @param applicantUserId 申请人用户 ID
     */
    @Override
    public void acceptFriendRequest(Long currentUserId, Long applicantUserId) {
        FriendshipEntity relation = getActionablePendingRequest(currentUserId, applicantUserId);
        if (relation.getRequestedBy() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "好友申请数据异常");
        }
        long lowId = Math.min(currentUserId, applicantUserId);
        long highId = Math.max(currentUserId, applicantUserId);
        int updated = friendshipMapper.updateStatusByLowHigh(
                lowId,
                highId,
                FriendshipStatus.ACCEPTED.getValue()
        );
        if (updated == 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "好友申请状态已变更，请刷新后重试");
        }
    }

    /**
     * @param currentUserId 当前登录用户 ID
     * @param applicantUserId 申请人用户 ID
     */
    @Override
    public void rejectFriendRequest(Long currentUserId, Long applicantUserId) {
        FriendshipEntity relation = getActionablePendingRequest(currentUserId, applicantUserId);
        if (relation.getRequestedBy() == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "好友申请数据异常");
        }
        long lowId = Math.min(currentUserId, applicantUserId);
        long highId = Math.max(currentUserId, applicantUserId);
        int updated = friendshipMapper.updateStatusByLowHigh(
                lowId,
                highId,
                FriendshipStatus.REJECTED.getValue()
        );
        if (updated == 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "好友申请状态已变更，请刷新后重试");
        }
    }

    /**
     * @param currentUserId 当前登录用户 ID
     * @param lowId 较小用户 ID
     * @param highId 较大用户 ID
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

    /**
     * @param currentUserId 当前登录用户 ID
     * @param applicantUserId 申请人用户 ID
     * @return 可处理的待处理好友关系实体
     */
    private FriendshipEntity getActionablePendingRequest(Long currentUserId, Long applicantUserId) {
        if (currentUserId == null || applicantUserId == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户 ID 不能为空");
        }
        if (Objects.equals(currentUserId, applicantUserId)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能处理自己的好友申请");
        }

        long lowId = Math.min(currentUserId, applicantUserId);
        long highId = Math.max(currentUserId, applicantUserId);
        FriendshipEntity existing = friendshipMapper.selectByLowHigh(lowId, highId);
        if (existing == null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "好友申请不存在");
        }
        if (existing.getBlockedByUserId() != null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "当前关系存在拉黑限制，无法处理");
        }
        if (FriendshipStatus.PENDING != existing.getStatus()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "当前申请不是待处理状态");
        }
        if (Objects.equals(currentUserId, existing.getRequestedBy())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能审批自己发起的好友申请");
        }
        return existing;
    }

    /**
     * @param entity 好友关系实体
     * @return 好友申请视图对象
     */
    private FriendRequestVO toFriendRequestVO(FriendshipEntity entity) {
        FriendRequestVO vo = new FriendRequestVO();
        Long applicantId = entity.getRequestedBy();
        vo.setUserId(applicantId);
        vo.setRequestedBy(applicantId);
        vo.setStatus(entity.getStatus() != null ? entity.getStatus().getValue() : null);
        vo.setCreatedAt(entity.getCreatedAt());
        vo.setUpdatedAt(entity.getUpdatedAt());
        return vo;
    }
}