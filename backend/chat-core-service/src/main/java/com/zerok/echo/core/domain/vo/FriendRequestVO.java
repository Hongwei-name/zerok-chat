package com.zerok.echo.core.domain.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FriendRequestVO {

    /**
     * 对方用户 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /**
     * 对方用户名
     */
    private String username;

    /**
     * 对方昵称
     */
    private String nickname;

    /**
     * 对方头像地址
     */
    private String avatarUrl;

    /**
     * 申请发起方用户 ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long requestedBy;

    /**
     * 关系状态值（如 PENDING、ACCEPTED、REJECTED）
     */
    private String status;

    /**
     * 申请创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 最近更新时间
     */
    private LocalDateTime updatedAt;
}
