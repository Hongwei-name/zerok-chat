package com.zerok.echo.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/** 由核心服务管理的持久化消息字段。 */
@Data
@TableName("messages")
public class MessageEntity {
    @TableId(value = "msg_id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("conv_id")
    private Long conversationId;

    @TableField("sender_id")
    private Long senderId;

    @TableField("client_msg_id")
    private String clientMessageId;

    private String content;

    @TableField("content_type")
    private String contentType;

    @TableField("seq")
    private Long sequence;

    @TableField("reply_to_msg_id")
    private Long replyToMessageId;

    private String status;
    private Integer version;

    @TableField("created_at")
    private LocalDateTime createTime;

    @TableField("updated_at")
    private LocalDateTime updateTime;
}
