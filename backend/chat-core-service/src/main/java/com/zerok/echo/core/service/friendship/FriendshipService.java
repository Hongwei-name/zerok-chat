package com.zerok.echo.core.service.friendship;

import com.zerok.echo.core.domain.dto.FriendRequestDTO;
import com.zerok.echo.core.domain.vo.FriendRequestVO;

import java.util.List;

public interface FriendshipService {

    /**
     * @param currentUserId 当前登录的用户 ID
     * @param friendRequest 好友请求参数（包含目标用户 ID 等信息）
     */
    void sendFriendRequest(Long currentUserId, FriendRequestDTO friendRequest);

    /**
     * @param currentUserId 当前登录的用户 ID
     * @return 待处理好友申请列表
     */
    List<FriendRequestVO> getFriendRequest(Long currentUserId);
    /**
     * @param currentUserId 当前登录用户 ID
     * @param applicantUserId 申请人用户 ID
     */
    void acceptFriendRequest(Long currentUserId, Long applicantUserId);

    /**
     * @param currentUserId 当前登录用户 ID
     * @param applicantUserId 申请人用户 ID
     */
    void rejectFriendRequest(Long currentUserId, Long applicantUserId);
}