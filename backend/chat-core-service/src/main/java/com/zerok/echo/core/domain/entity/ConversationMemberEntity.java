package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/**
 * 会话成员表实体类
 * 注意：该表使用 (conv_id, user_id) 作为联合主键
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("conversation_members")
public class ConversationMemberEntity extends BaseEntity {

    /**
     * 会话ID (联合主键之一)
     */
    private Long convId;

    /**
     * 用户ID (联合主键之一)
     */
    private Long userId;

    /**
     * 成员角色(OWNER/ADMIN/MEMBER)
     */
    private String role;

    /**
     * 禁言到期时间（为空代表未禁言）
     */
    private LocalDateTime mutedUntil;

    /**
     * 是否置顶
     */
    private Boolean pinned;

    /**
     * 最后已读消息序列号
     */
    private Long lastReadSeq;

    /**
     * 草稿内容 (JSON格式)
     */
    private String draft;

    /**
     * 草稿最后更新时间
     */
    private LocalDateTime draftUpdatedAt;

    /**
     * 加入会话时间
     */
    private LocalDateTime joinedAt;

    /**
     * 退出会话时间（为空代表在群）
     */
    private LocalDateTime leftAt;

    //排除createdAt和updatedAt
    @TableField(exist = false)
    private LocalDateTime createdAt;

    @TableField(exist = false)
    private LocalDateTime updatedAt;
}