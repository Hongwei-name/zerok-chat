package com.zerok.echo.core.service.friendship;

import com.zerok.echo.core.domain.dto.FriendRequestDTO;



public interface FriendshipService {

    /**
     *
     * @param currentUserId 当前登录的用户ID
     * @param friendRequest 好友请求参数（包含目标用户ID等信息）
     */
    void sendFriendRequest(Long currentUserId, FriendRequestDTO friendRequest);
}
