package com.zerok.echo.core.controller;

import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.common.core.result.Result;
import com.zerok.echo.core.config.BearerAuthenticationFilter;
import com.zerok.echo.core.domain.dto.FriendRequestDTO;
import com.zerok.echo.core.domain.vo.FriendRequestVO;
import com.zerok.echo.core.service.friendship.FriendshipService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@RestController
@RequestMapping("/api/v1/friendships")
public class FriendshipController {

    @Resource
    private FriendshipService friendshipService;

    /**
     * @param request 好友申请请求体
     * @return 操作结果
     */
    @PostMapping("/sendRequest")
    public Result<Void> sendFriendRequest(@Valid @RequestBody FriendRequestDTO request) {
        Long currentUserId = resolveCurrentUserId();
        friendshipService.sendFriendRequest(currentUserId, request);
        return Result.ok();
    }

    /**
     * @return 待处理好友申请列表
     */
    @GetMapping("/requests/pending")
    public Result<List<FriendRequestVO>> getFriendRequest() {
        Long currentUserId = resolveCurrentUserId();
        List<FriendRequestVO> requests = friendshipService.getFriendRequest(currentUserId);
        return Result.success(requests);
    }

    /**
     * @param applicantUserId 申请人用户 ID
     * @return 操作结果
     */
    @PostMapping("/requests/{applicantUserId}/accept")
    public Result<Void> acceptFriendRequest(@PathVariable("applicantUserId") Long applicantUserId) {
        Long currentUserId = resolveCurrentUserId();
        friendshipService.acceptFriendRequest(currentUserId, applicantUserId);
        return Result.ok();
    }

    /**
     * @param applicantUserId 申请人用户 ID
     * @return 操作结果
     */
    @PostMapping("/requests/{applicantUserId}/reject")
    public Result<Void> rejectFriendRequest(@PathVariable("applicantUserId") Long applicantUserId) {
        Long currentUserId = resolveCurrentUserId();
        friendshipService.rejectFriendRequest(currentUserId, applicantUserId);
        return Result.ok();
    }

    private Long resolveCurrentUserId() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        HttpServletRequest request = servletAttributes.getRequest();
        Object userIdAttr = request.getAttribute(BearerAuthenticationFilter.AUTHENTICATED_USER_ID_ATTRIBUTE);
        if (userIdAttr instanceof Long userId) {
            return userId;
        }
        throw new BizException(ErrorCode.UNAUTHORIZED);
    }
}
